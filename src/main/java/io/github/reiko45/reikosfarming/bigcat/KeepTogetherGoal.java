package io.github.reiko45.reikosfarming.bigcat;

import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.entity.ai.goal.Goal;

/** Those that live in a family keep together: one that has strayed goes back to the eldest. */
public class KeepTogetherGoal extends Goal {
    /** How close to the other it comes, in blocks. */
    private static final double CLOSE = 5.0;

    private final BigCatEntity animal;
    private final double spread;
    @Nullable
    private BigCatEntity friend;
    private int nextLook;
    private int repath;

    /** @param spread how far from the others it strays, in blocks */
    public KeepTogetherGoal(BigCatEntity animal, double spread) {
        this.animal = animal;
        this.spread = spread;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0) {
            return false;
        }
        nextLook = reducedTickDelay(80 + animal.getRandom().nextInt(40));
        friend = animal.family().stream().filter(other -> !other.isBaby() && other.getId() < animal.getId())
                .min(Comparator.comparingInt(BigCatEntity::getId)).orElse(null);
        return friend != null && animal.distanceToSqr(friend) > spread * spread;
    }

    @Override
    public boolean canContinueToUse() {
        return friend != null && friend.isAlive() && animal.distanceToSqr(friend) > CLOSE * CLOSE && !animal.getNavigation().isStuck();
    }

    @Override
    public void start() {
        repath = 0;
    }

    @Override
    public void tick() {
        if (friend != null && --repath <= 0) {
            repath = adjustedTickDelay(20);
            animal.getNavigation().moveTo(friend, 1.0);
        }
    }

    @Override
    public void stop() {
        friend = null;
        animal.getNavigation().stop();
    }
}
