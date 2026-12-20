package io.github.reiko45.reikosfarming.pigeon;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Dovecote's insides: which pigeons live here, the ones roosting inside (saved the way a beehive keeps its bees), and the
 * eggs and guano they've left.
 *
 * <p>Once a second it sees to things. Through the night and the rain its pigeons stay in; by day it lets them out one at a time,
 * and each that roosted the night leaves its guano and maybe an egg as it goes. Each morning, eggs left in a dovecote with room
 * may hatch into squabs, which grow up inside before they come out. A pigeon that's been out two whole days without coming
 * home is given up on, and its place freed.
 */
public class DovecoteBlockEntity extends BlockEntity {
    /** How many eggs a dovecote's nests hold before its pigeons stop laying more. */
    public static final int MAX_EGGS = 16;
    /** How much guano builds up before there's no room for more. */
    public static final int MAX_GUANO = 32;
    /** How long a dovecote waits for a pigeon that's out before it gives up on it, in ticks: two days. */
    public static final int FORGET_TIME = 48000;
    /** How often it sees to its pigeons, in ticks. */
    public static final int TICK_INTERVAL = 20;

    /** A pigeon roosting inside: what it was saved as, and whether it's roosted the night (and so has guano and maybe an egg). */
    private static final class Roost {
        final CompoundTag data;
        boolean slept;

        Roost(CompoundTag data, boolean slept) {
            this.data = data;
            this.slept = slept;
        }

        boolean isSquab() {
            return data.getInt("Age") < 0;
        }
    }

    /** Every pigeon that lives here, inside or out, and when it last went out (or moved in), in game time. */
    private final Map<UUID, Long> members = new LinkedHashMap<>();
    private final List<Roost> inside = new ArrayList<>();
    private int eggs;
    private int guano;
    /** Whether it was night when it last looked: the morning after is when eggs hatch. */
    private boolean wasNight;
    /** How many are roosting inside, as the client sees it. */
    private int shownInside;

    private final IItemHandler itemHandler = new DovecoteHandler();

    public DovecoteBlockEntity(BlockPos pos, BlockState state) {
        super(Pigeons.DOVECOTE_BLOCK_ENTITY.get(), pos, state);
    }

    /** For hoppers and pipes: the eggs come out (slot 0), and the guano (slot 1). Nothing goes in. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- Who lives here

    /** How many pigeons live here, inside or out. */
    public int pigeonCount() {
        return members.size();
    }

    /** How many are roosting inside now (squabs too). */
    public int insideCount() {
        return level != null && level.isClientSide() ? shownInside : inside.size();
    }

    /** How many squabs are in the nest. */
    public int squabCount() {
        return (int) inside.stream().filter(Roost::isSquab).count();
    }

    /** Whether another pigeon could move in ({@code dovecoteCapacity}). */
    public boolean hasRoom() {
        return members.size() < Pigeons.capacity();
    }

    /** Whether {@code pigeon} lives here. */
    public boolean isHomeOf(PigeonEntity pigeon) {
        return members.containsKey(pigeon.getUUID());
    }

    /** Makes {@code pigeon} live here (out and about for now), if there's room. Returns whether it lives here now. */
    public boolean takeIn(PigeonEntity pigeon) {
        if (!isHomeOf(pigeon) && !hasRoom()) {
            return false;
        }
        members.put(pigeon.getUUID(), now());
        pigeon.setHome(getBlockPos());
        setChanged();
        return true;
    }

    /** The pigeon {@code id} no longer lives here (it died, or never came home). */
    public void forget(UUID id) {
        if (members.remove(id) != null) {
            inside.removeIf(roost -> roost.data.hasUUID("UUID") && roost.data.getUUID("UUID").equals(id));
            changed();
        }
    }

