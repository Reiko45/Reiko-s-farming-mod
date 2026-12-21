package io.github.reiko45.reikosfarming.squirrel;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Iterator;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The nuts squirrels have buried in a level, each under a block of ground: what nut, whose cache it is, when it was buried
 * and the Squirrel Feeder it came from (if any). A squirrel digs some of its own up again when it's hungry; one left for
 * {@code squirrelSproutDays} comes up as a sapling ({@code squirrelSproutChance} of the time) or rots.
 */
public final class NutCaches extends SavedData {
    private static final String NAME = "reikosfarming_nut_caches";
    /** How often caches are looked over to see whether any has lain long enough, in ticks. */
    public static final int CHECK_INTERVAL = 100;
    /** The most caches one squirrel keeps track of: past this it eats what it finds. */
    public static final int MAX_PER_SQUIRREL = 32;
    /** The most caches kept in a level: past this the oldest are forgotten. */
    public static final int MAX_CACHES = 4096;

    /** A buried nut. */
    public record Cache(Item nut, @Nullable UUID owner, long buriedAt, @Nullable BlockPos feeder) {
        public boolean isOwnedBy(UUID squirrel) {
            return squirrel.equals(owner);
        }
    }

    private final Long2ObjectMap<Cache> caches = new Long2ObjectOpenHashMap<>();

    private static final SavedData.Factory<NutCaches> FACTORY = new SavedData.Factory<>(NutCaches::new, NutCaches::load, null);

    public static NutCaches get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** How many nuts are buried in the level. */
    public int size() {
        return caches.size();
    }

    /** The nut buried under {@code ground}, or null. */
    @Nullable
    public Cache at(BlockPos ground) {
        return caches.get(ground.asLong());
    }

    /** Whether a nut is buried within {@code reach} blocks (side to side) of {@code ground}. */
    public boolean hasCacheNear(BlockPos ground, int reach) {
        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-reach, -1, -reach), ground.offset(reach, 1, reach))) {
            if (caches.containsKey(pos.asLong())) {
                return true;
            }
        }
        return false;
    }

    /** How many caches {@code squirrel} has. */
    public int countOf(UUID squirrel) {
        int count = 0;
        for (Cache cache : caches.values()) {
            if (cache.isOwnedBy(squirrel)) {
                count++;
            }
        }
        return count;
    }

    /** The nearest of {@code squirrel}'s caches within {@code radius} blocks of {@code pos}, or null. */
    @Nullable
    public BlockPos nearestOf(UUID squirrel, BlockPos pos, int radius) {
        BlockPos best = null;
        double bestDistance = (double) radius * radius;
        for (Long2ObjectMap.Entry<Cache> entry : caches.long2ObjectEntrySet()) {
            if (!entry.getValue().isOwnedBy(squirrel)) {
                continue;
            }
            BlockPos at = BlockPos.of(entry.getLongKey());
            double distance = at.distSqr(pos);
            if (distance <= bestDistance) {
                best = at;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Buries {@code nut} under {@code ground} for {@code owner} (null for nobody's). Returns whether it did (one to a block). */
    public boolean bury(BlockPos ground, ItemStack nut, @Nullable UUID owner, long now, @Nullable BlockPos feeder) {
        if (nut.isEmpty() || caches.containsKey(ground.asLong())) {
            return false;
        }
        if (caches.size() >= MAX_CACHES) {
            forgetOldest();
        }
        caches.put(ground.asLong(), new Cache(nut.getItem(), owner, now, feeder == null ? null : feeder.immutable()));
        setDirty();
        return true;
    }

    /** Takes the nut buried under {@code ground} out: returns it, or nothing if there's none. */
    public ItemStack dig(BlockPos ground) {
        Cache cache = caches.remove(ground.asLong());
        if (cache == null) {
            return ItemStack.EMPTY;
        }
        setDirty();
        return new ItemStack(cache.nut());
    }

    private void forgetOldest() {
        long oldestKey = 0L;
        long oldest = Long.MAX_VALUE;
        for (Long2ObjectMap.Entry<Cache> entry : caches.long2ObjectEntrySet()) {
            if (entry.getValue().buriedAt() < oldest) {
                oldest = entry.getValue().buriedAt();
                oldestKey = entry.getLongKey();
            }
        }
        caches.remove(oldestKey);
    }

    // --- Coming up

    /** Every few seconds: each cache that has lain {@code squirrelSproutDays} in a loaded chunk comes up or rots. */
    public void tick(ServerLevel level) {
        if (caches.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        long due = Squirrels.sproutTime();
        double chance = Squirrels.sproutChance();
        boolean changed = false;
        Iterator<Long2ObjectMap.Entry<Cache>> entries = caches.long2ObjectEntrySet().iterator();
        while (entries.hasNext()) {
            Long2ObjectMap.Entry<Cache> entry = entries.next();
            BlockPos ground = BlockPos.of(entry.getLongKey());
            Cache cache = entry.getValue();
            if (now - cache.buriedAt() < due || !level.isLoaded(ground)) {
                continue;
            }
            // Read before removing: a removed entry no longer points at its value.
            entries.remove();
            changed = true;
            if (level.getRandom().nextDouble() < chance) {
                sprout(level, ground, cache);
            }
        }
        if (changed) {
            setDirty();
        }
    }

    /**
     * The nut {@code cache} under {@code ground} comes up as its sapling, if it has one, the ground's still soft, and there's
     * room above. Returns whether it did. (The cache is forgotten either way, by {@link #tick}.)
     */
    public static boolean sprout(ServerLevel level, BlockPos ground, Cache cache) {
        Block sapling = Squirrels.sproutOf(new ItemStack(cache.nut()));
        if (sapling == null) {
            return false;
        }
        BlockPos at = ground.above();
        BlockState state = sapling.defaultBlockState();
        BlockState there = level.getBlockState(at);
        if (!level.getBlockState(ground).is(Squirrels.CACHE_GROUND) || !there.canBeReplaced() || !level.getFluidState(at).isEmpty()
                || !state.canSurvive(level, at)) {
            return false;
        }
        level.setBlock(at, state, 3);
        level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, at, 0);
        if (cache.feeder() != null && level.isLoaded(cache.feeder())
                && level.getBlockEntity(cache.feeder()) instanceof SquirrelFeederBlockEntity feeder) {
            feeder.recordSapling();
        }
        return true;
    }

    // --- Saving

    private static NutCaches load(CompoundTag tag, HolderLookup.Provider registries) {
        NutCaches data = new NutCaches();
        ListTag list = tag.getList("Caches", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Nut"));
            Item nut = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
            if (nut == Items.AIR) {
                continue;
            }
            data.caches.put(entry.getLong("Pos"), new Cache(nut, entry.hasUUID("Owner") ? entry.getUUID("Owner") : null,
                    entry.getLong("Buried"), NbtUtils.readBlockPos(entry, "Feeder").orElse(null)));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Long2ObjectMap.Entry<Cache> entry : caches.long2ObjectEntrySet()) {
            Cache cache = entry.getValue();
            CompoundTag saved = new CompoundTag();
            saved.putLong("Pos", entry.getLongKey());
            saved.putString("Nut", BuiltInRegistries.ITEM.getKey(cache.nut()).toString());
            if (cache.owner() != null) {
                saved.putUUID("Owner", cache.owner());
            }
            saved.putLong("Buried", cache.buriedAt());
            if (cache.feeder() != null) {
                saved.put("Feeder", NbtUtils.writeBlockPos(cache.feeder()));
            }
            list.add(saved);
        }
        tag.put("Caches", list);
        return tag;
    }
}
