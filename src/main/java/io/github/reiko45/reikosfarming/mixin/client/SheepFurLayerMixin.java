package io.github.reiko45.reikosfarming.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.reiko45.reikosfarming.client.BreedTextures;
import net.minecraft.client.renderer.entity.layers.SheepFurLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Sheep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A sheep of a breed grows its breed's fleece: a Merino's thick, crimped wool, a Jacob's brown spots. Dye still tints it. */
@Mixin(SheepFurLayer.class)
public abstract class SheepFurLayerMixin {
    @ModifyExpressionValue(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Sheep;FFFFFF)V",
            at = @At(value = "FIELD",
                    target = "Lnet/minecraft/client/renderer/entity/layers/SheepFurLayer;SHEEP_FUR_LOCATION:Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation reikosfarming$breedFleece(ResourceLocation original, @Local(argsOnly = true) Sheep sheep) {
        ResourceLocation fleece = BreedTextures.fleece(sheep);
        return fleece == null ? original : fleece;
    }
}
