package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.beekeeping.BeeSmoke;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The bees of a hive a Bee Smoker has puffed at are sedated, as over a campfire, even as the hive is broken: they come out calm
 * rather than going for whoever broke it (see {@link BeeSmoke}).
 */
@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveSedationMixin {
    @Inject(method = "isSedated", at = @At("HEAD"), cancellable = true)
    private void reikosfarming$smoked(CallbackInfoReturnable<Boolean> cir) {
        if (BeeSmoke.isSmoked((BeehiveBlockEntity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
