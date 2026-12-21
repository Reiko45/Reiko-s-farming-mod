package io.github.reiko45.reikosfarming.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Animal care for sheep: a happy sheep gives one more wool when it's sheared (two when very happy), by hand or by a
 * Shearing Station, and a sick sheep's wool doesn't grow back when it grazes until it's better. The wool it gives goes in
 * the Farm Ledger of the nearest farmer (by hand, that's whoever sheared it). Breeds: a Merino gives one more wool, and a
 * Jacob's spotted fleece comes off brown as well as white. A dairy sheep that grazes has her milk back.
 */
@Mixin(Sheep.class)
public abstract class SheepMixin {
    /** Which piece of wool this shearing is at, for a Jacob's brown pieces. */
    @Unique
    private int reikosfarming$woolPiece;

    @Inject(method = "shear", at = @At("HEAD"))
    private void reikosfarming$startShearing(CallbackInfo ci) {
        reikosfarming$woolPiece = 0;
    }

    @ModifyExpressionValue(method = "shear", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int reikosfarming$moreWool(int original) {
        Sheep sheep = (Sheep) (Object) this;
        return original + AnimalCare.extraWool(sheep) + Breeds.extraWool(sheep);
    }

    @WrapOperation(method = "shear", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/Sheep;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;I)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity reikosfarming$writeDownWool(Sheep sheep, ItemLike usual, int offset, Operation<ItemEntity> original) {
        ItemLike wool = Breeds.woolPiece(sheep, usual, reikosfarming$woolPiece++);
        FarmLedger.recordGoods(sheep, null, new ItemStack(wool));
        return original.call(sheep, wool, offset);
    }

    @Inject(method = "ate", at = @At("HEAD"), cancellable = true)
    private void reikosfarming$noWoolWhenSick(CallbackInfo ci) {
        Sheep sheep = (Sheep) (Object) this;
        if (!sheep.isBaby() && AnimalCare.isSick(sheep)) {
            ci.cancel();
        }
    }

    /** A dairy sheep that grazes has her milk back. */
    @Inject(method = "ate", at = @At("TAIL"))
    private void reikosfarming$milkBack(CallbackInfo ci) {
        io.github.reiko45.reikosfarming.dairysheep.SheepMilking.refill((Sheep) (Object) this);
    }
}
