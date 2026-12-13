package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mill.WaterWheelBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/**
 * Draws a Water Wheel turning on its hub, at the speed and the way the water turns it (see
 * {@link WaterWheelBlockEntity#getAngle}): two rims of eight dark-oak felloes on eight spokes each, either side of a
 * banded hub, and eight broad paddles between them reaching out to the edge of the 3x3 square it turns in.
 */
public class WaterWheelRenderer implements BlockEntityRenderer<WaterWheelBlockEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("water_wheel"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/water_wheel.png");
    /** How far out the paddles reach, in pixels: to the edge of the 3x3 square. */
    public static final float PADDLE_REACH = 23.5F;

    private final ModelPart wheel;

    public WaterWheelRenderer(BlockEntityRendererProvider.Context context) {
        this.wheel = context.bakeLayer(LAYER).getChild("wheel");
    }

    /** The wheel faces +z, its axle along z, and turns about the z axis, in pixels from the hub's middle. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition wheel = mesh.getRoot().addOrReplaceChild("wheel",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 6.0F, 10.0F), PartPose.ZERO);
        float eighth = (float) Math.PI / 4.0F;
        for (int i = 0; i < 8; i++) {
            // A spoke and a felloe of the rim for each rim, the felloe across the spoke's end.
            wheel.addOrReplaceChild("spokes" + i, CubeListBuilder.create()
                            .texOffs(32, 0).addBox(-1.0F, -20.0F, -5.0F, 2.0F, 17.0F, 2.0F)
                            .texOffs(32, 0).addBox(-1.0F, -20.0F, 3.0F, 2.0F, 17.0F, 2.0F)
                            .texOffs(0, 20).addBox(-9.0F, -22.0F, -5.0F, 18.0F, 2.0F, 2.0F)
                            .texOffs(0, 20).addBox(-9.0F, -22.0F, 3.0F, 18.0F, 2.0F, 2.0F),
                    PartPose.rotation(0.0F, 0.0F, i * eighth));
            // A paddle between each pair of spokes, from inside the rims out past them.
            wheel.addOrReplaceChild("paddle" + i, CubeListBuilder.create()
                            .texOffs(0, 26).addBox(-0.75F, -PADDLE_REACH, -4.5F, 1.5F, 8.5F, 9.0F),
                    PartPose.rotation(0.0F, 0.0F, (i + 0.5F) * eighth));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(WaterWheelBlockEntity wheelEntity, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (wheelEntity.getLevel() == null) {
            return;
        }
        Direction facing = wheelEntity.getFacing();
        // Light it by the air above the hub, which the wheel turns through: the water and the hub itself are darker.
        int light = LevelRenderer.getLightColor(wheelEntity.getLevel(), wheelEntity.getBlockPos().above());
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot())); // +z along the axle, +x away from the clockwise side
        // The angle grows as the bottom paddles move towards the clockwise side, which is -x here.
        pose.mulPose(Axis.ZP.rotationDegrees(-wheelEntity.getAngle(partialTick)));
        wheel.render(pose, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** The paddles reach a block and a half from the hub, so keep drawing them while any part is in view. */
    @Override
    public AABB getRenderBoundingBox(WaterWheelBlockEntity wheel) {
        BlockPos pos = wheel.getBlockPos();
        return new AABB(pos).inflate(WaterWheelBlockEntity.REACH + 1);
    }
}
