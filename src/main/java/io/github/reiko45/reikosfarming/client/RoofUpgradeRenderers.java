package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.reiko.cars.client.CarGlass;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.CabEntity;
import io.github.reiko45.reikosfarming.tractor.WorkLightsEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Draws the upgrades that go on the Farm Tractor's roof: the Tractor Cab and the Work Lights. */
public final class RoofUpgradeRenderers {
    public static final ResourceLocation CAB_TEXTURE = ReikosFarming.id("textures/entity/tractor_cab.png");
    public static final ResourceLocation WORK_LIGHTS_TEXTURE = ReikosFarming.id("textures/entity/work_lights.png");
    /** Lit lenses: a warm white, at full brightness. Unlit ones: a dull grey. */
    private static final int LIT = 0xFFFFF4C8;
    private static final int UNLIT = 0xFF8C8C8C;

    private RoofUpgradeRenderers() {
    }

    /**
     * The cab. Its glass is drawn with the car mod's {@link CarGlass}, which holds see-through faces back until the
     * weather's drawn, as with a car's windows: so the rain outside shows through them.
     */
    public static class Cab extends EntityRenderer<CabEntity> {
        private final CabModel model;
        private final CarGlass glass = new CarGlass(CAB_TEXTURE);

        public Cab(EntityRendererProvider.Context context) {
            super(context);
            this.model = new CabModel(context.bakeLayer(CabModel.LAYER));
            this.shadowRadius = 0.0F;
        }

        @Override
        public void render(CabEntity cab, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
            poseStack.pushPose();
            AttachmentRenderer.turnToModel(cab, entityYaw, partialTick, poseStack);
            glass.draw(buffers, RenderType.entityCutoutNoCull(CAB_TEXTURE),
                    consumer -> model.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY));
            poseStack.popPose();
            super.render(cab, entityYaw, partialTick, poseStack, buffers, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(CabEntity cab) {
            return CAB_TEXTURE;
        }
    }

    /** The work lights: their lenses glow while the lamps are lit. */
    public static class WorkLights extends EntityRenderer<WorkLightsEntity> {
        private final WorkLightsModel model;

        public WorkLights(EntityRendererProvider.Context context) {
            super(context);
            this.model = new WorkLightsModel(context.bakeLayer(WorkLightsModel.LAYER));
            this.shadowRadius = 0.0F;
        }

        @Override
        public void render(WorkLightsEntity lights, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                int packedLight) {
            poseStack.pushPose();
            AttachmentRenderer.turnToModel(lights, entityYaw, partialTick, poseStack);
            model.renderBody(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(WORK_LIGHTS_TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
            if (lights.lampsLit()) {
                model.renderLenses(poseStack, buffers.getBuffer(RenderType.entityTranslucentEmissive(WORK_LIGHTS_TEXTURE)),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, LIT);
            } else {
                model.renderLenses(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(WORK_LIGHTS_TEXTURE)), packedLight,
                        OverlayTexture.NO_OVERLAY, UNLIT);
            }
            poseStack.popPose();
            super.render(lights, entityYaw, partialTick, poseStack, buffers, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(WorkLightsEntity lights) {
            return WORK_LIGHTS_TEXTURE;
        }
    }
}
