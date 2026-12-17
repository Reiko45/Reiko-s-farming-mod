package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plough.HorsePloughEntity;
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
 * Draws a Horse Plough, upright with its share sunk in the ground or tipped up on its landside, and, while it's hitched, the
 * traces from the ends of its whippletree to the animal's shoulders: a leather strap to either side, drawn as two crossed
 * strips so it shows from any angle (as the Reindeer Sled's are). A hitched plough is placed from where its animal is drawn
 * this frame, so the traces stay taut.
 */
public class HorsePloughRenderer extends EntityRenderer<HorsePloughEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/horse_plough.png");
    private static final float PIXEL = 1.0F / 16.0F;
    /** How far it rolls over onto its landside, tipped up, in radians. */
    private static final float TIPPED = 78.0F * Mth.DEG_TO_RAD;
    /** How deep the share sinks into the ground when it's set in, in pixels. */
    private static final float SINK = 1.5F;
    /** Where the traces are buckled to the animal's collar, as shares of its width (ahead and out) and height (up). */
    private static final double COLLAR_AHEAD = 0.32;
    private static final double COLLAR_SIDE = 0.3;
    private static final double COLLAR_HEIGHT = 0.62;
    /** How wide a trace is, in blocks. */
    private static final float STRAP = 0.08F;

    private final HorsePloughModel model;

    public HorsePloughRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new HorsePloughModel(context.bakeLayer(HorsePloughModel.LAYER));
        this.shadowRadius = 0.6F;
    }

    @Override
    public void render(HorsePloughEntity plough, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, plough.yRotO, plough.getYRot());
        float tip = plough.tip(partialTick);
        Mob puller = plough.puller();
        if (puller != null) {
            float pullerYaw = FarmWagonEntity.pullerYaw(puller, partialTick);
            Vec3 at = HorsePloughEntity.middleFor(HorsePloughEntity.noseFor(FarmWagonEntity.hitchPoint(puller, partialTick), pullerYaw), yaw);
            Vec3 drawnAt = plough.getPosition(partialTick);
            pose.translate(at.x - drawnAt.x, 0.0, at.z - drawnAt.z);
            renderTraces(plough, puller, at, yaw, tip, partialTick, pose, buffer, packedLight);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        pose.translate(0.0F, -SINK * PIXEL * (1.0F - tip), 0.0F);
        // Tipped up, it rolls over onto the bottom edge of its landside, on its left.
        pose.translate(HorsePloughModel.LANDSIDE_EDGE * PIXEL, 0.0F, 0.0F);
        pose.mulPose(Axis.ZP.rotation(-TIPPED * tip));
        pose.translate(-HorsePloughModel.LANDSIDE_EDGE * PIXEL, 0.0F, 0.0F);
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up, +x to its right
        model.setupAnim(plough.spin(partialTick));
        model.render(pose, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(plough, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /**
     * Where a point of the plough is, from its share: {@code left}, {@code up} and {@code forward} of it in pixels as it stands
     * upright, the plough heading {@code yaw}, tipped {@code tip} of the way over onto its landside and sunk as it's drawn.
     */
    static Vec3 pointOf(double left, double up, double forward, float yaw, float tip) {
        double angle = TIPPED * tip;
        double l = left - HorsePloughModel.LANDSIDE_EDGE;
        double rolledLeft = l * Math.cos(angle) + up * Math.sin(angle) + HorsePloughModel.LANDSIDE_EDGE;
        double rolledUp = -l * Math.sin(angle) + up * Math.cos(angle) - SINK * (1.0F - tip);
        Vec3 ahead = HorsePloughEntity.forward(yaw);
        Vec3 leftward = HorsePloughEntity.right(yaw).scale(-1.0);
        return ahead.scale(forward * PIXEL).add(leftward.scale(rolledLeft * PIXEL)).add(0.0, rolledUp * PIXEL, 0.0);
    }

    /** Draws the traces, from the plough's share ({@code at}, where the pose is) to {@code puller}'s collar. */
    private void renderTraces(HorsePloughEntity plough, Mob puller, Vec3 at, float yaw, float tip, float partialTick, PoseStack pose,
            VertexConsumer buffer, int light) {
        float bodyYaw = FarmWagonEntity.pullerYaw(puller, partialTick);
        Vec3 collar = puller.getPosition(partialTick).subtract(at)
                .add(HorsePloughEntity.forward(bodyYaw).scale(puller.getBbWidth() * COLLAR_AHEAD))
                .add(0.0, puller.getBbHeight() * COLLAR_HEIGHT, 0.0);
        Vec3 across = HorsePloughEntity.right(bodyYaw).scale(-puller.getBbWidth() * COLLAR_SIDE);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 from = pointOf(side * HorsePloughModel.WHIPPLETREE_SIDE, HorsePloughModel.WHIPPLETREE_HEIGHT,
                    HorsePloughModel.WHIPPLETREE_FORWARD, yaw, tip);
            strap(pose, buffer, light, from, collar.add(across.scale(side)));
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
        float u0 = (float) HorsePloughModel.STRAP_U / HorsePloughModel.TEXTURE_WIDTH;
        float u1 = (float) (HorsePloughModel.STRAP_U + 8) / HorsePloughModel.TEXTURE_WIDTH;
        float v0 = (float) HorsePloughModel.STRAP_V / HorsePloughModel.TEXTURE_HEIGHT;
        float v1 = (float) (HorsePloughModel.STRAP_V + 4) / HorsePloughModel.TEXTURE_HEIGHT;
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
    public ResourceLocation getTextureLocation(HorsePloughEntity plough) {
        return TEXTURE;
    }
}
