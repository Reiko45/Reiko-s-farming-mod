package io.github.reiko45.reikosfarming.shore;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The water's edge, for the animals that live there: herons and kingfishers on rivers and ponds, seals and penguins on beaches and
 * the ice. Where there's water and where there's shore, what fish they may take, and the blocks players set out for them.
 */
public final class Shores {
    /** What herons, seals and penguins eat, follow and breed on: raw fish. */
    public static final TagKey<Item> FISH = ItemTags.create(ReikosFarming.id("shore_animal_food"));
    /** The wild fish seals and penguins chase down at sea: cod, salmon, tropical fish. */
    public static final TagKey<EntityType<?>> PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("shore_animal_prey"));
    /** What sends them all off, into the water or into the air: wolves, bears, dogs, foxes and alligators. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("shore_animal_threats"));
    /** What seals and penguins come ashore on: sand, gravel, stone, snow and ice. */
    public static final TagKey<Block> GROUND = BlockTags.create(ReikosFarming.id("shore_ground"));
    /** The coast: where a wild seal or a pair of penguins may come to a raft or a nest box. */
    public static final TagKey<Biome> COASTS = TagKey.create(Registries.BIOME, ReikosFarming.id("shore_animal_coasts"));

    /** Seals and penguins may come up on ice, which vanilla keeps for polar bears. */
    public static final SpawnPlacementType ON_SHORE = (level, pos, type) -> type != null && level.getWorldBorder().isWithinBounds(pos)
            && isShore(level, pos) && isEmptyFor(level, pos, type) && isEmptyFor(level, pos.above(), type);

    private Shores() {
    }

    private static boolean isEmptyFor(LevelReader level, BlockPos pos, EntityType<?> type) {
        BlockState state = level.getBlockState(pos);
        return NaturalSpawner.isValidEmptySpawnBlock(level, pos, state, state.getFluidState(), type);
    }

    // --- Water and land

    public static boolean isWater(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    /** Whether something could stand (or stick its head up) at {@code pos}: nothing in the way, and it's dry. */
    public static boolean isOpen(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
    }

    /** Whether {@code pos} is the top of open water: water, with air over it. */
    public static boolean isSurface(BlockGetter level, BlockPos pos) {
        return isWater(level, pos) && isOpen(level, pos.above());
    }

    /** Whether {@code pos} is just above ground a seal or a penguin comes ashore on ({@link #GROUND}), and dry. */
    public static boolean isShore(BlockGetter level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).is(GROUND) && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) && isOpen(level, pos);
    }

    /** Whether the ground under {@code pos} runs down into open water right beside it. */
    public static boolean isWatersEdge(BlockGetter level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (isSurface(level, pos.relative(side).below())) {
                return true;
            }
        }
        return false;
    }

    /** The nearest place to {@code pos}, within {@code radius} blocks (and {@code height} up or down), that {@code test}s true, or null. */
    @Nullable
    public static BlockPos nearest(LevelReader level, BlockPos pos, int radius, int height, Predicate<BlockPos> test) {
        return BlockPos.findClosestMatch(pos, radius, height, at -> level.hasChunkAt(at) && test.test(at)).map(BlockPos::immutable).orElse(null);
    }

    /** The nearest open water within {@code radius} blocks of {@code pos}, at least {@code depth} blocks deep, or null. */
    @Nullable
    public static BlockPos waterNear(LevelReader level, BlockPos pos, int radius, int depth) {
        return nearest(level, pos, radius, 4, at -> isSurface(level, at) && (depth < 2 || isWater(level, at.below(depth - 1))));
    }

    /** How many blocks of open water there are within {@code radius} blocks of {@code pos}, down to {@code drop} below it. */
    public static int openWaterNear(LevelReader level, BlockPos pos, int radius, int drop) {
        int found = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -drop, -radius), pos.offset(radius, 0, radius))) {
            if (level.hasChunkAt(at) && isSurface(level, at)) {
                found++;
            }
        }
        return found;
    }

    // --- Fish

    /**
     * Whether a seal or a penguin may take {@code fish}: a wild fish in the water ({@link #PREY}), never one with a name or one
     * swimming in a Fish Feeder's pond.
     */
    public static boolean isWildFish(Entity fish) {
        return fish.isAlive() && fish.getType().is(PREY) && fish.isInWater() && !fish.hasCustomName()
                && fish.level() instanceof ServerLevel level && PondFishing.feederCovering(level, fish.position()).isEmpty();
    }

    // --- What players set out for them

    /** The blocks of point of interest {@code poi} within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<BlockPos> blocksNear(ServerLevel level, ResourceKey<PoiType> poi, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(poi), at -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .toList();
    }

    /** Runs {@code each} once for every block of point of interest {@code poi} within {@code reach} blocks of a player. */
    public static void eachNearPlayers(ServerLevel level, ResourceKey<PoiType> poi, int reach, Consumer<BlockPos> each) {
        LongSet seen = new LongOpenHashSet();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (BlockPos at : blocksNear(level, poi, player.blockPosition(), reach)) {
                if (seen.add(at.asLong())) {
                    each.accept(at);
                }
            }
        }
    }
}
