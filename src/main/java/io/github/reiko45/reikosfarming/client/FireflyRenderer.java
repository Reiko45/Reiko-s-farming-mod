package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.insect.FireflyEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a firefly as two little cards that always face you: the dark beetle itself, lit like anything else, and over it the
 * glow of its tail, drawn at full brightness and added onto what's behind it, so it shines in the dark. The glow swells and
 * fades as the firefly blinks (see {@link FireflyEntity#glow}).
 */
public class FireflyRenderer extends EntityRenderer<FireflyEntity> {
    private static final ResourceLocation BODY = ReikosFarming.id("textures/entity/firefly/body.png");
    private static final ResourceLocation GLOW = ReikosFarming.id("textures/entity/firefly/glow.png");
    private static final RenderType BODY_TYPE = RenderType.entityCutoutNoCull(BODY);
    private static final RenderType GLOW_TYPE = RenderType.eyes(GLOW);
    /** How big the body card is, in blocks. */
    private static final float BODY_SIZE = 0.12F;
    /** How big the glow is at its brightest, in blocks. */
    private static final float GLOW_SIZE = 0.6F;

    public FireflyRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(FireflyEntity firefly, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.translate(0.0F, firefly.getBbHeight() * 0.5F, 0.0F);
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        // A dark little body, all but lost at night but for its glow.
        card(buffers.getBuffer(BODY_TYPE), poseStack.last(), BODY_SIZE, light, 0xFF8C8C8C);
        float glow = firefly.glow(firefly.tickCount + partialTick);
        if (glow > 0.01F) {
            int shade = (int) (255 * glow);
            int color = 0xFF000000 | shade << 16 | shade << 8 | shade;
            card(buffers.getBuffer(GLOW_TYPE), poseStack.last(), GLOW_SIZE * (0.6F + 0.4F * glow), 0xF000F0, color);
        }
        poseStack.popPose();
        super.render(firefly, yaw, partialTick, poseStack, buffers, light);
    }

    /** A square card {@code size} blocks across, centred on the firefly and facing the camera. */
    private static void card(VertexConsumer consumer, PoseStack.Pose pose, float size, int light, int color) {
        float half = size * 0.5F;
        vertex(consumer, pose, -half, -half, 0, 1, light, color);
        vertex(consumer, pose, half, -half, 1, 1, light, color);
        vertex(consumer, pose, half, half, 1, 0, light, color);
        vertex(consumer, pose, -half, half, 0, 0, light, color);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, int u, int v, int light, int color) {
        consumer.addVertex(pose, x, y, 0.0F)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(FireflyEntity firefly) {
        return BODY;
    }
}
