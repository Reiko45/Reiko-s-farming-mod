package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.beekeeping.BeeSmoke;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A hive (or bee nest) a Bee Smoker has puffed at counts as smoky, as though there were a lit campfire under it: its honey and comb
 * come out without angering the bees (see {@link BeeSmoke}).
 */
@Mixin(CampfireBlock.class)
public abstract class CampfireBlockMixin {
    @Inject(method = "isSmokeyPos", at = @At("HEAD"), cancellable = true)
    private static void reikosfarming$smokedHive(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (BeeSmoke.isSmoked(level, pos)) {
            cir.setReturnValue(true);
        }
    }
}
