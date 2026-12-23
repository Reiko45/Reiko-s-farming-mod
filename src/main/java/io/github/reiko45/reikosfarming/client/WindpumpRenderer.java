package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.well.WindpumpBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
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
 * Draws a Windpump's wheel turning in front of its gearbox, at the speed the wind gives it: a ring of {@value #BLADES} steel
 * blades, each set at a slant, on spokes from the hub to an outer rim, nearly a block and a half across.
 */
public class WindpumpRenderer implements BlockEntityRenderer<WindpumpBlockEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("windpump_wheel"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/windpump_wheel.png");
    /** How many blades the wheel has. */
    public static final int BLADES = 18;
    /** How far in front of the block's middle the wheel turns: on the end of the shaft. */
    private static final float HUB_OFFSET = 9.0F / 16.0F;
    /** The hub's height in the block: the gearbox's middle. */
    private static final float HUB_HEIGHT = 7.0F / 16.0F;

    private final ModelPart wheel;

    public WindpumpRenderer(BlockEntityRendererProvider.Context context) {
        this.wheel = context.bakeLayer(LAYER).getChild("wheel");
    }

    /** The wheel faces +z and turns about the z axis, in pixels from the hub's middle. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition wheel = mesh.getRoot().addOrReplaceChild("wheel",
                CubeListBuilder.create().texOffs(14, 0).addBox(-2.0F, -2.0F, -1.5F, 4.0F, 4.0F, 3.0F)
                        .texOffs(28, 0).addBox(-1.0F, -1.0F, -2.5F, 2.0F, 2.0F, 5.0F), PartPose.ZERO);
        float step = (float) (Math.PI * 2.0 / BLADES);
        for (int i = 0; i < BLADES; i++) {
            PartDefinition arm = wheel.addOrReplaceChild("arm" + i, CubeListBuilder.create()
                            // The spoke, from the hub out to the rim, and a piece of the rim.
                            .texOffs(0, 0).addBox(-0.5F, -23.0F, -0.5F, 1.0F, 21.0F, 1.0F)
                            .texOffs(42, 0).addBox(-4.0F, -23.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.01F))
                            // A piece of the inner ring, that the feet of the blades are tied to.
                            .texOffs(42, 2).addBox(-1.75F, -8.5F, -0.4F, 3.5F, 0.8F, 0.8F),
                    PartPose.rotation(0.0F, 0.0F, i * step));
            // The blade on its spoke, from a third of the way out to the rim, twisted to catch the wind.
            arm.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(4, 0).addBox(-2.5F, -22.0F, 0.0F, 5.0F, 15.0F, 0.0F),
                    PartPose.rotation(0.0F, 0.45F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(WindpumpBlockEntity windpump, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (windpump.getLevel() == null) {
            return;
        }
        Direction facing = windpump.getFacing();
        // The gearbox is solid, so light the wheel by the air in front of it.
        int light = LevelRenderer.getLightColor(windpump.getLevel(), windpump.getBlockPos().relative(facing));
        pose.pushPose();
        pose.translate(0.5F, HUB_HEIGHT, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(0.0F, 0.0F, HUB_OFFSET);
        pose.mulPose(Axis.ZP.rotationDegrees(windpump.getAngle(partialTick)));
        wheel.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** The wheel reaches out past the block, so keep drawing it while any part is in view. */
    @Override
    public AABB getRenderBoundingBox(WindpumpBlockEntity windpump) {
        BlockPos pos = windpump.getBlockPos();
        return new AABB(pos).inflate(WindpumpBlockEntity.WHEEL_REACH + 1);
    }
}
