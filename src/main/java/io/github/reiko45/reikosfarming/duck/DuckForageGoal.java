package io.github.reiko45.reikosfarming.duck;

import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A duck eating the bugs off crops. Every couple of seconds it looks for crops with pests on them within
 * {@code duckPestRadius} blocks (and 3 up or down), waddles to the nearest, and pecks at it until the bugs are gone. The
 * crop itself is left alone, and so is blight. Eating bugs is a treat for a duck: it fills it up a little and cheers
 * it up. A crop it can't get to is left be for a while.
 */
public class DuckForageGoal extends Goal {
    /** How often it looks for bugs, in ticks. */
    private static final int LOOK_INTERVAL = 40;
    /** How far up and down it looks. */
    private static final int LOOK_HEIGHT = 3;
    /** How long it pecks at a crop before the bugs are all eaten, in ticks. */
    public static final int PECK_TIME = 30;
    /** How long it tries to reach a crop before giving up on it, in ticks. */
    private static final int GIVE_UP_TIME = 200;
    /** How long it leaves a crop it couldn't reach, in ticks. */
    private static final int IGNORE_TIME = 600;
    /**
     * How close it has to be to peck, across. Its path ends next to the crop, and it stops up to half a block short of
     * the path's end, so this is a little over one and a half blocks.
     */
    private static final double REACH = 1.6;

    private final DuckEntity duck;
    private final Map<Long, Long> ignored = new HashMap<>();
    @Nullable
    private BlockPos crop;
    private int ticks;
    private int pecking;
    private int nextLook;
    private boolean done;

    public DuckForageGoal(DuckEntity duck) {
        this.duck = duck;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (duck.isBaby() || duck.isInLove() || !(duck.level() instanceof ServerLevel level) || !CropDiseases.enabled()) {
            return false;
        }
        if (--nextLook > 0) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL) + duck.getRandom().nextInt(20);
        crop = nearestBuggyCrop(level);
        return crop != null;
    }

    /** The nearest crop with bugs on it in reach, that it isn't leaving be. */
    @Nullable
    BlockPos nearestBuggyCrop(ServerLevel level) {
        int radius = Ducks.pestRadius() * Breeds.pestReach(duck); // an Indian Runner looks twice as far
        long now = level.getGameTime();
        ignored.values().removeIf(until -> until < now);
        AABB around = duck.getBoundingBox().inflate(radius, LOOK_HEIGHT, radius);
        Vec3 at = duck.position();
        return CropDiseases.afflictedIn(level, around, Affliction.PESTS).stream()
                .filter(pos -> !ignored.containsKey(pos.asLong()))
                .min(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(at)))
                .orElse(null);
    }

    @Override
    public boolean canContinueToUse() {
        return !done && crop != null;
    }

    @Override
    public void start() {
        ticks = 0;
        pecking = 0;
        done = false;
        walkTo();
    }

    private void walkTo() {
        if (crop != null) {
            duck.getNavigation().moveTo(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5, 1.1);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (crop == null || !(duck.level() instanceof ServerLevel level)) {
            done = true;
            return;
        }
        if (CropDiseases.getAffliction(level, crop) != Affliction.PESTS) {
            done = true; // sprayed, shooed off, or the crop's gone
            return;
        }
        ticks++;
        Vec3 at = Vec3.atBottomCenterOf(crop);
        double dx = at.x - duck.getX();
        double dz = at.z - duck.getZ();
        boolean there = dx * dx + dz * dz <= REACH * REACH && Math.abs(at.y - duck.getY()) <= 1.5;
        if (!there) {
            if (ticks > GIVE_UP_TIME) {
                ignored.put(crop.asLong(), level.getGameTime() + IGNORE_TIME);
                done = true;
            } else if (ticks % 10 == 0 || duck.getNavigation().isDone()) {
                walkTo();
            }
            return;
        }
        duck.getNavigation().stop();
        duck.getLookControl().setLookAt(at.x, at.y + 0.2, at.z);
        if (pecking % DuckEntity.PECK_TICKS == 0) {
            duck.peck();
        }
        if (++pecking >= PECK_TIME) {
            eat(level, crop);
            done = true;
        }
    }

    /** Eats the bugs on {@code crop}: they're gone, and the duck has had a snack. */
    void eat(ServerLevel level, BlockPos crop) {
        CropDiseases.forget(level, crop);
        level.sendParticles(ParticleTypes.POOF, crop.getX() + 0.5, crop.getY() + 0.4, crop.getZ() + 0.5, 4, 0.2, 0.15, 0.2, 0.0);
        duck.playSound(SoundEvents.GENERIC_EAT, 0.6F, 1.5F);
        AnimalCare.snack(duck);
    }

    @Override
    public void stop() {
        duck.getNavigation().stop();
        crop = null;
    }
}
