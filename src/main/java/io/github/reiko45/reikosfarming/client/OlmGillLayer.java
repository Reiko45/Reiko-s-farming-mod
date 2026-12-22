package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cave.OlmEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** An olm's gills light up as they flare: brighter the farther they're spread, and pulsing. */
public class OlmGillLayer extends RenderLayer<OlmEntity, OlmModel> {
    private static final RenderType GLOW = RenderType.eyes(ReikosFarming.id("textures/entity/olm/gills_glow.png"));

    public OlmGillLayer(RenderLayerParent<OlmEntity, OlmModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, OlmEntity olm, float limbSwing, float limbSwingAmount, float partialTick,
            float ageInTicks, float netHeadYaw, float headPitch) {
        float flare = olm.flare(partialTick);
        if (flare <= 0.02F || olm.isInvisible()) {
            return;
        }
        int bright = Mth.clamp((int) (255.0F * flare * (0.8F + 0.2F * Mth.sin(ageInTicks * 0.35F))), 0, 255);
        getParentModel().renderToBuffer(pose, buffers.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, bright, bright, bright));
    }
}
