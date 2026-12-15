package io.github.reiko45.reikosfarming.mixin.client;

import io.github.reiko45.reikosfarming.client.BreedTextures;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Chicken;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A chicken of a breed wears its breed's skin. */
@Mixin(ChickenRenderer.class)
public abstract class ChickenRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Chicken;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void reikosfarming$breedSkin(Chicken chicken, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation skin = BreedTextures.skin(chicken);
        if (skin != null) {
            cir.setReturnValue(skin);
        }
    }
}
