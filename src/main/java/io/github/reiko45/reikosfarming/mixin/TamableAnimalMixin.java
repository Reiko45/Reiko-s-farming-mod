package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.mice.BarnCats;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A barn cat that lives in a Cat Basket stays at its post: it neither follows its owner about nor teleports to them, as if
 * it had been told to sit, though it still roams round its basket.
 */
@Mixin(TamableAnimal.class)
public abstract class TamableAnimalMixin {
    @Inject(method = "unableToMoveToOwner", at = @At("HEAD"), cancellable = true)
    private void reikosfarming$stayAtBasket(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Cat cat && BarnCats.isHoused(cat)) {
            cir.setReturnValue(true);
        }
    }
}
