package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.OctopusEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** An octopus's eyes: gold, whatever colour the rest of it has turned. */
public class OctopusEyesLayer extends RenderLayer<OctopusEntity, OctopusModel> {
    private static final RenderType EYES = RenderType.entityCutoutNoCull(ReikosFarming.id("textures/entity/octopus/eyes.png"));

    public OctopusEyesLayer(RenderLayerParent<OctopusEntity, OctopusModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, OctopusEntity octopus, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!octopus.isInvisible()) {
            getParentModel().renderPlain(pose, buffers.getBuffer(EYES), light, LivingEntityRenderer.getOverlayCoords(octopus, 0.0F));
        }
    }
}
