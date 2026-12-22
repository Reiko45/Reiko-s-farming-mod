package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.kingfisher.Kingfishers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fish come to a bobber faster near a Kingfisher Perch with a kingfisher at it, much as they do in the rain. */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
    @Shadow
    private int nibble;
    @Shadow
    private int timeUntilLured;
    @Shadow
    private int timeUntilHooked;

    @Inject(method = "catchingFish(Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"))
    private void reikosfarming$kingfisherShowsTheFish(BlockPos pos, CallbackInfo ci) {
        if (nibble <= 0 && timeUntilHooked <= 0 && timeUntilLured > 1 && Kingfishers.hurriesBite((FishingHook) (Object) this)) {
            timeUntilLured--;
        }
    }
}
