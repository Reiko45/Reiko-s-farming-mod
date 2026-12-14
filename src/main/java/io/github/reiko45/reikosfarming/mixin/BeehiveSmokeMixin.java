package io.github.reiko45.reikosfarming.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.reiko45.reikosfarming.beekeeping.BeeSmoke;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Breaking a hive (or bee nest) a Bee Smoker has puffed at doesn't set the bees round it on whoever broke it, as breaking a
 * hive over a campfire wouldn't if vanilla checked (see {@link BeeSmoke}).
 */
@Mixin(BeehiveBlock.class)
public abstract class BeehiveSmokeMixin {
    @WrapOperation(method = "playerDestroy", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BeehiveBlock;angerNearbyBees(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void reikosfarming$calmIfSmoked(BeehiveBlock block, Level level, BlockPos pos, Operation<Void> original,
            @Local(argsOnly = true) BlockEntity blockEntity) {
        if (!BeeSmoke.isSmoked(blockEntity)) {
            original.call(block, level, pos);
        }
    }
}
