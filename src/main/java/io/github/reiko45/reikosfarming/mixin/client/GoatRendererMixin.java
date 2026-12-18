package io.github.reiko45.reikosfarming.mixin.client;

import io.github.reiko45.reikosfarming.client.BreedTextures;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A goat of a breed wears its breed's skin (a shorn Angora its trim coat). */
@Mixin(GoatRenderer.class)
public abstract class GoatRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/goat/Goat;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void reikosfarming$breedSkin(Goat goat, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation skin = BreedTextures.skin(goat);
        if (skin != null) {
            cir.setReturnValue(skin);
        }
    }
}
