package io.github.reiko45.reikosfarming.bigcat;

import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * A tiger: the biggest cat of all, alone in the jungle, and the only one that likes water. It swims across rivers without a second
 * thought and spends the hot part of the day lying in the shallows if there are any near. One in a hundred is white.
 */
public class TigerEntity extends BigCatEntity {
    public static final List<String> COATS = List.of("orange", "white");
    public static final double WARN_RANGE = 7.0;
    public static final double CUB_RANGE = 11.0;
    /** One wild tiger in this many is white. */
    public static final int WHITE_ODDS = 100;
    /** How far off it goes for a pool to lie in. */
    private static final int POOL_SEARCH = 10;

    public TigerEntity(EntityType<? extends TigerEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(50.0, 0.25, 11.0);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public double warnDistance() {
        return WARN_RANGE;
    }

    @Override
    public double guardDistance() {
        return CUB_RANGE;
    }

    @Override
    public boolean huntsLargePrey() {
        return true;
    }

    @Override
    protected boolean keepsOutOfSight() {
        return false;
    }

    // --- Water

    /** Whether {@code pos} is water just deep enough to lie in. */
    private static boolean isShallows(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(pos.above()).isAir()
                && level.getBlockState(pos.below()).isSolid();
    }

    /** The nearest shallow water it can get to, if there is any, or else what any cat would like. */
    @Override
    protected BlockPos restingPlace() {
        BlockPos at = blockPosition();
        BlockPos best = null;
        for (BlockPos pos : BlockPos.withinManhattan(at, POOL_SEARCH, 3, POOL_SEARCH)) {
            if (isShallows(level(), pos)) {
                best = pos.immutable(); // they come nearest first
                break;
            }
        }
        if (best != null) {
            Path way = WayThere.plan(this, best, 0);
            if (way != null && way.canReach()) {
                return best;
            }
        }
        return super.restingPlace();
    }

    @Override
    protected boolean canSleepHere() {
        return super.canSleepHere() || isInWater() && isShallows(level(), blockPosition());
    }

    @Override
    protected float getWaterSlowDown() {
        return 0.92F;
    }

    // --- The rest

    @Override
    protected String wildCoat(ServerLevelAccessor level) {
        return random.nextInt(WHITE_ODDS) == 0 ? "white" : "orange";
    }

    @Override
    protected int litter() {
        return 3;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return BigCats.TIGER_ROAR.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAwakeSound() {
        return BigCats.TIGER_CHUFF.get();
    }
}
