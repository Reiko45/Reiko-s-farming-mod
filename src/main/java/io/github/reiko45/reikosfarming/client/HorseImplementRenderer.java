package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.plough.HorseImplementEntity;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a horse-drawn tool (see {@link HorseImplementEntity}), and while it's hitched, the traces from the ends of its whippletree
 * to the animal's shoulders: a leather strap to either side, drawn as two crossed strips so it shows from any angle (as the
 * Reindeer Sled's are). A hitched tool is placed from where its animal is drawn this frame, so the traces stay taut. What it
 * looks like is up to each kind: {@link #renderBody}, and where its whippletree's ends are.
 */
public abstract class HorseImplementRenderer<T extends HorseImplementEntity> extends EntityRenderer<T> {
    protected static final float PIXEL = 1.0F / 16.0F;
    /** Where the traces are buckled to the animal's collar, as shares of its width (ahead and out) and height (up). */
    private static final double COLLAR_AHEAD = 0.32;
    private static final double COLLAR_SIDE = 0.3;
    private static final double COLLAR_HEIGHT = 0.62;
    /** How wide a trace is, in blocks. */
    protected static final float STRAP = 0.08F;

    protected HorseImplementRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Its texture, which the traces' leather is on too. */
    protected abstract ResourceLocation texture();

    /** Where the traces' leather is on its texture: u, v, width and height of the patch, and the texture's size. */
    protected abstract int[] strapPatch();

    /**
     * Where the end of its whippletree on {@code side} (-1 its left, 1 its right) is, from its middle, in blocks: the tool heading
     * {@code yaw}, posed as it's drawn at {@code partialTick}.
     */
    protected abstract Vec3 whippletreeEnd(T tool, int side, float yaw, float partialTick);

    /**
     * Draws the tool itself. The pose is at its middle, turned to face its heading: +z forward, +x to its left, +y up.
     */
    protected abstract void renderBody(T tool, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight);

    /** Draws anything else that hangs off it, in the same space the traces are drawn in: chains, say. */
    protected void renderRigging(T tool, float yaw, float partialTick, PoseStack pose, VertexConsumer buffer, int light) {
    }

    @Override
    public void render(T tool, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, tool.yRotO, tool.getYRot());
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture()));
        Mob puller = tool.puller();
        if (puller != null) {
            float pullerYaw = FarmWagonEntity.pullerYaw(puller, partialTick);
            Vec3 at = tool.middleFor(HorseImplementEntity.noseFor(FarmWagonEntity.hitchPoint(puller, partialTick), pullerYaw), yaw);
            Vec3 drawnAt = tool.getPosition(partialTick);
            pose.translate(at.x - drawnAt.x, 0.0, at.z - drawnAt.z);
            renderTraces(tool, puller, at, yaw, partialTick, pose, buffer, packedLight);
        }
        renderRigging(tool, yaw, partialTick, pose, buffer, packedLight);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        renderBody(tool, partialTick, pose, buffers, packedLight);
        pose.popPose();
        super.render(tool, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /**
     * Where a point of the tool is, from its middle, in blocks: {@code left}, {@code up} and {@code forward} of it in pixels, the
     * tool heading {@code yaw}.
     */
    protected static Vec3 pointAt(double left, double up, double forward, float yaw) {
        Vec3 ahead = HorseImplementEntity.forward(yaw);
        Vec3 leftward = HorseImplementEntity.right(yaw).scale(-1.0);
        return ahead.scale(forward * PIXEL).add(leftward.scale(left * PIXEL)).add(0.0, up * PIXEL, 0.0);
    }

    /** Draws the traces, from its whippletree ({@code at} is its middle, where the pose is) to {@code puller}'s collar. */
    private void renderTraces(T tool, Mob puller, Vec3 at, float yaw, float partialTick, PoseStack pose, VertexConsumer buffer, int light) {
        float bodyYaw = FarmWagonEntity.pullerYaw(puller, partialTick);
        Vec3 collar = puller.getPosition(partialTick).subtract(at)
                .add(HorseImplementEntity.forward(bodyYaw).scale(puller.getBbWidth() * COLLAR_AHEAD))
                .add(0.0, puller.getBbHeight() * COLLAR_HEIGHT, 0.0);
        Vec3 across = HorseImplementEntity.right(bodyYaw).scale(-puller.getBbWidth() * COLLAR_SIDE);
        for (int side = -1; side <= 1; side += 2) {
            strap(pose, buffer, light, whippletreeEnd(tool, side, yaw, partialTick), collar.add(across.scale(side)), strapPatch(), STRAP);
        }
    }

    /** A strap {@code width} wide from {@code from} to {@code to}: one strip edge-up, and one lying flat. {@code patch} as {@link #strapPatch}. */
    protected static void strap(PoseStack pose, VertexConsumer buffer, int light, Vec3 from, Vec3 to, int[] patch, float width) {
        Vec3 along = to.subtract(from);
        if (along.lengthSqr() < 1.0E-4) {
            return;
        }
        Vec3 up = new Vec3(0.0, width / 2.0, 0.0);
        Vec3 flat = along.cross(new Vec3(0.0, 1.0, 0.0));
        flat = flat.lengthSqr() < 1.0E-6 ? new Vec3(width / 2.0, 0.0, 0.0) : flat.normalize().scale(width / 2.0);
        strip(pose, buffer, light, from, to, up, flat.normalize(), patch);
        strip(pose, buffer, light, from, to, flat, new Vec3(0.0, 1.0, 0.0), patch);
    }

    private static void strip(PoseStack pose, VertexConsumer buffer, int light, Vec3 from, Vec3 to, Vec3 half, Vec3 normal, int[] patch) {
        float u0 = (float) patch[0] / patch[4];
        float u1 = (float) (patch[0] + patch[2]) / patch[4];
        float v0 = (float) patch[1] / patch[5];
        float v1 = (float) (patch[1] + patch[3]) / patch[5];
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
    public ResourceLocation getTextureLocation(T tool) {
        return texture();
    }
}
