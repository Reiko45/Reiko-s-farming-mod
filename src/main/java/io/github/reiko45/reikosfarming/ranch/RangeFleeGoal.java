package io.github.reiko45.reikosfarming.ranch;

import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * A mule deer's or pronghorn's flight: it panics when it's hurt, as any animal does, and also while its herd is bolting
 * ({@link RangeGameEntity#isBolting()}), running away from where the trouble was rather than just anywhere.
 */
public class RangeFleeGoal extends PanicGoal {
    /** How far it runs at a go, and how far up or down. */
    private static final int RUN = 20;
    private static final int RUN_UP = 7;

    private final RangeGameEntity animal;

    public RangeFleeGoal(RangeGameEntity animal, double speedModifier) {
        super(animal, speedModifier);
        this.animal = animal;
    }

    @Override
    protected boolean shouldPanic() {
        return super.shouldPanic() || animal.isBolting();
    }

    @Override
    protected boolean findRandomPosition() {
        Vec3 from = animal.boltingFrom();
        if (from != null) {
            Vec3 away = DefaultRandomPos.getPosAway(animal, RUN, RUN_UP, from);
            if (away != null) {
                posX = away.x;
                posY = away.y;
                posZ = away.z;
                return true;
            }
        }
        return super.findRandomPosition();
    }
}
