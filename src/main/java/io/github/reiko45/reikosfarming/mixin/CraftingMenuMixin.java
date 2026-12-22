package io.github.reiko45.reikosfarming.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.reiko45.reikosfarming.grain.GrainQuality;
import io.github.reiko45.reikosfarming.potato.PotatoDishes;
import io.github.reiko45.reikosfarming.river.Caviar;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Grain quality carries through the crafting grid (the crafting table's and the inventory's): flour crafted into dough, or wheat
 * into bread, comes out with the average quality of the grain, flour and dough that went in (see {@link GrainQuality#crafted}).
 * The result slot shows it before it's taken, and shift-clicking makes each one the same way. A potato dish made with only the
 * potato best for it comes out silver the same way (see {@link PotatoDishes#crafted}), and caviar is as good as the roe it's made from
 * (see {@link Caviar#crafted}).
 */
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {
    @ModifyExpressionValue(method = "slotChangedCraftingGrid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/CraftingRecipe;assemble(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack reikosfarming$keepGrainQuality(ItemStack result, @Local CraftingInput input) {
        return Caviar.crafted(PotatoDishes.crafted(GrainQuality.crafted(result, input), input), input);
    }
}
