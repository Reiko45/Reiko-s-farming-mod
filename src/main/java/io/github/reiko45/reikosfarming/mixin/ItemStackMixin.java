package io.github.reiko45.reikosfarming.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.reiko45.reikosfarming.denim.WorkClothes;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Work clothes are easy on farm tools: worn by someone in Jeans and a Work Jacket, a hoe, sickle, scythe or pair of shears takes
 * less wear (see {@link WorkClothes#wear}). Every way an item is worn down goes through this method.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int reikosfarming$spareFarmTools(int amount, @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true) @Nullable LivingEntity user) {
        return WorkClothes.wear((ItemStack) (Object) this, amount, user, level.getRandom());
    }
}
