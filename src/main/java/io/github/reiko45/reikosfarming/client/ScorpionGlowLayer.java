package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crawly.ScorpionEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;

/** In the moonlight, or under a Grow Light, a scorpion shines blue-green all over. */
public class ScorpionGlowLayer extends RenderLayer<ScorpionEntity, ScorpionModel> {
    public ScorpionGlowLayer(RenderLayerParent<ScorpionEntity, ScorpionModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, ScorpionEntity scorpion, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
            float netHeadYaw, float headPitch) {
        float glow = scorpion.getGlow(partialTick);
        if (scorpion.isInvisible() || glow <= 0.0F) {
            return;
        }
        RenderType shine = RenderType.entityTranslucentEmissive(ReikosFarming.id("textures/entity/scorpion/" + scorpion.kindName() + "_glow.png"));
        getParentModel().renderToBuffer(pose, buffers.getBuffer(shine), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.colorFromFloat(glow, 1.0F, 1.0F, 1.0F));
    }
}
