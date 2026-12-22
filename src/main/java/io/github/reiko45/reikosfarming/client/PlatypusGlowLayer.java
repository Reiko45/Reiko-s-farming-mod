package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.platypus.PlatypusEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** The blue-green a platypus's fur glows in the dark under a light that brings it out: see {@link PlatypusEntity#isUnderGlowLight}. */
public class PlatypusGlowLayer extends RenderLayer<PlatypusEntity, PlatypusModel> {
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(ReikosFarming.id("textures/entity/platypus/glow.png"));

    public PlatypusGlowLayer(RenderLayerParent<PlatypusEntity, PlatypusModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, PlatypusEntity platypus, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        float glow = platypus.getGlow(partialTick);
        if (glow <= 0.0F || platypus.isInvisible()) {
            return;
        }
        float shimmer = 0.88F + Mth.sin(ageInTicks * 0.08F) * 0.12F;
        getParentModel().renderToBuffer(pose, buffers.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.colorFromFloat(glow * shimmer, 1.0F, 1.0F, 1.0F));
    }
}
