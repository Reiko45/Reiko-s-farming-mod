package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Llamas grow a fleece that shears off into Llama Fiber (see {@link LlamaFleece}): they take shears through NeoForge's
 * {@link IShearable}, so shears, the Shearing Station and other mods' shearing machines all work on them. Feeding one its
 * own food by hand fills it up for animal care, and a hay bale grows a shorn llama's fleece back.
 */
@Mixin(Llama.class)
public abstract class LlamaMixin implements IShearable {
    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return LlamaFleece.canShear((Llama) (Object) this);
    }

    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return LlamaFleece.shear((Llama) (Object) this, player);
    }

    @Inject(method = "handleEating", at = @At("RETURN"), cancellable = true)
    private void reikosfarming$fedByHand(Player player, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (LlamaFleece.onHandFed((Llama) (Object) this, stack, cir.getReturnValueZ())) {
            cir.setReturnValue(true);
        }
    }
}
