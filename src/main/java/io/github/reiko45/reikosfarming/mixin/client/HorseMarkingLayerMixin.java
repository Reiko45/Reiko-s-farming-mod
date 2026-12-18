package io.github.reiko45.reikosfarming.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.client.BreedTextures;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HorseMarkingLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.horse.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A horse of a breed has its breed's coat drawn over its vanilla skin where vanilla draws its random white markings. The
 * coat leaves the saddle and bridle's corners of the texture clear, so tack still looks like vanilla's.
 */
@Mixin(HorseMarkingLayer.class)
public abstract class HorseMarkingLayerMixin extends RenderLayer<Horse, HorseModel<Horse>> {
    private HorseMarkingLayerMixin(RenderLayerParent<Horse, HorseModel<Horse>> parent) {
        super(parent);
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/horse/Horse;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void reikosfarming$breedCoat(PoseStack pose, MultiBufferSource buffers, int light, Horse horse, float limbSwing,
            float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        ResourceLocation coat = BreedTextures.coat(horse);
        if (coat == null) {
            return;
        }
        if (!horse.isInvisible()) {
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(coat)), light,
                    LivingEntityRenderer.getOverlayCoords(horse, 0.0F));
        }
        ci.cancel();
    }
}
