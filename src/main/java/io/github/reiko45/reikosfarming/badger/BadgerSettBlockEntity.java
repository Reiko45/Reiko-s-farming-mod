package io.github.reiko45.reikosfarming.badger;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * A badger sett's insides: the clan that lives there (asleep inside by day, saved here the way a beehive keeps its bees, or out
 * foraging by night), and the heap of earth they've dug out of their tunnels and thrown out in front, waiting to be sifted.
 */
public class BadgerSettBlockEntity extends BlockEntity {
    /** The most badgers in a clan, cubs and all. */
    public static final int MAX_CLAN = 6;
    /** The most heaps' worth of earth the spoil heap holds before the badgers stop adding to it. */
    public static final int MAX_SPOIL = 8;
    /** How long a sett waits for a clan that's all out before it gives up on them, in ticks: two days. */
    public static final int FORGET_TIME = 48000;

    /** The badgers asleep inside, saved; empty when they're out (or there are none). */
    private final List<CompoundTag> sleepers = new ArrayList<>();
    /** The badgers that live here, inside or out. */
    private final Set<UUID> clan = new LinkedHashSet<>();
    /** When the clan last came out, as a game time. */
    private long wentOut;
    /** The last night the clan dug, so the spoil heap grows once a night. */
    private long lastNightDug = Long.MIN_VALUE;
    /** The last day a cub might have been born, so it's one chance a morning. */
    private long lastCubDay = Long.MIN_VALUE;
    private int spoil;
    private int bugsEaten;

    public BadgerSettBlockEntity(BlockPos pos, BlockState state) {
        super(Badgers.SETT_BLOCK_ENTITY.get(), pos, state);
    }

    // --- The clan

    /** How many badgers live here, inside or out. */
    public int clanSize() {
        return clan.size();
    }

    /** Whether the clan has room for another badger. */
    public boolean hasRoom() {
        return clan.size() < MAX_CLAN;
    }

    public boolean isMember(BadgerEntity badger) {
        return clan.contains(badger.getUUID());
    }

    public boolean isMember(UUID id) {
        return clan.contains(id);
    }

    /** Whether anyone is asleep inside. */
    public boolean isOccupied() {
        return !sleepers.isEmpty();
    }

    /** How many badgers are asleep inside. */
    public int insideCount() {
        return sleepers.size();
    }

    /** How many grown badgers are asleep inside (a cub's saved age is below zero). */
    public int grownInside() {
        return (int) sleepers.stream().filter(tag -> tag.getInt("Age") >= 0).count();
    }

    /** Whether the badger with {@code id} is asleep inside. */
    public boolean isInside(UUID id) {
        return sleepers.stream().anyMatch(tag -> tag.hasUUID("UUID") && id.equals(tag.getUUID("UUID")));
    }

    public int spoil() {
        return spoil;
    }

    public int bugsEaten() {
        return bugsEaten;
    }

    /** Makes {@code badger} one of the clan (out and about for now), if there's room. Returns whether it lives here now. */
    public boolean join(BadgerEntity badger) {
        if (!isMember(badger)) {
            if (!hasRoom()) {
                return false;
            }
            clan.add(badger.getUUID());
        }
        badger.setHome(getBlockPos());
        setChanged();
        return true;
    }

    /** The badger with {@code id} no longer lives here (it died, or went to live elsewhere). */
    public void leave(UUID id) {
        if (clan.remove(id)) {
            setChanged();
        }
    }

    /** Whether {@code badger} may go in to sleep: one of the clan, not inside already. */
    public boolean canAdmit(BadgerEntity badger) {
        return badger.isAlive() && isMember(badger) && !isInside(badger.getUUID());
    }

