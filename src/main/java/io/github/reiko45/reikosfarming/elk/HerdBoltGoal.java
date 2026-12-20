package io.github.reiko45.reikosfarming.elk;

import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * An elk's flight: it panics when it's hurt, as any animal does, and also while the herd round it is bolting
 * ({@link ElkEntity#isBolting()}), running away from where the trouble was rather than just anywhere.
 */
public class HerdBoltGoal extends PanicGoal {
    private final ElkEntity elk;

    public HerdBoltGoal(ElkEntity elk, double speedModifier) {
        super(elk, speedModifier);
        this.elk = elk;
    }

    @Override
    protected boolean shouldPanic() {
        return super.shouldPanic() || elk.isBolting();
    }

    @Override
    protected boolean findRandomPosition() {
        Vec3 from = elk.boltingFrom();
        if (from != null) {
            Vec3 away = DefaultRandomPos.getPosAway(elk, 16, 7, from);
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
