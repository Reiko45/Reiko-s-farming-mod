package io.github.reiko45.reikosfarming.golem;

import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A Farm Golem's work: walk to the nearest ripe crop in its field and pick it, then the next nearest, and so on down the
 * rows; and once its basket is full, or nothing's ripe, take the harvest to the storage by its home. A crop or a chest it
 * can't get to is left alone for a minute. Called home by a Farm Bell, it only takes its harvest to the storage.
 */
final class FarmGolemWorkGoal extends Goal {
    /** How close it has to stand to a crop to pick it, and to a chest to fill it, in blocks. */
    static final double CROP_REACH = 1.7;
    static final double STORAGE_REACH = 2.2;
    private static final double SPEED = 0.9;
    /** Ticks it stops after each crop, for its arms to swing. */
    private static final int PAUSE = 6;
    /** How often it looks for work when it has none: once a second. */
    private static final int LOOK_INTERVAL = 20;
    /** How often it looks over its field again while it works. */
    private static final int RESCAN_INTERVAL = 40;
    private static final int GIVE_UP_TICKS = 300;
    private static final int UNREACHABLE_TICKS = 1200;
    private static final int MAX_REPATHS = 4;

    private final FarmGolemEntity golem;
    /** Crops and chests it couldn't get to, and the game time to try them again. */
    private final Map<BlockPos, Long> unreachable = new HashMap<>();
    @Nullable
    private BlockPos target;
    private boolean unloading;
    private List<BlockPos> ripe = List.of();
    private long scannedAt = -RESCAN_INTERVAL;
    private int lookCooldown;
    private int ticksOnTarget;
    private int repaths;
    private int pause;

    FarmGolemWorkGoal(FarmGolemEntity golem) {
        this.golem = golem;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (golem.isLeashed() || golem.getHome() == null) {
            return false;
        }
        if (lookCooldown > 0) {
            lookCooldown--;
            return false;
        }
        lookCooldown = reducedTickDelay(LOOK_INTERVAL);
        return chooseTarget();
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && !golem.isLeashed() && golem.getHome() != null && (unloading || !golem.isResting());
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        startOnTarget();
    }

    @Override
    public void stop() {
        target = null;
        golem.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (target == null) {
            return;
        }
        golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
        if (pause > 0) {
            if (--pause == 0) {
                nextTarget();
            }
            return;
        }
        if (unloading ? !golem.isStorage(target) : golem.isResting() || !RightClickHarvest.isRipeHarvestableCrop(golem.level().getBlockState(target))) {
            nextTarget(); // picked or broken by someone else meanwhile
            return;
        }
        if (golem.canReach(target, unloading ? STORAGE_REACH : CROP_REACH)) {
            golem.getNavigation().stop();
            if (unloading) {
                if (golem.unloadInto(target) == 0) {
                    giveUp(); // full after all: try another, or wait
                } else {
                    pause = PAUSE;
                }
            } else if (golem.harvest(target)) {
                pause = PAUSE;
            } else {
                nextTarget();
            }
            return;
        }
        if (++ticksOnTarget > GIVE_UP_TICKS) {
            giveUp();
        } else if (golem.getNavigation().isDone() && canPlanPath()) {
            if (++repaths > MAX_REPATHS) {
                giveUp();
            } else {
                walkToTarget();
            }
        }
    }

    /** Picks the next thing to do: the nearest ripe crop while there's room in its basket, then the storage by its home. */
    private boolean chooseTarget() {
        long now = golem.level().getGameTime();
        unreachable.values().removeIf(until -> until <= now);
        target = null;
        if (golem.hasRoom() && !golem.isResting()) {
            BlockPos crop = nearestRipe(now);
            if (crop != null) {
                target = crop;
                unloading = false;
                return true;
            }
        }
        if (!golem.basket().isEmpty()) {
            for (BlockPos storage : golem.storage()) {
                if (!unreachable.containsKey(storage) && golem.hasRoomFor(storage)) {
                    target = storage;
                    unloading = true;
                    return true;
                }
            }
        }
        return false;
    }

    /** The nearest ripe crop it hasn't given up on, from a look over its field at most {@value #RESCAN_INTERVAL} ticks old. */
    @Nullable
    private BlockPos nearestRipe(long now) {
        if (now - scannedAt >= RESCAN_INTERVAL) {
            ripe = golem.ripeCrops(pos -> true);
            scannedAt = now;
        }
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        Vec3 at = golem.position();
        for (BlockPos pos : ripe) {
            if (unreachable.containsKey(pos) || !RightClickHarvest.isRipeHarvestableCrop(golem.level().getBlockState(pos))) {
                continue;
            }
            double distance = Vec3.atBottomCenterOf(pos).distanceToSqr(at);
            if (distance < best) {
                best = distance;
                nearest = pos;
            }
        }
        return nearest;
    }

    private void nextTarget() {
        if (chooseTarget()) {
            startOnTarget();
        }
    }

    private void startOnTarget() {
        repaths = 0;
        ticksOnTarget = 0;
        walkToTarget();
    }

    /** Leaves the current target alone for a while and moves on. */
    private void giveUp() {
        if (target != null) {
            unreachable.put(target, golem.level().getGameTime() + UNREACHABLE_TICKS);
        }
        nextTarget();
    }

    private void walkToTarget() {
        if (target == null) {
            return;
        }
        if (golem.canReach(target, unloading ? STORAGE_REACH : CROP_REACH)) {
            golem.getNavigation().stop();
            return;
        }
        if (!canPlanPath()) {
            return; // mid-step, or only just set down: tick() tries again once it's on its feet
        }
        Path path = golem.getNavigation().createPath(target, 1);
        if (path == null || !path.canReach()) {
            unreachable.put(target, golem.level().getGameTime() + UNREACHABLE_TICKS);
            target = null;
            return;
        }
        golem.getNavigation().moveTo(path, SPEED);
    }

    /** Paths can only be planned from the ground (or swimming): not mid-jump, nor the tick it's set down. */
    private boolean canPlanPath() {
        return golem.onGround() || golem.isInLiquid();
    }
}
