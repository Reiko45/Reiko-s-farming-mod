package io.github.reiko45.reikosfarming.swan;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import java.util.EnumSet;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;

/**
 * A swan (or a call duck) grazing Pond Algae off the water: it looks for a patch within its grazing radius, swims over, upends
 * (a duck just dabbles) and eats it, which clears that spot of the pond. Then it waits its grazing time before the next.
 */
public class AlgaeGrazeGoal extends Goal {
    /** How close it has to be to a patch to reach it, in blocks, past its own half width. */
    public static final double REACH = 1.2;
    /** How long it tries to reach a patch before it gives up on it, in ticks. */
    private static final int GIVE_UP = 300;

    private final PathfinderMob mob;
    private final IntSupplier radius;
    private final IntSupplier waitTime;
    private final Predicate<PathfinderMob> grazes;
    @Nullable
    private BlockPos target;
    private int ticks;
    /** Ticks left until the bite, once it's upended over the patch; -1 until then. */
    private int biteIn = -1;
    /** When it may graze next, in game time. */
    private long nextGraze;

    /** A swan's: it grazes {@code radius} blocks round itself and waits {@code waitTime} ticks between patches. */
    public AlgaeGrazeGoal(PathfinderMob mob, IntSupplier radius, IntSupplier waitTime) {
        this(mob, radius, waitTime, grazer -> true);
    }

    /** As above, but only while {@code grazes} holds for it (a duck grazes only if it's a call duck). */
    public AlgaeGrazeGoal(PathfinderMob mob, IntSupplier radius, IntSupplier waitTime, Predicate<PathfinderMob> grazes) {
        this.mob = mob;
        this.radius = radius;
        this.waitTime = waitTime;
        this.grazes = grazes;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (mob.isBaby() || mob.isPassenger() || mob.isLeashed() || mob.level().getGameTime() < nextGraze || !grazes.test(mob)
                || mob instanceof Animal animal && animal.isInLove() || mob.getRandom().nextInt(reducedTickDelay(20)) != 0) {
            return false;
        }
        target = PondAlgae.nearest(mob.level(), mob.blockPosition(), radius.getAsInt());
        if (target == null) {
            nextGraze = mob.level().getGameTime() + 100; // a clear pond: look again in a while
        }
        return target != null;
    }

    @Override
    public void start() {
        ticks = 0;
        biteIn = -1;
        moveToTarget();
    }

    private void moveToTarget() {
        if (target != null) {
            mob.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && ticks < GIVE_UP && PondAlgae.isAlgae(mob.level(), target);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (target == null) {
            return;
        }
        mob.getLookControl().setLookAt(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
        if (biteIn >= 0) {
            if (--biteIn <= 0) {
                graze(mob, target);
                target = null;
            }
            return;
        }
        if (inReach(mob, target)) {
            mob.getNavigation().stop();
            biteIn = startGrazing(mob);
        } else if (ticks % 20 == 0 || mob.getNavigation().isDone()) {
            moveToTarget();
        }
    }

    /** Whether {@code mob} is near enough the patch at {@code pos} to reach it. */
    public static boolean inReach(PathfinderMob mob, BlockPos pos) {
        double reach = mob.getBbWidth() / 2.0 + REACH;
        double dx = mob.getX() - (pos.getX() + 0.5);
        double dz = mob.getZ() - (pos.getZ() + 0.5);
        return dx * dx + dz * dz <= reach * reach && Math.abs(mob.getY() - pos.getY()) < 1.5;
    }

    /** Upends (or dabbles) over the patch, and returns how many ticks until the bite. */
    private static int startGrazing(PathfinderMob mob) {
        if (mob instanceof SwanEntity swan) {
            swan.upend();
            return SwanEntity.UPEND_TICKS / 2;
        }
        if (mob instanceof DuckEntity duck) {
            duck.peck();
        }
        return DuckEntity.PECK_TICKS / 2;
    }

    /** {@code mob} eats the patch of Pond Algae at {@code pos}: gone from the water, and a snack for it. Returns whether it ate. */
    public static boolean graze(PathfinderMob mob, BlockPos pos) {
        Level level = mob.level();
        if (!(level instanceof ServerLevel server) || !PondAlgae.isAlgae(level, pos)) {
            return false;
        }
        server.destroyBlock(pos, false, mob);
        if (mob instanceof Animal animal) {
            AnimalCare.eat(animal, AnimalCare.GRAZE * 2);
        }
        return true;
    }

    @Override
    public void stop() {
        if (biteIn >= 0 || target == null) {
            nextGraze = mob.level().getGameTime() + waitTime.getAsInt();
        }
        target = null;
        biteIn = -1;
        mob.getNavigation().stop();
    }
}
