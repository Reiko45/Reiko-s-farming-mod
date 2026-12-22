package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.reef.JellyfishEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** At night and down in the dark a jellyfish is lit up from inside, brightening each time it squeezes its bell. */
public class JellyfishGlowLayer extends RenderLayer<JellyfishEntity, JellyfishModel> {
    public JellyfishGlowLayer(RenderLayerParent<JellyfishEntity, JellyfishModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, JellyfishEntity jellyfish, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (jellyfish.isInvisible() || !jellyfish.isInWater() || !jellyfish.isGlowing()) {
            return;
        }
        float beat = 1.0F - jellyfish.getPulse(partialTick);
        float glow = 0.5F + 0.12F * Mth.sin(ageInTicks * 0.05F) + 0.3F * beat;
        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(jellyfish))), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.colorFromFloat(Math.min(1.0F, glow), 1.0F, 1.0F, 1.0F));
    }
}