    /**
     * {@code pigeon} comes home and goes in to roost: it's saved here and leaves the world. Going in at night, it's roosted the
     * night by morning. Returns whether it went in: not if it lives elsewhere, or there's no room for a newcomer.
     */
    public boolean admit(PigeonEntity pigeon) {
        if (level == null || !pigeon.isAlive() || !isHomeOf(pigeon) && !takeIn(pigeon)) {
            return false;
        }
        pigeon.stopRiding();
        pigeon.ejectPassengers();
        CompoundTag saved = new CompoundTag();
        if (!pigeon.save(saved)) {
            return false;
        }
        saved.remove("Leash");
        saved.remove("Passengers");
        pigeon.discard();
        inside.add(new Roost(saved, Pigeons.isNight(level)));
        level.playSound(null, getBlockPos(), SoundEvents.CHICKEN_STEP, SoundSource.NEUTRAL, 0.4F, 1.4F);
        changed();
        return true;
    }

    /**
     * Lets the first grown pigeon inside out, by a hole whose ledge is clear. One that roosted the night leaves its guano (and maybe
     * an egg) as it goes. Returns it, or null if none could come out.
     */
    @Nullable
    public PigeonEntity release(ServerLevel level) {
        Direction door = clearDoor(level, level.random);
        if (door == null) {
            return null;
        }
        for (Iterator<Roost> roosts = inside.iterator(); roosts.hasNext(); ) {
            Roost roost = roosts.next();
            if (roost.isSquab()) {
                continue;
            }
            roosts.remove();
            PigeonEntity pigeon = letOut(level, roost.data, door);
            if (pigeon != null && roost.slept) {
                roosted(pigeon, level.random);
            }
            changed();
            return pigeon;
        }
        return null;
    }

    /** Lets out every pigeon inside, squabs and all, wherever there's room (the dovecote is being broken). */
    public List<PigeonEntity> releaseAll(ServerLevel level) {
        List<PigeonEntity> out = new ArrayList<>();
        Direction door = clearDoor(level, level.random);
        for (Roost roost : inside) {
            PigeonEntity pigeon = letOut(level, roost.data, door != null ? door : Direction.NORTH);
            if (pigeon != null) {
                out.add(pigeon);
            }
        }
        inside.clear();
        changed();
        return out;
    }

