package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kelpcoast.CuttlefishEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** A cuttlefish's eyes: gold with a black W, whatever colour the rest of it has turned. */
public class CuttlefishEyesLayer extends RenderLayer<CuttlefishEntity, CuttlefishModel> {
    private static final RenderType EYES = RenderType.entityCutoutNoCull(ReikosFarming.id("textures/entity/cuttlefish/eyes.png"));

    public CuttlefishEyesLayer(RenderLayerParent<CuttlefishEntity, CuttlefishModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, CuttlefishEntity cuttlefish, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!cuttlefish.isInvisible()) {
            getParentModel().renderPlain(pose, buffers.getBuffer(EYES), light, LivingEntityRenderer.getOverlayCoords(cuttlefish, 0.0F));
        }
    }
}
