package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cleanup.DungBeetleEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The ball behind a dung beetle, rolling as it's pushed, and as big as it has got. */
public class DungBallLayer extends RenderLayer<DungBeetleEntity, DungBeetleModel> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/dung_beetle/ball.png");
    /** How big a finished ball is next to the model. */
    private static final float FULL = 1.55F;

    private final ModelPart ball;

    public DungBallLayer(RenderLayerParent<DungBeetleEntity, DungBeetleModel> renderer, ModelPart ball) {
        super(renderer);
        this.ball = ball;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, DungBeetleEntity beetle, float limbSwing, float limbSwingAmount, float partialTick,
            float ageInTicks, float netHeadYaw, float headPitch) {
        if (beetle.getBall() == 0 || beetle.isInvisible()) {
            return;
        }
        float size = FULL * (0.3F + 0.7F * beetle.getBall() / DungBeetleEntity.BALL);
        float radius = DungBallModel.RADIUS * size;
        pose.pushPose();
        // On the ground right behind it; a digging beetle has sunk its ball half into the soil.
        pose.translate(0.0F, (24.0F + (beetle.isDigging() ? radius * 0.6F : 0.0F) - radius) / 16.0F, (5.5F + radius) / 16.0F);
        pose.mulPose(Axis.XN.rotation(beetle.rolled(partialTick)));
        pose.scale(size, size, size);
        pose.translate(0.0F, -DungBallModel.MIDDLE / 16.0F, 0.0F);
        ball.render(pose, buffers.getBuffer(RenderType.entitySolid(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
