package io.github.reiko45.reikosfarming.ape;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * At dusk a great ape makes its bed: it goes back to last night's nest if that's still springy, or bends leaves and branches into a new
 * one ({@code apesBuildNests}), and sleeps there till morning. One that can't build sleeps where it is.
 */
class NestGoal extends Goal {
    /** How far off last night's nest can be for it to go back to it. */
    static final int NEST_RANGE = 20;
    /** How long it takes to make one, in ticks. */
    static final int BUILD_TIME = 60;
    private static final int GIVE_UP_TIME = 300;

    private final PrimateEntity ape;
    @Nullable
    private BlockPos nest;
    @Nullable
    private BlockPos spot;
    private int ticks;
    private int building;

    NestGoal(PrimateEntity ape) {
        this.ape = ape;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    /** Where it slept last, or null. */
    @Nullable
    BlockPos nest() {
        return nest;
    }

    @Override
    public boolean canUse() {
        if (!ape.level().isNight() || !ape.isAtEase() || ape.isLeashed() || ape.getRandom().nextInt(reducedTickDelay(30)) != 0) {
            return false;
        }
        spot = isGood(nest) && ape.blockPosition().closerThan(nest, NEST_RANGE) ? nest : ape.isBaby() || !Apes.buildNests() ? null : findSpot();
        return true;
    }

    private boolean isGood(@Nullable BlockPos pos) {
        if (pos == null) {
            return false;
        }
        BlockState state = ape.level().getBlockState(pos);
        return state.is(Apes.NEST.get()) && state.getValue(ApeNestBlock.AGE) < ApeNestBlock.WITHERED;
    }

    /** Somewhere to make a nest: on the ground where there's room, never on a field or a path. Null if there's nowhere. */
    @Nullable
    private BlockPos findSpot() {
        BlockPos at = ape.blockPosition();
        for (int i = 0; i < 12; i++) {
            BlockPos pos = i == 0 ? at : at.offset(ape.getRandom().nextInt(7) - 3, ape.getRandom().nextInt(3) - 1, ape.getRandom().nextInt(7) - 3);
            if (canNestAt(pos)) {
                return pos;
            }
        }
        return null;
    }

    boolean canNestAt(BlockPos pos) {
        BlockState there = ape.level().getBlockState(pos);
        BlockState below = ape.level().getBlockState(pos.below());
        if (there.is(Apes.NEST.get())) {
            return there.getValue(ApeNestBlock.AGE) < ApeNestBlock.WITHERED && ape.level() instanceof ServerLevel level
                    && !ApeNestBlock.isSleptIn(level, pos);
        }
        return (there.isAir() || there.canBeReplaced() && there.getFluidState().isEmpty() && !(there.getBlock() instanceof CropBlock))
                && below.is(Apes.NESTS_ON) && !(below.getBlock() instanceof FarmBlock) && below.isFaceSturdy(ape.level(), pos.below(), Direction.UP)
                && ape.level().getBlockState(pos.above()).getCollisionShape(ape.level(), pos.above()).isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        return ape.level().isNight() && !ape.isAlarmed() && !ape.isInWater() && ape.getTarget() == null && !ape.isLeashed();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        building = 0;
        ape.setAction(PrimateEntity.Action.NONE);
        if (spot != null) {
            ape.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.9);
        } else {
            ape.getNavigation().stop();
        }
    }

    @Override
    public void tick() {
        if (ape.isAsleep()) {
            return;
        }
        ticks++;
        if (spot == null) {
            if (ticks > 20) {
                ape.setAsleep(true);
            }
            return;
        }
        Vec3 bed = Vec3.atBottomCenterOf(spot);
        double flat = ape.position().subtract(bed).horizontalDistanceSqr();
        if (building == 0 && flat > 0.35 * 0.35) {
            if (ape.getNavigation().isDone()) {
                ape.getMoveControl().setWantedPosition(bed.x, bed.y, bed.z, 0.8);
            }
            if (ticks > GIVE_UP_TIME) {
                spot = null; // it'll do where it is
            }
            return;
        }
        ape.getNavigation().stop();
        if (!(ape.level() instanceof ServerLevel level)) {
            return;
        }
        if (building < BUILD_TIME && !level.getBlockState(spot).is(Apes.NEST.get())) {
            // Round and round, bending branches in under itself.
            building++;
            ape.setYRot(ape.getYRot() + 9.0F);
            ape.yBodyRot = ape.getYRot();
            if (building % 12 == 0) {
                BlockState leaves = Apes.NEST.get().defaultBlockState();
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, leaves), bed.x, bed.y + 0.3, bed.z, 12, 0.4, 0.1, 0.4, 0.05);
                ape.playSound(SoundEvents.AZALEA_LEAVES_PLACE, 0.7F, 0.8F + ape.getRandom().nextFloat() * 0.3F);
            }
            if (building == BUILD_TIME) {
                if (!canNestAt(spot)) {
                    spot = null;
                    return;
                }
                level.setBlock(spot, Apes.NEST.get().defaultBlockState(), Block.UPDATE_ALL);
                ape.setPos(bed.x, bed.y + 0.125, bed.z);
            }
            return;
        }
        nest = spot;
        ape.setAsleep(true);
    }

    @Override
    public void stop() {
        ape.setAsleep(false);
        ape.getNavigation().stop();
        spot = null;
    }
}
