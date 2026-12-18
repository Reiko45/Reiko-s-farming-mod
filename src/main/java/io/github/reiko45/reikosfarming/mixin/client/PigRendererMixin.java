package io.github.reiko45.reikosfarming.mixin.client;

import io.github.reiko45.reikosfarming.client.BreedTextures;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A pig of a breed wears its breed's skin. */
@Mixin(PigRenderer.class)
public abstract class PigRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Pig;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void reikosfarming$breedSkin(Pig pig, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation skin = BreedTextures.skin(pig);
        if (skin != null) {
            cir.setReturnValue(skin);
        }
    }
}
