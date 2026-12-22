package io.github.reiko45.reikosfarming.mixin;

import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.item.DyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets a kitten of a pet breed be given its collar's colour, which a cat keeps to itself. */
@Mixin(Cat.class)
public interface CatAccessor {
    @Invoker("setCollarColor")
    void reikosfarming$setCollarColor(DyeColor color);
}
