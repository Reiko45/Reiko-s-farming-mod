package io.github.reiko45.reikosfarming.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A hen lays as many eggs as animal care says (none when she's sick, two when she's happy), of her breed's colour (blue for
 * an Araucana, brown for a Marans), and near a Nesting Box she lays them in it instead of dropping them on the ground. Each
 * egg goes in the Farm Ledger of the farmer nearby. A Leghorn lays again sooner.
 */
@Mixin(Chicken.class)
public abstract class ChickenMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/Chicken;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity reikosfarming$layInNest(Chicken hen, ItemLike usual, Operation<ItemEntity> original) {
        ItemLike egg = Breeds.eggOf(hen, usual);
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

    /** Right after she's laid and the time until her next egg is set: a Leghorn's is shorter. */
    @Inject(method = "aiStep", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/animal/Chicken;eggTime:I",
            opcode = org.objectweb.asm.Opcodes.PUTFIELD, ordinal = 1, shift = At.Shift.AFTER))
    private void reikosfarming$layAgainSooner(CallbackInfo ci) {
        Chicken hen = (Chicken) (Object) this;
        hen.eggTime = Breeds.layingTime(hen, hen.eggTime);
    }
}