    @Nullable
    private PigeonEntity letOut(ServerLevel level, CompoundTag data, Direction door) {
        CompoundTag saved = data;
        if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
            // A copy of it is about already (a dovecote copied in creative, say): this one gets a new name.
            saved = saved.copy();
            saved.remove("UUID");
        }
        Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
        if (!(entity instanceof PigeonEntity pigeon)) {
            if (entity != null) {
                entity.discard();
            }
            return null;
        }
        Vec3 spot = Pigeons.doorOf(getBlockPos(), door);
        pigeon.moveTo(spot.x, spot.y - pigeon.getBbHeight() * 0.5, spot.z, door.toYRot(), 0.0F);
        pigeon.setDeltaMovement(door.getStepX() * 0.15, 0.1, door.getStepZ() * 0.15);
        if (!level.addFreshEntity(pigeon)) {
            return null;
        }
        UUID was = data.hasUUID("UUID") ? data.getUUID("UUID") : null;
        if (was != null && !was.equals(pigeon.getUUID())) {
            members.remove(was);
        }
        if (members.containsKey(pigeon.getUUID()) || hasRoom()) {
            members.put(pigeon.getUUID(), level.getGameTime());
            pigeon.setHome(getBlockPos());
        } else {
            pigeon.setHome(null);
        }
        return pigeon;
    }

    /**
     * {@code pigeon} roosted the night here: it leaves its guano (two, if it's happy) and, now and then, an egg or two
     * ({@code pigeonLayChance}; none from a sick one). Returns how many eggs it laid.
     */
    public int roosted(PigeonEntity pigeon, RandomSource random) {
        if (pigeon.isBaby()) {
            return 0;
        }
        int dropped = switch (AnimalCare.produce(pigeon)) {
            case GOOD, BEST -> 2;
            default -> 1;
        };
        addGuano(dropped);
        if (random.nextDouble() >= Pigeons.layChance() || eggs >= MAX_EGGS) {
            return 0;
        }
        int laid = Math.min(MAX_EGGS - eggs, AnimalCare.eggsToLay(pigeon));
        if (laid > 0) {
            eggs += laid;
            if (level instanceof ServerLevel serverLevel) {
                FarmLedger.recordGoods(serverLevel, Vec3.atCenterOf(worldPosition), null, new ItemStack(Pigeons.PIGEON_EGG.get(), laid));
            }
            changed();
        }
        return laid;
    }

    /**
     * The morning after: each egg in the nests may hatch into a squab ({@code dovecoteHatchChance}) while there's room for one more
     * pigeon. A squab takes after a pigeon roosting here and stays in until it's grown. Returns how many hatched.
     */
    public int hatchEggs(ServerLevel level, RandomSource random) {
        int hatched = 0;
        double chance = Pigeons.hatchChance();
        int tries = eggs;
        for (int i = 0; i < tries && hasRoom(); i++) {
            if (random.nextDouble() >= chance) {
                continue;
            }
            PigeonEntity squab = Pigeons.ENTITY.get().create(level);
            if (squab == null) {
                break;
            }
            squab.setVariant(parentVariant(random));
            squab.setAge(AgeableMob.BABY_START_AGE);
            squab.moveTo(Vec3.atCenterOf(worldPosition));
            squab.setHome(worldPosition);
            CompoundTag saved = new CompoundTag();
            if (!squab.save(saved)) {
                squab.discard();
                break;
            }
            squab.discard();
            eggs--;
            members.put(squab.getUUID(), level.getGameTime());
            inside.add(new Roost(saved, false));
            hatched++;
        }
        if (hatched > 0) {
            level.playSound(null, worldPosition, SoundEvents.TURTLE_EGG_HATCH, SoundSource.NEUTRAL, 0.5F, 1.6F);
            changed();
        }
        return hatched;
    }

    /** The colour of a pigeon roosting here, or a blue bar if none is: the parents of a squab hatched here. */
    private PigeonEntity.Variant parentVariant(RandomSource random) {
        List<Roost> grown = inside.stream().filter(roost -> !roost.isSquab()).toList();
        if (grown.isEmpty()) {
            return PigeonEntity.Variant.BLUE_BAR;
        }
        return PigeonEntity.Variant.byName(grown.get(random.nextInt(grown.size())).data.getString("Variant"));
    }

    // --- Eggs and guano

    public int eggCount() {
        return eggs;
    }

    public int guanoCount() {
        return guano;
    }

    /** Leaves {@code count} more guano (as far as there's room). */
    public void addGuano(int count) {
        guano = Math.min(MAX_GUANO, guano + Math.max(0, count));
        changed();
    }

    /** Sets the eggs in the nests (for tests and commands). */
    public void setEggs(int count) {
        eggs = Math.max(0, Math.min(MAX_EGGS, count));
        changed();
    }

    /** Takes every egg out and returns them. */
    public ItemStack takeEggs() {
        ItemStack taken = eggs > 0 ? new ItemStack(Pigeons.PIGEON_EGG.get(), eggs) : ItemStack.EMPTY;
        eggs = 0;
        changed();
        return taken;
    }

    /** Scrapes out all the guano and returns it. */
    public ItemStack takeGuano() {
        ItemStack taken = guano > 0 ? new ItemStack(Pigeons.PIGEON_GUANO.get(), guano) : ItemStack.EMPTY;
        guano = 0;
        changed();
        return taken;
    }

    // --- Each second

    public static void serverTick(Level level, BlockPos pos, BlockState state, DovecoteBlockEntity dovecote) {
        if ((level.getGameTime() + pos.asLong()) % TICK_INTERVAL == 0 && level instanceof ServerLevel server) {
            dovecote.tick(server, Pigeons.isRoostTime(server), Pigeons.isNight(server));
        }
    }

    /**
     * One second of the dovecote's life: {@code roostTime} (night or rain) keeps its pigeons in, else one comes out; at nightfall
     * those inside settle down for the night, and in the morning eggs may hatch. Squabs inside grow, and pigeons gone two days are
     * given up on.
     */
    public void tick(ServerLevel level, boolean roostTime, boolean night) {
        if (night) {
            inside.forEach(roost -> roost.slept = true);
        } else if (wasNight) {
            hatchEggs(level, level.random);
        }
        if (wasNight != night) {
            wasNight = night;
            setChanged();
        }
        boolean grewUp = false;
        for (Roost roost : inside) {
            if (roost.isSquab()) {
                int age = Math.min(0, roost.data.getInt("Age") + TICK_INTERVAL);
                roost.data.putInt("Age", age);
                grewUp |= age >= 0;
            }
        }
        if (grewUp) {
            changed();
        } else if (!inside.isEmpty()) {
            setChanged();
        }
        if (!roostTime) {
            PigeonEntity out = release(level);
            if (out != null) {
                out.takeOff();
            }
        }
        long now = level.getGameTime();
        List<UUID> lost = new ArrayList<>();
        members.forEach((id, since) -> {
            boolean in = inside.stream().anyMatch(roost -> roost.data.hasUUID("UUID") && roost.data.getUUID("UUID").equals(id));
            if (!in && now - since > FORGET_TIME && level.getEntity(id) == null) {
                lost.add(id);
            }
        });
        lost.forEach(this::forget);
    }

    /** A side whose ledge is clear for a pigeon to come out on, starting from a random one; null if they're all blocked. */
    @Nullable
    public Direction clearDoor(Level level, RandomSource random) {
        int start = random.nextInt(4);
        for (int i = 0; i < 4; i++) {
            Direction side = Direction.from2DDataValue((start + i) % 4);
            BlockPos front = getBlockPos().relative(side);
            if (level.getBlockState(front).getCollisionShape(level, front).isEmpty()) {
                return side;
            }
        }
        return null;
    }

    private long now() {
        return level != null ? level.getGameTime() : 0L;
    }

    /** Saves, and shows the pigeons in the holes when there are some inside. Not while the dovecote is being broken. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        shownInside = inside.size();
        BlockState state = level.getBlockState(getBlockPos());
        boolean occupied = !inside.isEmpty();
        if (state.is(Pigeons.DOVECOTE.get()) && state.getValue(DovecoteBlock.OCCUPIED) != occupied) {
            level.setBlock(getBlockPos(), state.setValue(DovecoteBlock.OCCUPIED, occupied), Block.UPDATE_ALL);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag pigeons = new ListTag();
        members.forEach((id, since) -> {
            CompoundTag member = new CompoundTag();
            member.put("Id", NbtUtils.createUUID(id));
            member.putLong("Since", since);
            pigeons.add(member);
        });
        tag.put("Members", pigeons);
        ListTag roosting = new ListTag();
        for (Roost roost : inside) {
            CompoundTag entry = new CompoundTag();
            entry.put("Pigeon", roost.data);
            entry.putBoolean("Slept", roost.slept);
            roosting.add(entry);
        }
        tag.put("Inside", roosting);
        tag.putInt("Eggs", eggs);
        tag.putInt("Guano", guano);
        tag.putBoolean("WasNight", wasNight);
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
            CompoundTag roost = (CompoundTag) entry;
            inside.add(new Roost(roost.getCompound("Pigeon"), roost.getBoolean("Slept")));
        }
        shownInside = inside.size();
        eggs = tag.getInt("Eggs");
        guano = tag.getInt("Guano");
        wasNight = tag.getBoolean("WasNight");
    }

    /** Eggs come out of slot 0, guano out of slot 1. */
    private final class DovecoteHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot == 0) {
                return eggs > 0 ? new ItemStack(Pigeons.PIGEON_EGG.get(), eggs) : ItemStack.EMPTY;
            }
            return slot == 1 && guano > 0 ? new ItemStack(Pigeons.PIGEON_GUANO.get(), guano) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            int have = slot == 0 ? eggs : slot == 1 ? guano : 0;
            int taken = Math.min(have, amount);
            if (taken <= 0) {
                return ItemStack.EMPTY;
            }
            if (!simulate) {
                if (slot == 0) {
                    eggs -= taken;
                } else {
                    guano -= taken;
                }
                changed();
            }
            return new ItemStack(slot == 0 ? Pigeons.PIGEON_EGG.get() : Pigeons.PIGEON_GUANO.get(), taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? MAX_EGGS : MAX_GUANO;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
