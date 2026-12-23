package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mill.WindmillBlockEntity;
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
 * Draws a Windmill's four sails turning on the hub at the front of its cap, at the speed the wind
 * gives it (see {@link WindmillBlockEntity#getAngle}). Each sail is a wooden spar with a canvas
 * stretched on battens beside it, reaching almost two and a half blocks out.
 */
public class WindmillRenderer implements BlockEntityRenderer<WindmillBlockEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("windmill_sails"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/windmill_sails.png");
    /** How far in front of the block's middle the sails turn: on the end of the axle. */
    private static final float HUB_OFFSET = 0.5F + 2.0F / 16.0F;

    private final ModelPart sails;

    public WindmillRenderer(BlockEntityRendererProvider.Context context) {
        this.sails = context.bakeLayer(LAYER).getChild("sails");
    }

    /** The sails face +z and turn about the z axis, in pixels from the hub's middle. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition sails = mesh.getRoot().addOrReplaceChild("sails",
                CubeListBuilder.create().texOffs(37, 0).addBox(-3.0F, -3.0F, -2.0F, 6.0F, 6.0F, 4.0F)
                        // The iron cap over the hub, and the nut on it.
                        .texOffs(37, 10).addBox(-2.0F, -2.0F, 1.5F, 4.0F, 4.0F, 1.5F)
                        .texOffs(57, 0).addBox(-1.0F, -1.0F, 2.5F, 2.0F, 2.0F, 1.5F), PartPose.ZERO);
        for (int arm = 0; arm < 4; arm++) {
            sails.addOrReplaceChild("arm" + arm, CubeListBuilder.create()
                            // The spar, from the hub out.
                            .texOffs(0, 0).addBox(-1.0F, -38.0F, -1.0F, 2.0F, 36.0F, 2.0F)
                            // The canvas on its battens, along one side of the spar and just behind it.
                            .texOffs(13, 0).addBox(1.0F, -37.0F, -0.5F, 11.0F, 28.0F, 1.0F)
                            // The battens across it, front and back, and the long edge they're nailed to.
                            .texOffs(37, 16).addBox(0.75F, -36.5F, -0.9F, 11.0F, 1.0F, 1.8F)
                            .texOffs(37, 16).addBox(0.75F, -29.75F, -0.9F, 11.0F, 1.0F, 1.8F)
                            .texOffs(37, 16).addBox(0.75F, -23.0F, -0.9F, 11.0F, 1.0F, 1.8F)
                            .texOffs(37, 16).addBox(0.75F, -16.25F, -0.9F, 11.0F, 1.0F, 1.8F)
                            .texOffs(37, 16).addBox(0.75F, -9.75F, -0.9F, 11.0F, 1.0F, 1.8F)
                            .texOffs(8, 0).addBox(11.5F, -37.5F, -0.75F, 1.0F, 29.0F, 1.5F),
                    PartPose.rotation(0.0F, 0.0F, arm * (float) Math.PI / 2.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(WindmillBlockEntity windmill, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (windmill.getLevel() == null) {
            return;
        }
        Direction facing = windmill.getFacing();
        // The cap itself is solid, so light the sails by the air in front of it.
        int light = LevelRenderer.getLightColor(windmill.getLevel(), windmill.getBlockPos().relative(facing));
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(0.0F, 0.0F, HUB_OFFSET);
        pose.mulPose(Axis.ZP.rotationDegrees(windmill.getAngle(partialTick)));
        sails.render(pose, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** The sails reach two and a half blocks around the hub, so keep drawing them while any part is in view. */
    @Override
    public AABB getRenderBoundingBox(WindmillBlockEntity windmill) {
        BlockPos pos = windmill.getBlockPos();
        return new AABB(pos).inflate(WindmillBlockEntity.SAIL_REACH + 1);
    }
}
