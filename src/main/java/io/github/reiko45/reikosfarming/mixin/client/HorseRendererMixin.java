package io.github.reiko45.reikosfarming.mixin.client;

import io.github.reiko45.reikosfarming.client.BreedTextures;
import net.minecraft.client.renderer.entity.HorseRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.horse.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A horse of a breed wears its breed's coat, whatever colour vanilla gave it. */
@Mixin(HorseRenderer.class)
public abstract class HorseRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/horse/Horse;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void reikosfarming$breedSkin(Horse horse, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation skin = BreedTextures.skin(horse);
        if (skin != null) {
            cir.setReturnValue(skin);
        }
    }
}
