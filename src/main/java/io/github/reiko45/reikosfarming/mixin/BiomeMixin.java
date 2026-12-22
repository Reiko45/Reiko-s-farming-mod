package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.hotspring.HotSprings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Water round a Hot Spring Vent doesn't freeze over, and no snow settles beside it ({@link HotSprings#isByVent}). */
@Mixin(Biome.class)
public abstract class BiomeMixin {
    @Inject(method = "shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z", at = @At("RETURN"), cancellable = true)
    private void reikosfarming$hotWaterStaysOpen(LevelReader level, BlockPos water, boolean mustBeAtEdge, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && HotSprings.isByVent(level, water)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "shouldSnow", at = @At("RETURN"), cancellable = true)
    private void reikosfarming$noSnowByHotWater(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && HotSprings.isByVent(level, pos)) {
            cir.setReturnValue(false);
        }
    }
}
