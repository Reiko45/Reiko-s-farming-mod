package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.bamboo.BambooGroves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A bamboo grove sends up shoots round itself: each random tick of a bamboo cane block gives {@link BambooGroves#onStalkTick}
 * its chance, before vanilla grows the cane's top.
 */
@Mixin(BambooStalkBlock.class)
public abstract class BambooStalkBlockMixin {
    @Inject(method = "randomTick", at = @At("HEAD"))
    private void reikosfarming$sproutShoots(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        BambooGroves.onStalkTick(state, level, pos, random);
    }
}
