package io.github.reiko45.reikosfarming.mixin;

import net.minecraft.world.entity.animal.frog.Tadpole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets a Pond Lamp feed tadpoles the way a slime ball does: they grow by a part of the time they have left. */
@Mixin(Tadpole.class)
public interface TadpoleAccessor {
    /** Ages the tadpole by {@code seconds}, turning it into a frog when it's grown. */
    @Invoker("ageUp")
    void reikosfarming$ageUp(int seconds);

    /** How many ticks it has left until it's a frog. */
    @Invoker("getTicksLeftUntilAdult")
    int reikosfarming$ticksLeftUntilAdult();
}
