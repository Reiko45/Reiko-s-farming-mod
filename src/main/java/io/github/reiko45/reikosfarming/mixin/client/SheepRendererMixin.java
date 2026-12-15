package io.github.reiko45.reikosfarming.mixin.client;

import io.github.reiko45.reikosfarming.client.BreedTextures;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Sheep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A sheep of a breed wears its breed's skin. */
@Mixin(SheepRenderer.class)
public abstract class SheepRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Sheep;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void reikosfarming$breedSkin(Sheep sheep, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation skin = BreedTextures.skin(sheep);
        if (skin != null) {
            cir.setReturnValue(skin);
        }
    }
}
