package io.github.reiko45.reikosfarming.savanna;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** It goes down to the water, and lies there with only its eyes showing: a crocodile, or a gharial. */
public final class LieInWaterGoal extends Goal {
    private final SafariAnimal animal;
    private final BooleanSupplier busy;
    @Nullable
    private BlockPos water;
    private int nextLook;
    private int ticks;
    private int stay;

    /** It doesn't while it's {@code busy} with something better. */
    public LieInWaterGoal(SafariAnimal animal, BooleanSupplier busy) {
        this.animal = animal;
        this.busy = busy;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private boolean isFree() {
        return !busy.getAsBoolean() && !animal.isFleeing() && animal.getTarget() == null && !animal.isPassenger();
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !isFree()) {
            return false;
        }
        water = WateringHoles.waterToLieIn(animal);
        nextLook = reducedTickDelay(water == null ? 300 : 20);
        return water != null;
    }

    @Override
    public boolean canContinueToUse() {
        return water != null && isFree() && ticks < stay && WateringHoles.isOpenWater(animal.level(), water);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        stay = 600 + animal.getRandom().nextInt(900);
        if (water != null) {
            animal.getNavigation().moveTo(animal.getNavigation().createPath(water, 0), 0.9);
            if (animal.wateringHole() == null) {
                animal.setWateringHole(water);
            }
        }
    }

    @Override
    public void tick() {
        ticks++;
        if (water == null) {
            return;
        }
        Vec3 at = Vec3.atBottomCenterOf(water);
        double dx = at.x - animal.getX();
        double dz = at.z - animal.getZ();
        if (dx * dx + dz * dz < 0.7) {
            animal.getNavigation().stop();
        } else if (animal.getNavigation().isDone()) {
            animal.closeIn(at);
        }
    }

    @Override
    public void stop() {
        water = null;
        animal.getNavigation().stop();
    }
}
