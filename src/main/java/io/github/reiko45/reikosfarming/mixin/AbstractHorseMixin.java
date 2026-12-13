package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.stable.Stables;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Feeding a horse, donkey or mule its own food by hand fills it up for animal care: a hay bale is a meal, the rest a
 * snack. A hungry tame horse eats it even when it's at full health and vanilla would leave it (see
 * {@link Stables#onHandFed}).
 */
@Mixin(AbstractHorse.class)
public abstract class AbstractHorseMixin {
    @Inject(method = "handleEating", at = @At("RETURN"), cancellable = true)
    private void reikosfarming$fillUp(Player player, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (Stables.onHandFed((AbstractHorse) (Object) this, stack, cir.getReturnValueZ())) {
            cir.setReturnValue(true);
        }
    }
}
