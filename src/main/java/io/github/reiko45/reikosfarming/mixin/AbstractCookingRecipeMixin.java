package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.beef.BeefGrades;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Graded beef keeps its grade when it's cooked: in a furnace, a smoker, over a campfire, or in any of the mod's own stoves (the
 * Smokehouse, the Fryer, the Griddle), which all cook by cooking recipes.
 */
@Mixin(AbstractCookingRecipe.class)
public abstract class AbstractCookingRecipeMixin {
    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/SingleRecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"), cancellable = true)
    private void reikosfarming$keepBeefGrade(SingleRecipeInput input, HolderLookup.Provider registries, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack cooked = BeefGrades.carryGrade(input.item(), cir.getReturnValue());
        if (cooked != cir.getReturnValue()) {
            cir.setReturnValue(cooked);
        }
    }
}