    /**
     * {@code badger} comes home at dawn and goes in: it's saved in the sett and leaves the world. The first to come home after
     * a night out brings the night's digging with it, and the spoil heap grows. Returns whether it went in.
     */
    public boolean admit(BadgerEntity badger) {
        if (level == null || !canAdmit(badger)) {
            return false;
        }
        CompoundTag saved = new CompoundTag();
        badger.stopRiding();
        badger.ejectPassengers();
        badger.setTarget(null);
        if (!badger.save(saved)) {
            return false;
        }
        saved.remove("Leash");
        saved.remove("Passengers");
        badger.discard();
        sleepers.add(saved);
        long night = Badgers.nightOf(level); // the night it's coming home from (the count moves on at dusk)
        if (night != lastNightDug && badger.wasOutTonight()) {
            lastNightDug = night;
            spoil = Math.min(MAX_SPOIL, spoil + 1);
        }
        level.playSound(null, getBlockPos(), Badgers.DIG.get(), SoundSource.NEUTRAL, 0.6F, 1.0F);
        changed();
        return true;
    }

    /** Lets everyone asleep inside out, in front of the hole. Returns them (none if there were none, or none could come out). */
    public List<BadgerEntity> release(ServerLevel level) {
        List<BadgerEntity> out = new ArrayList<>();
        if (sleepers.isEmpty()) {
            return out;
        }
        Direction facing = getBlockState().hasProperty(BadgerSettBlock.FACING) ? getBlockState().getValue(BadgerSettBlock.FACING)
                : Direction.NORTH;
        Vec3 door = Badgers.doorOf(getBlockPos(), facing);
        int count = sleepers.size();
        int index = 0;
        for (CompoundTag tag : List.copyOf(sleepers)) {
            // Side by side across the mouth of the hole.
            double spread = (index++ - (count - 1) * 0.5) * 0.35;
            CompoundTag saved = tag;
            if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
                // A copy of it is about already (a sett copied in creative, say): this one gets a new name.
                saved = saved.copy();
                saved.remove("UUID");
            }
            Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
            if (!(entity instanceof BadgerEntity badger)) {
                if (entity != null) {
                    entity.discard();
                }
                sleepers.remove(tag);
                continue;
            }
            badger.moveTo(door.x + facing.getStepZ() * spread, door.y, door.z + facing.getStepX() * spread, facing.toYRot(), 0.0F);
            badger.setDeltaMovement(Vec3.ZERO);
            if (!level.addFreshEntity(badger)) {
                continue;
            }
            sleepers.remove(tag);
            if (!clan.contains(badger.getUUID())) {
                if (hasRoom()) {
                    clan.add(badger.getUUID());
                }
            }
            badger.setHome(clan.contains(badger.getUUID()) ? getBlockPos() : null);
            badger.setAsleep(false);
            out.add(badger);
        }
        wentOut = level.getGameTime();
        changed();
        return out;
    }

    /** One of the clan, out at night, ate the bugs off a crop. */
    public void recordMeal() {
        bugsEaten++;
        setChanged();
    }

    // --- The spoil heap

    public void setSpoil(int amount) {
        spoil = Mth.clamp(amount, 0, MAX_SPOIL);
        changed();
    }

    /**
     * Sifts one heap's worth of the spoil the badgers threw out: one roll of what they dug up
     * ({@link Badgers#SPOIL_FINDS}). Returns what turned up, or nothing if there's no spoil to sift.
     */
    public List<ItemStack> sift(ServerLevel level, @Nullable Player player) {
        if (spoil <= 0) {
            return List.of();
        }
        spoil--;
        changed();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(Badgers.SPOIL_FINDS);
        LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(getBlockPos()));
        if (player != null) {
            params.withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck());
        }
        return table.getRandomItems(params.create(LootContextParamSets.GIFT));
    }

    // --- Each tick

    /** Once a second: see {@link #tick}. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, BadgerSettBlockEntity sett) {
        if (level.getGameTime() % 20 != 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        sett.tick(server, Badgers.isNight(level));
    }

    /**
     * One second of the sett's life. At night everyone asleep inside comes out (with room at the hole). Of a morning, with two
     * or more grown badgers home and room in the clan, a cub may be born ({@code badgerCubChance}). A sett whose clan has been
     * out two whole days without coming home gives up on them.
     */
    public void tick(ServerLevel level, boolean night) {
        if (isOccupied()) {
            if (night && doorIsClear(level)) {
                List<BadgerEntity> out = release(level);
                if (!out.isEmpty()) {
                    out.getFirst().playSound(Badgers.SNUFFLE.get(), 0.8F, out.getFirst().getVoicePitch());
                }
            } else if (!night && grownInside() >= 2 && Badgers.dayOf(level) != lastCubDay) {
                lastCubDay = Badgers.dayOf(level);
                setChanged();
                if (hasRoom() && level.getRandom().nextDouble() < Badgers.cubChance()) {
                    addCub(level);
                }
            }
        } else if (!clan.isEmpty() && level.getGameTime() - wentOut > FORGET_TIME) {
            clan.clear();
            setChanged();
        }
    }

    /**
     * A cub is born in the sett: asleep inside with the clan, taking after two of the grown badgers here. Returns it (saved
     * inside, not in the world yet), or null if there's no room or no one to take after.
     */
    @Nullable
    public BadgerEntity addCub(ServerLevel level) {
        List<CompoundTag> grown = sleepers.stream().filter(tag -> tag.getInt("Age") >= 0).toList();
        if (!hasRoom() || grown.isEmpty()) {
            return null;
        }
        BadgerEntity cub = Badgers.ENTITY.get().create(level);
        if (cub == null) {
            return null;
        }
        BadgerEntity.Coat a = BadgerEntity.Coat.byName(grown.get(level.getRandom().nextInt(grown.size())).getString("Coat"));
        BadgerEntity.Coat b = BadgerEntity.Coat.byName(grown.get(level.getRandom().nextInt(grown.size())).getString("Coat"));
        cub.setCoat(BadgerEntity.Coat.inherit(a, b, level.getRandom()));
        cub.setAge(AgeableMob.BABY_START_AGE);
        cub.moveTo(Vec3.atBottomCenterOf(getBlockPos()));
        clan.add(cub.getUUID());
        cub.setHome(getBlockPos());
        CompoundTag saved = new CompoundTag();
        if (!cub.save(saved)) {
            clan.remove(cub.getUUID());
            return null;
        }
        cub.discard();
        sleepers.add(saved);
        changed();
        return cub;
    }

    /** Whether there's room in front of the hole for a badger to come out. */
    public boolean doorIsClear(Level level) {
        Direction facing = getBlockState().getValue(BadgerSettBlock.FACING);
        BlockPos front = getBlockPos().relative(facing);
        return level.getBlockState(front).getCollisionShape(level, front).isEmpty();
    }

    /** Saves, and shows how big the spoil heap is. Not while the sett is being broken. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.is(Badgers.SETT.get())) {
            BlockState shown = state.setValue(BadgerSettBlock.SPOIL, BadgerSettBlock.heapSize(spoil));
            if (shown != state) {
                level.setBlock(getBlockPos(), shown, 3);
            }
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!sleepers.isEmpty()) {
            ListTag list = new ListTag();
            list.addAll(sleepers);
            tag.put("Sleepers", list);
        }
        ListTag members = new ListTag();
        for (UUID id : clan) {
            members.add(NbtUtils.createUUID(id));
        }
        tag.put("Clan", members);
        tag.putLong("WentOut", wentOut);
        if (lastNightDug != Long.MIN_VALUE) {
            tag.putLong("LastNightDug", lastNightDug);
        }
        if (lastCubDay != Long.MIN_VALUE) {
            tag.putLong("LastCubDay", lastCubDay);
        }
        tag.putInt("Spoil", spoil);
        tag.putInt("BugsEaten", bugsEaten);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sleepers.clear();
        for (Tag entry : tag.getList("Sleepers", Tag.TAG_COMPOUND)) {
            sleepers.add((CompoundTag) entry);
        }
        clan.clear();
        for (Tag entry : tag.getList("Clan", Tag.TAG_INT_ARRAY)) {
            clan.add(NbtUtils.loadUUID((IntArrayTag) entry));
        }
        wentOut = tag.getLong("WentOut");
        lastNightDug = tag.contains("LastNightDug") ? tag.getLong("LastNightDug") : Long.MIN_VALUE;
        lastCubDay = tag.contains("LastCubDay") ? tag.getLong("LastCubDay") : Long.MIN_VALUE;
        spoil = Mth.clamp(tag.getInt("Spoil"), 0, MAX_SPOIL);
        bugsEaten = tag.getInt("BugsEaten");
    }
}
