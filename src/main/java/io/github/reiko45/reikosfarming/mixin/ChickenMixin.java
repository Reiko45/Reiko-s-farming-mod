package io.github.reiko45.reikosfarming.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A hen lays as many eggs as animal care says (none when she's sick, two when she's happy), and near a Nesting Box she
 * lays them in it instead of dropping them on the ground. Each egg goes in the Farm Ledger of the farmer nearby.
 */
@Mixin(Chicken.class)
public abstract class ChickenMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/Chicken;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity reikosfarming$layInNest(Chicken hen, ItemLike egg, Operation<ItemEntity> original) {
        int eggs = AnimalCare.eggsToLay(hen);
        ItemEntity dropped = null;
        for (int i = 0; i < eggs; i++) {
            FarmLedger.recordGoods(hen, null, new ItemStack(egg));
            if (!ChickenCoop.layInNest(hen, new ItemStack(egg))) {
                dropped = original.call(hen, egg);
            }
        }
        return dropped;
    }
}
