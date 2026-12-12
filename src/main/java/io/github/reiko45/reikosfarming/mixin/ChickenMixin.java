package io.github.reiko45.reikosfarming.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A hen near a Nesting Box lays her egg in it, instead of dropping it on the ground. */
@Mixin(Chicken.class)
public abstract class ChickenMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/Chicken;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity reikosfarming$layInNest(Chicken hen, ItemLike egg, Operation<ItemEntity> original) {
        if (ChickenCoop.layInNest(hen, new ItemStack(egg))) {
            return null;
        }
        return original.call(hen, egg);
    }
}
