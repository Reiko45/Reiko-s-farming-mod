package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reindeer.ReindeerEntity;
import io.github.reiko45.reikosfarming.reindeer.ReindeerSledEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Reindeer Sled, and the traces from the foot of its dashboard to the girth of each reindeer hitched to it: a leather
 * strap to either side of each, drawn as two crossed strips so it shows from any angle.
 */
public class ReindeerSledRenderer extends EntityRenderer<ReindeerSledEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/reindeer_sled.png");
    /** Where a trace is buckled to a reindeer's girth: how far ahead of its middle, out to either side and up, in blocks. */
    private static final double GIRTH_AHEAD = 0.28;
    private static final double GIRTH_SIDE = 0.31;
    private static final double GIRTH_HEIGHT = 0.9;
    /** How wide a trace is, in blocks. */
    private static final float STRAP = 0.06F;

    private final ReindeerSledModel model;

    public ReindeerSledRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new ReindeerSledModel(context.bakeLayer(ReindeerSledModel.LAYER));
        this.shadowRadius = 0.7F;
    }

    @Override
    public void render(ReindeerSledEntity sled, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float yaw = Mth.rotLerp(partialTick, sled.yRotO, sled.getYRot());
        renderTraces(sled, yaw, partialTick, pose, buffer, packedLight);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up
        model.setupAnim(sled.hasBells());
        model.render(pose, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(sled, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /** Draws the traces, from the sled's middle (where the pose is). */
    private void renderTraces(ReindeerSledEntity sled, float yaw, float partialTick, PoseStack pose, VertexConsumer buffer, int light) {
        Vec3 middle = sled.getPosition(partialTick);
        Vec3 forward = ReindeerSledEntity.forward(yaw);
        Vec3 left = ReindeerSledEntity.left(yaw);
        Vec3 dash = forward.scale(ReindeerSledModel.TRACE_FORWARD).add(0.0, ReindeerSledModel.TRACE_HEIGHT, 0.0);
        for (ReindeerEntity reindeer : sled.team()) {
            float bodyYaw = Mth.rotLerp(partialTick, reindeer.yBodyRotO, reindeer.yBodyRot);
            Vec3 girth = reindeer.getPosition(partialTick).subtract(middle)
                    .add(ReindeerSledEntity.forward(bodyYaw).scale(GIRTH_AHEAD))
                    .add(0.0, GIRTH_HEIGHT, 0.0);
            Vec3 across = ReindeerSledEntity.left(bodyYaw);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 from = dash.add(left.scale(side * ReindeerSledModel.TRACE_SIDE));
                Vec3 to = girth.add(across.scale(side * GIRTH_SIDE));
                strap(pose, buffer, light, from, to);
            }
        }
    }

    /** A strap from {@code from} to {@code to}: one strip edge-up, and one lying flat. */
    private static void strap(PoseStack pose, VertexConsumer buffer, int light, Vec3 from, Vec3 to) {
        Vec3 along = to.subtract(from);
        if (along.lengthSqr() < 1.0E-4) {
            return;
        }
        Vec3 up = new Vec3(0.0, STRAP / 2.0, 0.0);
        Vec3 flat = along.cross(new Vec3(0.0, 1.0, 0.0));
        flat = flat.lengthSqr() < 1.0E-6 ? new Vec3(STRAP / 2.0, 0.0, 0.0) : flat.normalize().scale(STRAP / 2.0);
        strip(pose, buffer, light, from, to, up, flat.normalize());
        strip(pose, buffer, light, from, to, flat, new Vec3(0.0, 1.0, 0.0));
    }

    private static void strip(PoseStack pose, VertexConsumer buffer, int light, Vec3 from, Vec3 to, Vec3 half, Vec3 normal) {
        float u0 = (float) ReindeerSledModel.STRAP_U / ReindeerSledModel.TEXTURE_WIDTH;
        float u1 = (float) (ReindeerSledModel.STRAP_U + 8) / ReindeerSledModel.TEXTURE_WIDTH;
        float v0 = (float) ReindeerSledModel.STRAP_V / ReindeerSledModel.TEXTURE_HEIGHT;
        float v1 = (float) (ReindeerSledModel.STRAP_V + 4) / ReindeerSledModel.TEXTURE_HEIGHT;
        PoseStack.Pose last = pose.last();
        vertex(buffer, last, from.add(half), u0, v0, light, normal);
        vertex(buffer, last, from.subtract(half), u0, v1, light, normal);
        vertex(buffer, last, to.subtract(half), u1, v1, light, normal);
        vertex(buffer, last, to.add(half), u1, v0, light, normal);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 at, float u, float v, int light, Vec3 normal) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    @Override
    public ResourceLocation getTextureLocation(ReindeerSledEntity sled) {
        return TEXTURE;
    }
}
