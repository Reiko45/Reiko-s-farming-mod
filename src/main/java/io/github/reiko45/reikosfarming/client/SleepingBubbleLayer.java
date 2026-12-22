package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coralreef.ParrotfishEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** The bubble of slime a parrotfish blows round itself to sleep in: it swells out of the fish's mouth till the fish is right inside it. */
public class SleepingBubbleLayer extends RenderLayer<ParrotfishEntity, ParrotfishModel> {
    private static final RenderType BUBBLE = RenderType.entityTranslucent(ReikosFarming.id("textures/entity/parrotfish/bubble.png"));
    /** How many sides it has round and from top to bottom. */
    private static final int ROUND = 14;
    private static final int RINGS = 8;
    /** How wide, high and long it is, in dots of the fish's model, and where its middle is: that of its mouth, and that of the fish. */
    private static final float WIDE = 8.0F;
    private static final float HIGH = 9.5F;
    private static final float LONG = 16.5F;
    private static final float MIDDLE = 14.0F;
    private static final float MOUTH = -12.0F;

    public SleepingBubbleLayer(RenderLayerParent<ParrotfishEntity, ParrotfishModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, ParrotfishEntity fish, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        float grown = fish.getBubble(partialTick);
        if (grown <= 0.0F || fish.isInvisible()) {
            return;
        }
        // It goes in and out a little as the fish breathes.
        float breath = 1.0F + Mth.sin(ageInTicks * 0.05F) * 0.02F;
        float size = (float) Mth.smoothstep(grown) * breath / 16.0F;
        pose.pushPose();
        pose.translate(0.0F, MIDDLE / 16.0F, Mth.lerp(grown, MOUTH, 0.0F) / 16.0F);
        pose.scale(WIDE * size, HIGH * size, LONG * size);
        VertexConsumer buffer = buffers.getBuffer(BUBBLE);
        PoseStack.Pose at = pose.last();
        for (int ring = 0; ring < RINGS; ring++) {
            for (int side = 0; side < ROUND; side++) {
                corner(buffer, at, ring, side, light);
                corner(buffer, at, ring + 1, side, light);
                corner(buffer, at, ring + 1, side + 1, light);
                corner(buffer, at, ring, side + 1, light);
            }
        }
        pose.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose at, int ring, int side, int light) {
        float down = Mth.PI * ring / RINGS;
        float round = Mth.TWO_PI * side / ROUND;
        float x = Mth.sin(down) * Mth.cos(round);
        float y = -Mth.cos(down);
        float z = Mth.sin(down) * Mth.sin(round);
        buffer.addVertex(at, x, y, z).setColor(-1).setUv((float) side / ROUND, (float) ring / RINGS).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, x, y, z);
    }
}
