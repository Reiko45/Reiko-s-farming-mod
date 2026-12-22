package io.github.reiko45.reikosfarming.bear;

import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A hungry bear fishing. With wild fish about (never those of a Fish Feeder's pond) it wades in after the nearest and swats it
 * out of the water; with none in sight it stands in the shallows of a river or a good-sized pond, watching the water, and
 * comes up with a salmon now and then ({@code bearCatchChance}). The catch goes ashore in its mouth.
 */
public class BearFishGoal extends Goal {
    /** How often it thinks of fishing, in ticks. */
    private static final int LOOK_INTERVAL = 160;
    /** How far round it looks for fish, and for water. */
    public static final int LOOK_RADIUS = 12;
    /** How close a fish has to be for it to swat it. */
    public static final double REACH = 2.4;
    /** How long it chases a fish, in ticks. */
    private static final int CHASE_TIME = 240;
    /** How long it watches the water for, in ticks. */
    public static final int WATCH_TIME = 160;
    /** How much open water, in the 5x5 round it, a spot needs to be worth fishing. */
    private static final int ENOUGH_WATER = 9;

    private final BearEntity bear;
    @Nullable
    private Entity fish;
    @Nullable
    private BlockPos spot;
    private int ticks;
    private int watching;
    private int nextLook;
    private boolean done;

    public BearFishGoal(BearEntity bear) {
        this.bear = bear;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** The nearest wild fish within {@value #LOOK_RADIUS} blocks it might catch, or null. */
    @Nullable
    public static Entity fishNear(BearEntity bear) {
        return bear.level().getEntities(bear, bear.getBoundingBox().inflate(LOOK_RADIUS, 4.0, LOOK_RADIUS), Otters::isPrey)
                .stream().min(Comparator.comparingDouble(bear::distanceToSqr)).orElse(null);
    }

    /**
     * Whether {@code pos} is somewhere to fish from: the top of shallow water (ground within a block of the bottom of it), by the
     * bank, with a good stretch of water round it, and not a Fish Feeder's pond.
     */
    public static boolean isFishingSpot(ServerLevel level, BlockPos pos) {
        if (!isTopWater(level, pos)) {
            return false;
        }
        BlockPos bed = level.getFluidState(pos.below()).isEmpty() ? pos.below() : pos.below(2);
        if (!level.getBlockState(bed).isFaceSturdy(level, bed, Direction.UP)) {
            return false;
        }
        boolean bank = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos beside = pos.relative(side);
            bank |= level.getBlockState(beside).isFaceSturdy(level, beside, Direction.UP);
        }
        if (!bank) {
            return false;
        }
        int water = 0;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))) {
            if (isTopWater(level, near)) {
                water++;
            }
        }
        return water >= ENOUGH_WATER && PondFishing.feederCovering(level, Vec3.atCenterOf(pos)).isEmpty();
    }

    private static boolean isTopWater(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).isAir();
    }

    /** The nearest spot to fish from within {@value #LOOK_RADIUS} blocks, or null. */
    @Nullable
    public static BlockPos spotNear(ServerLevel level, BearEntity bear) {
        BlockPos at = bear.blockPosition();
        BlockPos best = null;
        for (BlockPos pos : BlockPos.withinManhattan(at, LOOK_RADIUS, 3, LOOK_RADIUS)) {
            if (isFishingSpot(level, pos)) {
                best = pos.immutable();
                break;
            }
        }
        return best;
    }

    @Override
    public boolean canUse() {
        if (!bear.isForaging() || !(bear.level() instanceof ServerLevel level) || !bear.onGround() && !bear.isInWater() || --nextLook > 0) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL) + bear.getRandom().nextInt(40);
        fish = fishNear(bear);
        spot = fish != null ? null : spotNear(level, bear);
        return fish != null || spot != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && bear.isForaging() && (fish != null || spot != null);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        watching = 0;
        done = false;
    }

    @Override
    public void tick() {
        if (!(bear.level() instanceof ServerLevel level)) {
            return;
        }
        if (fish != null) {
            chase(level, fish);
        } else if (spot != null) {
            watch(level, spot);
        }
        ticks++;
    }

    private void chase(ServerLevel level, Entity prey) {
        if (!Otters.isPrey(prey) || ticks > CHASE_TIME) {
            done = true;
            return;
        }
        bear.getLookControl().setLookAt(prey, 30.0F, 30.0F);
        if (bear.distanceToSqr(prey) <= REACH * REACH) {
            catchFish(level, bear, prey);
            done = true;
        } else if (ticks % 10 == 0) {
            bear.getNavigation().moveTo(prey, 1.2);
        }
    }

    private void watch(ServerLevel level, BlockPos water) {
        Vec3 middle = Vec3.atCenterOf(water);
        double dx = middle.x - bear.getX();
        double dz = middle.z - bear.getZ();
        if (watching == 0 && dx * dx + dz * dz > REACH * REACH) {
            if (ticks > CHASE_TIME) {
                done = true;
            } else if (ticks % 20 == 0) {
                bear.getNavigation().moveTo(bear.getNavigation().createPath(water, 1), 0.9);
            }
            return;
        }
        bear.getNavigation().stop();
        bear.getLookControl().setLookAt(middle.x, middle.y - 0.5, middle.z);
        if (++watching >= WATCH_TIME) {
            swat(level, bear, middle);
            if (bear.getRandom().nextDouble() < Bears.catchChance()) {
                bear.setCatch(new ItemStack(bear.getRandom().nextInt(4) == 0 ? Items.COD : Items.SALMON));
            }
            done = true;
        }
    }

    /** {@code bear} swats {@code prey} out of the water, and has it in its mouth. */
    public static void catchFish(ServerLevel level, BearEntity bear, Entity prey) {
        swat(level, bear, prey.position());
        ItemStack caught = Otters.catchOf(prey);
        prey.discard();
        bear.setCatch(caught.isEmpty() ? new ItemStack(Items.SALMON) : caught);
    }

    private static void swat(ServerLevel level, BearEntity bear, Vec3 at) {
        bear.swipe();
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.5, at.z, 24, 0.5, 0.2, 0.5, 0.2);
        bear.playSound(SoundEvents.GENERIC_SPLASH, 0.6F, 1.0F);
    }

    @Override
    public void stop() {
        bear.getNavigation().stop();
        fish = null;
        spot = null;
    }
}
