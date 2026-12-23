package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pack.MillSweepBlockEntity;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/**
 * Draws a Mill Sweep's arm: a long beam out from the post at the height of a donkey's back, braced from the top of the post,
 * with a yoke at its end. It points at the hitched animal as it walks round (see {@link MillSweepBlockEntity#armAngle}).
 */
public class MillSweepRenderer implements BlockEntityRenderer<MillSweepBlockEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mill_sweep_arm"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/mill_sweep_arm.png");

    private final ModelPart arm;

    public MillSweepRenderer(BlockEntityRendererProvider.Context context) {
        this.arm = context.bakeLayer(LAYER).getChild("arm");
    }

    /** The arm reaches out along +x from the middle of the post, in pixels, its underside 4 pixels up the sweep's block. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        int reach = MillSweepBlockEntity.ARM_REACH * 16;
        PartDefinition arm = mesh.getRoot().addOrReplaceChild("arm", CubeListBuilder.create()
                        // The beam, from the post out over the ring.
                        .texOffs(24, 10).addBox(1.5F, 4.0F, -1.5F, reach - 1.5F, 3.0F, 3.0F)
                        // The yoke across its end, and the two hames hanging down either side of the animal's neck.
                        .texOffs(0, 0).addBox(reach - 2.0F, 2.5F, -5.0F, 2.0F, 2.0F, 10.0F)
                        .texOffs(123, 0).addBox(reach - 1.5F, -1.5F, -5.0F, 1.0F, 4.0F, 1.0F)
                        .texOffs(123, 0).addBox(reach - 1.5F, -1.5F, 4.0F, 1.0F, 4.0F, 1.0F)
                        // The collar round the post it turns on.
                        .texOffs(24, 0).addBox(-3.0F, 3.5F, -3.0F, 6.0F, 4.0F, 6.0F)
                        // The iron bands round the collar and the beam's end, and a ring to tie the lead to.
                        .texOffs(48, 0).addBox(-3.25F, 4.25F, -3.25F, 6.5F, 1.0F, 6.5F)
                        .texOffs(74, 0).addBox(reach - 5.0F, 3.75F, -1.75F, 2.0F, 3.5F, 3.5F)
                        .texOffs(123, 5).addBox(reach - 9.0F, 3.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        // The brace, from high on the post down to the middle of the beam.
        float run = 18.0F;
        float drop = 8.0F;
        float length = (float) Math.sqrt(run * run + drop * drop);
        arm.addOrReplaceChild("brace", CubeListBuilder.create().texOffs(0, 16).addBox(0.0F, -1.0F, -1.0F, length, 2.0F, 2.0F),
                PartPose.offsetAndRotation(2.0F, 14.0F, 0.0F, 0.0F, 0.0F, (float) -Math.atan2(drop, run)));
        return LayerDefinition.create(mesh, 128, 32);
    }

    @Override
    public void render(MillSweepBlockEntity sweep, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (sweep.getLevel() == null) {
            return;
        }
        // The arm reaches out over the ring: light it by the air at its end rather than by the post.
        float angle = sweep.armAngle(partialTick);
        double radians = Math.toRadians(angle);
        BlockPos end = sweep.getBlockPos().offset((int) Math.round(Math.cos(radians) * 2.0), 0, (int) Math.round(Math.sin(radians) * 2.0));
        int light = Math.max(packedLight, LevelRenderer.getLightColor(sweep.getLevel(), end));
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-angle));
        arm.render(pose, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** The arm reaches three blocks round the post, so keep drawing it while any of it is in view. */
    @Override
    public AABB getRenderBoundingBox(MillSweepBlockEntity sweep) {
        return new AABB(sweep.getBlockPos()).inflate(MillSweepBlockEntity.ARM_REACH + 1, 1, MillSweepBlockEntity.ARM_REACH + 1);
    }
}
