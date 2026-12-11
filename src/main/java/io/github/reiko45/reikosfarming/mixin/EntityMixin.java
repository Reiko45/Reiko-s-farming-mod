package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.tractor.CabEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Whoever sits in a tractor cab is out of the rain: rain doesn't count as falling on them. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isInRain", at = @At("HEAD"), cancellable = true)
    private void reikosfarming$dryInCab(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (self.getVehicle() != null && CabEntity.shelters(self)) {
            cir.setReturnValue(false);
        }
    }
}
