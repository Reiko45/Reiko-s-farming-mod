package io.github.reiko45.reikosfarming.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a fish that's only being drawn, on a Trophy Mount, look as if it were in the water: any other lies on its side. */
@Mixin(Entity.class)
public interface EntityWaterAccessor {
    @Accessor("wasTouchingWater")
    void reikosfarming$setInWater(boolean inWater);
}
