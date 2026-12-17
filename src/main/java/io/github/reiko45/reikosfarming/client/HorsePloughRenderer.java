package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plough.HorsePloughEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Horse Plough, upright with its share sunk in the ground or tipped up on its landside, and its traces (see
 * {@link HorseImplementRenderer}).
 */
public class HorsePloughRenderer extends HorseImplementRenderer<HorsePloughEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/horse_plough.png");
    private static final int[] STRAP_PATCH = {HorsePloughModel.STRAP_U, HorsePloughModel.STRAP_V, 8, 4,
            HorsePloughModel.TEXTURE_WIDTH, HorsePloughModel.TEXTURE_HEIGHT};
    /** How far it rolls over onto its landside, tipped up, in radians. */
    private static final float TIPPED = 78.0F * Mth.DEG_TO_RAD;
    /** How deep the share sinks into the ground when it's set in, in pixels. */
    private static final float SINK = 1.5F;

    private final HorsePloughModel model;

    public HorsePloughRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new HorsePloughModel(context.bakeLayer(HorsePloughModel.LAYER));
        this.shadowRadius = 0.6F;
    }

    @Override
    protected ResourceLocation texture() {
        return TEXTURE;
    }

    @Override
    protected int[] strapPatch() {
        return STRAP_PATCH;
    }

    @Override
    protected void renderBody(HorsePloughEntity plough, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        float tip = plough.tip(partialTick);
        pose.translate(0.0F, -SINK * PIXEL * (1.0F - tip), 0.0F);
        // Tipped up, it rolls over onto the bottom edge of its landside, on its left.
        pose.translate(HorsePloughModel.LANDSIDE_EDGE * PIXEL, 0.0F, 0.0F);
        pose.mulPose(Axis.ZP.rotation(-TIPPED * tip));
        pose.translate(-HorsePloughModel.LANDSIDE_EDGE * PIXEL, 0.0F, 0.0F);
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up, +x to its right
        model.setupAnim(plough.spin(partialTick));
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
    }

    @Override
    protected Vec3 whippletreeEnd(HorsePloughEntity plough, int side, float yaw, float partialTick) {
        return pointOf(side * HorsePloughModel.WHIPPLETREE_SIDE, HorsePloughModel.WHIPPLETREE_HEIGHT, HorsePloughModel.WHIPPLETREE_FORWARD,
                yaw, plough.tip(partialTick));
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
        return pointAt(rolledLeft, rolledUp, forward, yaw);
    }
}
