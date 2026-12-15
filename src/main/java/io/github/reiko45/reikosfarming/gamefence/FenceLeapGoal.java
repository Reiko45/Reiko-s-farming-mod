package io.github.reiko45.reikosfarming.gamefence;

import java.util.EnumSet;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/**
 * An animal that wants out (see {@link GameFences#wantsOut}) looks for a fence it can clear and leaps it: at once and at a run
 * when it's spooked or scared, away from whatever scared it, and now and then, at a walk, when it's only unhappy.
 */
public class FenceLeapGoal extends Goal {
    /** One look for a way out in this many, for an animal that's only unhappy. */
    public static final int RESTLESS_CHANCE = 1000;
    /** How long it settles on the far side of a fence it has leapt before it leaps another, in ticks. */
    public static final int SETTLE_TIME = 200;

    private final Animal animal;
    /** The animal's leaper (got when needed: goals are made in the mob's constructor, before its fields are set). */
    private final Supplier<FenceLeaper> leaper;
    /** What has it scared, and where it is, if anything: someone a wild deer doesn't trust coming near. */
    private final Supplier<Vec3> scare;
    private long nextLook;
    private FenceLeaper.Leap leap;
    private boolean running;

    /** {@code scare} gives where whatever scares the animal is, or null when nothing does. */
    public FenceLeapGoal(Animal animal, Supplier<FenceLeaper> leaper, Supplier<Vec3> scare) {
        this.animal = animal;
        this.leaper = leaper;
        this.scare = scare;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (leaper.get().isBusy() || leaper.get().leaptWithin(SETTLE_TIME) || !(animal.level() instanceof ServerLevel level)
                || !animal.onGround()) {
            return false;
        }
        long now = level.getGameTime();
        if (now < nextLook) {
            return false;
        }
        Vec3 scaredOf = scare.get();
        boolean spooked = scaredOf != null || GameFences.isSpooked(animal);
        if (!GameFences.wantsOut(animal, scaredOf != null)) {
            return false;
        }
        if (!spooked && animal.getRandom().nextInt(RESTLESS_CHANCE) != 0) {
            return false;
        }
        nextLook = now + (spooked ? 20 : 200);
        leap = GameFences.findLeap(level, animal, scaredOf != null ? scaredOf : threat());
        if (leap == null) {
            return false;
        }
        running = spooked;
        return true;
    }

    /** Where whatever last hurt it is, to leap away from. */
    @Nullable
    private Vec3 threat() {
        LivingEntity attacker = animal.getLastHurtByMob();
        return attacker != null ? attacker.position() : null;
    }

    @Override
    public void start() {
        leaper.get().begin(leap, running ? 1.5 : 1.0);
    }

    @Override
    public boolean canContinueToUse() {
        return leaper.get().isBusy();
    }

    @Override
    public void stop() {
        if (!leaper.get().isLeaping()) {
            leaper.get().cancel();
        }
        leap = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
