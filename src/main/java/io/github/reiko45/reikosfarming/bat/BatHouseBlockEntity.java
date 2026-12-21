package io.github.reiko45.reikosfarming.bat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Bat House's insides: the colony of brown bats that lives there (asleep inside by day, saved here the way a beehive keeps
 * its bees, or out hunting by night), the guano they've left, and how many crops' worth of bugs they've eaten.
 */
public class BatHouseBlockEntity extends BlockEntity {
    /** How many bats a house holds. */
    public static final int MAX_BATS = 6;
    /** How much guano builds up before there's no room for more. */
    public static final int MAX_GUANO = 32;
    /** How long a bat must have been out to count as a night's hunting (and leave its guano), in ticks: a minute. */
    public static final int NIGHT_OUT = 1200;
    /** How long a house waits for a bat that's out before it gives up on it, in ticks: a day. */
    public static final int FORGET_TIME = 24000;
    /** How often the house is looked at, in ticks. */
    public static final int TICK_INTERVAL = 20;
    /** How long between one bat dropping out at dusk and the next, in ticks. */
    public static final int RELEASE_GAP = 40;
    /** The chance each morning that a colony of two or more has a pup, while there's room for one. */
    public static final double PUP_CHANCE = 0.25;

    /** The bats that live here, and when each last went out (or came in). */
    private final Map<UUID, Long> members = new LinkedHashMap<>();
    /** The bats roosting inside, saved. */
    private final List<CompoundTag> inside = new ArrayList<>();
    private final IItemHandler itemHandler = new GuanoHandler();
    private int guano;
    /** How many crops' bugs its bats have eaten, all told. */
    private int pestsEaten;
    /** The day the colony last had a pup (or tried to), so it's once a morning at most. */
    private long lastPupDay = -1L;
    private long nextRelease;

    public BatHouseBlockEntity(BlockPos pos, BlockState state) {
        super(BatHouses.BAT_HOUSE_BLOCK_ENTITY.get(), pos, state);
    }

    /** For hoppers and pipes: the guano comes out. Nothing goes in. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- Who lives here

    /** How many bats live here, inside or out. */
    public int colonySize() {
        return members.size();
    }

    /** How many bats are roosting inside now. */
    public int insideCount() {
        return inside.size();
    }

    /** Whether another bat could move in. */
    public boolean hasRoom() {
        return members.size() < MAX_BATS;
    }

    /** Whether {@code bat} lives here. */
    public boolean isHomeOf(BrownBatEntity bat) {
        return members.containsKey(bat.getUUID());
    }

    public int pestsEaten() {
        return pestsEaten;
    }

