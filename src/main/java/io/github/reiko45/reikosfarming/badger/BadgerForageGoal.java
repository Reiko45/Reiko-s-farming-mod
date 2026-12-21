package io.github.reiko45.reikosfarming.badger;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A badger foraging at night, the way a hedgehog does. Every couple of seconds it looks for crops with pests on them (slugs
 * and beetles) within {@code badgerRadius} blocks of its sett, or of itself with no sett (and 3 up or down), trundles to the
 * nearest, noses about it a moment and eats the lot. The crop is left alone, and so is blight. Once it has eaten its fill
 * ({@code badgerAppetite} crops) it stops for the night. A crop it can't get to is left be for a while.
 */
public class BadgerForageGoal extends Goal {
    /** How often it looks for bugs, in ticks. */
    private static final int LOOK_INTERVAL = 40;
    /** How far up and down it looks. */
    private static final int LOOK_HEIGHT = 3;
    /** How long it tries to reach a crop before giving up on it, in ticks. */
    private static final int GIVE_UP_TIME = 240;
    /** How long it leaves a crop it couldn't reach, in ticks. */
    private static final int IGNORE_TIME = 600;
    /** How close it has to be to eat, across: its path ends beside the crop, and it stops a little short of the end. */
    public static final double REACH = 1.6;

    private final BadgerEntity badger;
    private final Map<Long, Long> ignored = new HashMap<>();
    @Nullable
    private BlockPos crop;
    private int ticks;
    private int snuffling;
    private int nextLook;
    private boolean done;

    public BadgerForageGoal(BadgerEntity badger) {
        this.badger = badger;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!badger.isOut() || badger.isInLove() || badger.mealsLeft() <= 0 || !(badger.level() instanceof ServerLevel level)
                || !CropDiseases.enabled()) {
            return false;
        }
        if (--nextLook > 0) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL) + badger.getRandom().nextInt(20);
        crop = nearestBuggyCrop(level);
        return crop != null;
    }

    /** The nearest crop with bugs on it within its foraging grounds, that it isn't leaving be. */
    @Nullable
    public BlockPos nearestBuggyCrop(ServerLevel level) {
        int radius = Badgers.radius();
        long now = level.getGameTime();
        ignored.values().removeIf(until -> until < now);
        BlockPos home = badger.homeSett() != null ? badger.getHome() : null;
        Vec3 centre = home != null ? Vec3.atBottomCenterOf(home) : badger.position();
        AABB grounds = AABB.ofSize(centre, 2.0 * radius + 1.0, 2.0 * LOOK_HEIGHT + 1.0, 2.0 * radius + 1.0);
        Vec3 at = badger.position();
        return CropDiseases.afflictedIn(level, grounds, Affliction.PESTS).stream()
                .filter(pos -> !ignored.containsKey(pos.asLong()))
                .filter(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(centre.x, pos.getY(), centre.z) <= (double) radius * radius)
                .min(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(at)))
                .orElse(null);
    }

    @Override
    public boolean canContinueToUse() {
        return !done && crop != null && badger.isOut();
    }

    @Override
    public void start() {
        ticks = 0;
        snuffling = 0;
        done = false;
        walkTo();
    }

    private void walkTo() {
        if (crop != null) {
            badger.getNavigation().moveTo(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5, 1.15);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (crop == null || !(badger.level() instanceof ServerLevel level)) {
            done = true;
            return;
        }
        if (CropDiseases.getAffliction(level, crop) != Affliction.PESTS) {
            done = true; // sprayed, eaten by someone else, or the crop's gone
            return;
        }
        ticks++;
        Vec3 at = Vec3.atBottomCenterOf(crop);
        double dx = at.x - badger.getX();
        double dz = at.z - badger.getZ();
        boolean there = dx * dx + dz * dz <= REACH * REACH && Math.abs(at.y - badger.getY()) <= 1.5;
        if (!there) {
            if (ticks > GIVE_UP_TIME) {
                ignored.put(crop.asLong(), level.getGameTime() + IGNORE_TIME);
                done = true;
            } else if (ticks % 10 == 0 || badger.getNavigation().isDone()) {
                walkTo();
            }
            return;
        }
        badger.getNavigation().stop();
        badger.getLookControl().setLookAt(at.x, at.y + 0.1, at.z);
        if (snuffling == 0) {
            badger.snuffle();
        }
        if (++snuffling >= BadgerEntity.SNUFFLE_TIME) {
            badger.eatBugsOff(level, crop);
            done = true;
        }
    }

    @Override
    public void stop() {
        badger.getNavigation().stop();
        crop = null;
    }
}
