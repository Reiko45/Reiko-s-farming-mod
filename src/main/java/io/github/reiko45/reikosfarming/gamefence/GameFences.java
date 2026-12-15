package io.github.reiko45.reikosfarming.gamefence;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.care.CareState;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Tall runs for the animals that leap fences: ostriches, emus and fallow deer (the entity tag
 * {@code reikosfarming:leaps_fences}).
 *
 * <p>An ordinary fence, wall or shut gate is a block and a half high, and such an animal clears it in a bound (see
 * {@link FenceLeaper}) when it's spooked (hurt in the last few seconds, or, for a wild deer, someone it doesn't trust coming
 * near) or unhappy, now and then, looking for a way out. A content animal stays put. Two fences stacked one on another are too
 * tall to clear, and so is the {@link GameFenceBlock Game Fence}: wire mesh on posts two blocks high, with a
 * {@link GameFenceGateBlock gate} of its own. Neither is ever leapt ({@code reikosfarming:leap_proof}).
 *
 * <p>All of it can be turned off ({@code fenceLeaping}); then these animals keep to any fence.
 */
public final class GameFences {
    /** How high the Game Fence and its gate stand, in pixels: two blocks. */
    public static final float HEIGHT = 32.0F;
    /** The highest barrier a leaper clears, in blocks above its feet: an ordinary fence's or wall's. */
    public static final double LEAP_HEIGHT = 1.5;
    /** How far round itself a leaper looks for a fence to clear, in blocks. */
    public static final int LEAP_REACH = 6;

    public static final DeferredBlock<GameFenceBlock> GAME_FENCE = ModRegistries.BLOCKS.register("game_fence",
            () -> new GameFenceBlock(properties()));
    public static final DeferredItem<BlockItem> GAME_FENCE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GAME_FENCE);
    public static final DeferredBlock<GameFenceGateBlock> GAME_FENCE_GATE = ModRegistries.BLOCKS.register("game_fence_gate",
            () -> new GameFenceGateBlock(WoodType.SPRUCE, properties()));
    public static final DeferredItem<BlockItem> GAME_FENCE_GATE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GAME_FENCE_GATE);

    /** The fence and its gate, after the Pasture Gate. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(GAME_FENCE_ITEM, GAME_FENCE_GATE_ITEM);

    /** The animals that leap an ordinary fence when they're spooked or unhappy: ostriches, emus and fallow deer. */
    public static final TagKey<EntityType<?>> LEAPERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("leaps_fences"));
    /** Fences, walls and gates no animal leaps, however low: the Game Fence and its gate. */
    public static final TagKey<Block> LEAP_PROOF = BlockTags.create(ReikosFarming.id("leap_proof"));
    /** What a leaper can bound over, if it's low enough and there's nothing on top: fences, walls and shut gates. */
    public static final TagKey<Block> LEAPABLE = BlockTags.create(ReikosFarming.id("leapable"));

    private GameFences() {
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.PODZOL)
                .forceSolidOn()
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.0F, 3.0F)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .ignitedByLava();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register() {
        // The blocks and items above are added when this class loads.
    }

    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.FENCE_LEAPING.get() : Config.FENCE_LEAPING.getDefault();
    }

    // ---- when an animal wants out

    /** Whether {@code animal} has been hurt in the last few seconds (what spooks it into a leap). */
    public static boolean isSpooked(Animal animal) {
        return animal.getLastHurtByMob() != null || animal.getLastDamageSource() != null;
    }

    /**
     * Whether {@code animal} would leap a fence to get away: a grown leaper, free (not on a lead or carrying anyone), that is
     * spooked or {@code scared} (a wild deer with someone coming near), or unhappy with its lot (see {@link AnimalCare}).
     */
    public static boolean wantsOut(Animal animal, boolean scared) {
        if (!enabled() || animal.isBaby() || animal.isLeashed() || animal.isVehicle() || animal.isPassenger()
                || !animal.getType().is(LEAPERS)) {
            return false;
        }
        return scared || isSpooked(animal) || isUnhappy(animal);
    }

    /** Whether animal care has {@code animal} unhappy. */
    public static boolean isUnhappy(Animal animal) {
        return AnimalCare.enabled() && AnimalCare.isCaredFor(animal)
                && AnimalCare.state(animal).moodLevel() == CareState.Mood.UNHAPPY;
    }

    // ---- what can be leapt

    /**
     * Whether a leaper can clear what's at {@code pos}: a fence, wall or shut gate (not a Game Fence) no higher than an ordinary
     * fence, with nothing standing on top of it, such as a second fence.
     */
    public static boolean canClear(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(LEAPABLE) || state.is(LEAP_PROOF)
                || state.getBlock() instanceof FenceGateBlock && state.getValue(FenceGateBlock.OPEN)) {
            return false;
        }
        VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.empty());
        if (shape.isEmpty() || shape.max(Direction.Axis.Y) > LEAP_HEIGHT + 1.0E-4) {
            return false;
        }
        BlockPos above = pos.above();
        return level.getBlockState(above).getCollisionShape(level, above, CollisionContext.empty()).isEmpty();
    }

    /** The height in blocks of the top of what's at {@code pos}, above the bottom of its block. */
    public static double topOf(BlockGetter level, BlockPos pos) {
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.empty());
        return shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
    }

    /**
     * Whether {@code mob} could stand at the bottom middle of {@code pos}: room for its whole body, and ground under it no more
     * than two blocks down.
     */
    public static boolean canStandAt(ServerLevel level, PathfinderMob mob, BlockPos pos) {
        AABB box = mob.getDimensions(mob.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos));
        if (!level.noCollision(mob, box) || level.containsAnyLiquid(box)) {
            return false;
        }
        for (int down = 1; down <= 3; down++) {
            BlockPos below = pos.below(down);
            if (!level.getBlockState(below).getCollisionShape(level, below, CollisionContext.empty()).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * The nearest fence {@code mob} can leap from where it is, within {@link #LEAP_REACH} blocks at its feet: one it can get to
     * the near side of and land on the far side of. When it's running from something ({@code awayFrom}), only fences it can leap
     * away from that. Null if there's none.
     */
    @Nullable
    public static FenceLeaper.Leap findLeap(ServerLevel level, PathfinderMob mob, @Nullable Vec3 awayFrom) {
        BlockPos feet = mob.blockPosition();
        FenceLeaper.Leap best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-LEAP_REACH, 0, -LEAP_REACH), feet.offset(LEAP_REACH, 0, LEAP_REACH))) {
            if (!canClear(level, pos)) {
                continue;
            }
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos approach = pos.relative(direction.getOpposite());
                BlockPos landing = pos.relative(direction);
                double distance = Vec3.atBottomCenterOf(approach).distanceToSqr(mob.position());
                if (distance >= bestDistance) {
                    continue;
                }
                if (awayFrom != null && Vec3.atBottomCenterOf(landing).distanceToSqr(awayFrom)
                        <= Vec3.atBottomCenterOf(approach).distanceToSqr(awayFrom)) {
                    continue;
                }
                if (!canStandAt(level, mob, approach) || !canStandAt(level, mob, landing)) {
                    continue;
                }
                best = new FenceLeaper.Leap(pos.immutable(), direction, approach.immutable(), landing.immutable(),
                        pos.getY() + topOf(level, pos));
                bestDistance = distance;
            }
        }
        return best;
    }
}
