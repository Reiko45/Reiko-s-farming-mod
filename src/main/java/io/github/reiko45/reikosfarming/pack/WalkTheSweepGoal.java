package io.github.reiko45.reikosfarming.pack;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * A hitched animal walks its Mill Sweep round: always a little further round the ring under the arm. Nothing else moves it
 * while it's hitched (it doesn't stroll off, panic or stop to graze), unless it's led away or ridden.
 */
public class WalkTheSweepGoal extends Goal {
    /** How fast it walks, as a share of its own speed: a steady plod. */
    public static final double PACE = 0.9;

    private final PathfinderMob mob;
    private MillSweepBlockEntity sweep;

    public WalkTheSweepGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!MillSweeps.isHitched(mob) || mob.isLeashed() || mob.isVehicle() || mob.isPassenger()) {
            return false;
        }
        sweep = MillSweeps.sweepOf(mob);
        if (sweep == null) {
            BlockPos at = MillSweeps.hitchedTo(mob);
            if (at != null && mob.level().isLoaded(at)) {
                // Its sweep is gone, or let it go while it was away: it's free, and its lead drops off.
                mob.removeData(MillSweeps.HITCHED);
                mob.spawnAtLocation(Items.LEAD);
            }
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        mob.getNavigation().stop();
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        sweep = null;
    }

    @Override
    public void tick() {
        if (sweep == null) {
            return;
        }
        if (mob instanceof AbstractHorse horse && (horse.isEating() || horse.isStanding())) {
            horse.setEating(false);
            horse.setStanding(false);
        }
        if (!sweep.getTurn().turning() && sweep.getTurn().status() != MillSweepBlockEntity.Status.NO_ANIMAL) {
            // Blocked, or too sick to work: it stands at the arm.
            mob.getNavigation().stop();
            return;
        }
        Vec3 next = sweep.nextStep(mob.position());
        mob.getMoveControl().setWantedPosition(next.x, next.y, next.z, PACE);
        mob.getLookControl().setLookAt(next.x, next.y + mob.getEyeHeight(), next.z);
    }
}
