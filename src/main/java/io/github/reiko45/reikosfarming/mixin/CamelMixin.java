package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.camel.Camels;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Camels grow soft hair that shears off into Camel Hair (see {@link Camels}): they take shears through NeoForge's
 * {@link IShearable}, so shears, the Shearing Station and other mods' shearing machines all work on them. Feeding one cactus
 * by hand fills it up for animal care (a camel eats its own way, so {@code AbstractHorseMixin} never sees it).
 */
@Mixin(Camel.class)
public abstract class CamelMixin implements IShearable {
    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return Camels.canShear((Camel) (Object) this);
    }

    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return Camels.shear((Camel) (Object) this, player);
    }

    @Inject(method = "handleEating", at = @At("RETURN"), cancellable = true)
    private void reikosfarming$fedByHand(Player player, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (Camels.onHandFed((Camel) (Object) this, stack, cir.getReturnValueZ())) {
            cir.setReturnValue(true);
        }
    }
}
