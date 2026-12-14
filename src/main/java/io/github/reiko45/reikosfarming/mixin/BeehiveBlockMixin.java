package io.github.reiko45.reikosfarming.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Honey bottled by hand from a beehive or bee nest tastes of the flowers round it, as an Apiary's does: the plain Honey Bottle
 * vanilla hands over becomes a flavoured one when the hive stands in a meadow (see {@link Meadows#honeyFrom}).
 */
@Mixin(BeehiveBlock.class)
public abstract class BeehiveBlockMixin {
    @ModifyExpressionValue(method = "useItemOn", at = @At(value = "NEW", target = "net/minecraft/world/item/ItemStack"))
    private ItemStack reikosfarming$flavourHoney(ItemStack original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        if (level.isClientSide() || !original.is(Items.HONEY_BOTTLE)) {
            return original;
        }
        return Meadows.honeyFrom(level, pos);
    }
}
