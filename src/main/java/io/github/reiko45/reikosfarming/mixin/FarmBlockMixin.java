package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.clippings.Mulch;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mulched farmland keeps its damp: when farmland looks for water nearby (on each random tick, to wet itself or dry out), a mulched
 * block counts as being by water (see {@link Mulch#keepsMoist}).
 */
@Mixin(FarmBlock.class)
public abstract class FarmBlockMixin {
    @Inject(method = "isNearWater", at = @At("HEAD"), cancellable = true)
    private static void reikosfarming$mulchKeepsMoist(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (Mulch.keepsMoist(level, pos)) {
            cir.setReturnValue(true);
        }
    }
}