    /**
     * Whether the house is hung high enough for bats to move in: open air for {@value BatHouses#CLEAR_DROP} blocks under it, so
     * they can drop out of the bottom and swoop away.
     */
    public boolean isHungHigh(Level level) {
        for (int down = 1; down <= BatHouses.CLEAR_DROP; down++) {
            BlockPos below = getBlockPos().below(down);
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty() || !level.getFluidState(below).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Whether the way out under the house is open, for the bats to come out. */
    public boolean doorIsClear(Level level) {
        BlockPos below = getBlockPos().below();
        return level.getBlockState(below).getCollisionShape(level, below).isEmpty() && level.getFluidState(below).isEmpty();
    }

    /** Makes {@code bat} live here (out hunting for now), if there's room. Returns whether it lives here now. */
    public boolean takeIn(BrownBatEntity bat) {
        if (!isHomeOf(bat) && !hasRoom()) {
            return false;
        }
        members.put(bat.getUUID(), now());
        bat.setHome(getBlockPos());
        setChanged();
        return true;
    }

    /** The bat {@code id} no longer lives here (it died, or never came home). */
    public void forget(UUID id) {
        if (members.remove(id) != null) {
            inside.removeIf(saved -> saved.hasUUID("UUID") && saved.getUUID("UUID").equals(id));
            changed();
        }
    }

    /**
     * {@code bat} comes home and goes in to roost: it's saved here and leaves the world. Back from a night's hunting (out at
     * least {@value #NIGHT_OUT} ticks), it leaves a Bat Guano, and one more if it ate crop pests while it was out. Returns
     * whether it went in: not if it lives elsewhere, or there's no room for a newcomer.
     */
    public boolean admit(BrownBatEntity bat) {
        if (level == null || !bat.isAlive() || !isHomeOf(bat) && !takeIn(bat)) {
            return false;
        }
        long wentOut = members.getOrDefault(bat.getUUID(), now());
        int left = (now() - wentOut >= NIGHT_OUT ? 1 : 0) + (bat.pestsEatenTonight() > 0 ? 1 : 0);
        bat.stopRiding();
        bat.ejectPassengers();
        bat.setResting(true);
        bat.clearNight();
        CompoundTag saved = new CompoundTag();
        if (!bat.save(saved)) {
            return false;
        }
        saved.remove("Leash");
        saved.remove("Passengers");
        bat.discard();
        inside.add(saved);
        members.put(bat.getUUID(), now());
        addGuano(left);
        level.playSound(null, getBlockPos(), SoundEvents.BAT_TAKEOFF, SoundSource.NEUTRAL, 0.15F, 1.3F);
        changed();
        return true;
    }

    /** Lets the first bat inside drop out of the bottom. Returns it, or null if none could come out. */
    @Nullable
    public BrownBatEntity release(ServerLevel level) {
        if (inside.isEmpty() || !doorIsClear(level)) {
            return null;
        }
        CompoundTag data = inside.remove(0);
        BrownBatEntity bat = letOut(level, data);
        changed();
        return bat;
    }

    /** Lets out every bat inside, wherever it can go (the house is being broken). */
    public List<BrownBatEntity> releaseAll(ServerLevel level) {
        List<BrownBatEntity> out = new ArrayList<>();
        for (CompoundTag data : inside) {
            BrownBatEntity bat = letOut(level, data);
            if (bat != null) {
                out.add(bat);
            }
        }
        inside.clear();
        changed();
        return out;
    }

    @Nullable
    private BrownBatEntity letOut(ServerLevel level, CompoundTag data) {
        CompoundTag saved = data;
        if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
            // A copy of it is about already (a house copied in creative, say): this one gets a new name.
            saved = saved.copy();
            saved.remove("UUID");
        }
        Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
        if (!(entity instanceof BrownBatEntity bat)) {
            if (entity != null) {
                entity.discard();
            }
            return null;
        }
        Vec3 door = BatHouses.doorOf(getBlockPos());
        bat.moveTo(door.x, door.y - bat.getBbHeight() * 0.5, door.z, level.random.nextFloat() * 360.0F, 0.0F);
        bat.setDeltaMovement(0.0, -0.1, 0.0);
        bat.setResting(false);
        if (!level.addFreshEntity(bat)) {
            return null;
        }
        UUID was = data.hasUUID("UUID") ? data.getUUID("UUID") : null;
        if (was != null && !was.equals(bat.getUUID())) {
            members.remove(was);
        }
        if (members.containsKey(bat.getUUID()) || hasRoom()) {
            members.put(bat.getUUID(), level.getGameTime());
            bat.setHome(getBlockPos());
        } else {
            bat.setHome(null);
        }
        return bat;
    }

    /**
     * A pup is born in the house, if there's room: a new bat roosting inside with the rest. Returns it (saved inside, not in the
     * world), or null if there was no room.
     */
    @Nullable
    public CompoundTag bearPup(ServerLevel level) {
        if (!hasRoom()) {
            return null;
        }
        BrownBatEntity pup = BatHouses.ENTITY.get().create(level);
        if (pup == null) {
            return null;
        }
        pup.moveTo(Vec3.atCenterOf(getBlockPos()));
        pup.finalizeSpawn(level, level.getCurrentDifficultyAt(getBlockPos()), MobSpawnType.BREEDING, null);
        pup.setHome(getBlockPos());
        pup.setResting(true);
        CompoundTag saved = new CompoundTag();
        if (!pup.save(saved)) {
            pup.discard();
            return null;
        }
        pup.discard();
        members.put(pup.getUUID(), level.getGameTime());
        inside.add(saved);
        changed();
        return saved;
    }

    // --- Guano and bugs

    public int guanoCount() {
        return guano;
    }

    /** Leaves {@code count} more guano (as far as there's room). */
    public void addGuano(int count) {
        guano = Math.min(MAX_GUANO, guano + Math.max(0, count));
        changed();
    }

    /** Takes all the guano out of the house. */
    public ItemStack takeGuano() {
        ItemStack taken = guano > 0 ? new ItemStack(BatHouses.BAT_GUANO.get(), guano) : ItemStack.EMPTY;
        guano = 0;
        changed();
        return taken;
    }

    /** One of its bats ate the bugs off a crop. */
    public void recordMeal() {
        pestsEaten++;
        setChanged();
    }

    // --- Each second

    public static void serverTick(Level level, BlockPos pos, BlockState state, BatHouseBlockEntity house) {
        if ((level.getGameTime() + pos.asLong()) % TICK_INTERVAL == 0 && level instanceof ServerLevel server) {
            house.tick(server, BatHouses.isNight(server));
        }
    }

    /**
     * One second of the house's life: at night its bats drop out one after another to hunt; in the morning a colony of two or
     * more may have a pup. Bats gone a whole day are given up on.
     */
    public void tick(ServerLevel level, boolean night) {
        long now = level.getGameTime();
        if (night) {
            if (now >= nextRelease && release(level) != null) {
                nextRelease = now + RELEASE_GAP;
            }
        } else {
            morning(level, level.random);
        }
        List<UUID> lost = new ArrayList<>();
        members.forEach((id, since) -> {
            boolean in = inside.stream().anyMatch(saved -> saved.hasUUID("UUID") && saved.getUUID("UUID").equals(id));
            if (!in && now - since > FORGET_TIME && level.getEntity(id) == null) {
                lost.add(id);
            }
        });
        lost.forEach(this::forget);
    }

    /**
     * Once each day, when the bats are in: a colony of two or more roosting inside has a pup {@value #PUP_CHANCE} of the time,
     * while there's room. Returns whether one was born.
     */
    public boolean morning(ServerLevel level, RandomSource random) {
        long day = level.getDayTime() / 24000L;
        if (day == lastPupDay || inside.size() < 2) {
            return false;
        }
        lastPupDay = day;
        setChanged();
        return random.nextDouble() < PUP_CHANCE && bearPup(level) != null;
    }

    private long now() {
        return level != null ? level.getGameTime() : 0L;
    }

    /** Saves, and shows the bats tucked in the slot when there are some inside. Not while the house is being broken. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        boolean bats = !inside.isEmpty();
        if (state.is(BatHouses.BAT_HOUSE.get()) && state.getValue(BatHouseBlock.BATS) != bats) {
            level.setBlock(getBlockPos(), state.setValue(BatHouseBlock.BATS, bats), Block.UPDATE_ALL);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag bats = new ListTag();
        members.forEach((id, since) -> {
            CompoundTag member = new CompoundTag();
            member.put("Id", NbtUtils.createUUID(id));
            member.putLong("Since", since);
            bats.add(member);
        });
        tag.put("Members", bats);
        ListTag roosting = new ListTag();
        roosting.addAll(inside);
        tag.put("Inside", roosting);
        tag.putInt("Guano", guano);
        tag.putInt("PestsEaten", pestsEaten);
        tag.putLong("LastPupDay", lastPupDay);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        members.clear();
        for (Tag entry : tag.getList("Members", Tag.TAG_COMPOUND)) {
            CompoundTag member = (CompoundTag) entry;
            if (member.contains("Id")) {
                members.put(NbtUtils.loadUUID(member.get("Id")), member.getLong("Since"));
            }
        }
        inside.clear();
        for (Tag entry : tag.getList("Inside", Tag.TAG_COMPOUND)) {
            inside.add((CompoundTag) entry);
        }
        guano = tag.getInt("Guano");
        pestsEaten = tag.getInt("PestsEaten");
        lastPupDay = tag.contains("LastPupDay") ? tag.getLong("LastPupDay") : -1L;
    }

    /** Guano comes out of slot 0. */
    private final class GuanoHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 && guano > 0 ? new ItemStack(BatHouses.BAT_GUANO.get(), guano) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            int taken = slot == 0 ? Math.min(guano, amount) : 0;
            if (taken <= 0) {
                return ItemStack.EMPTY;
            }
            if (!simulate) {
                guano -= taken;
                changed();
            }
            return new ItemStack(BatHouses.BAT_GUANO.get(), taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_GUANO;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
