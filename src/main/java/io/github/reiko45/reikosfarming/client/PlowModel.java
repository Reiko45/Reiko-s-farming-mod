package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A three-bottom plow: an A-frame from the tow ball to a toolbar, with a leg, moldboard and share for each of the three
 * rows it tills. Drawn facing +z (towards the tractor) with -y up, as entity models are; the origin is on the ground
 * under the plow's middle. It's raised by tipping the whole frame up about the hitch.
 */
public class PlowModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("plow"), "main");
    /** The tow ball, in model pixels from the origin: 1.25 blocks ahead, 10 pixels up. */
    private static final float HITCH_Y = -10.0F;
    private static final float HITCH_Z = 20.0F;
    /** How far the frame tips up when raised. */
    private static final float RAISED_ANGLE = 17.0F * Mth.DEG_TO_RAD;
    /** Where the three legs stand across the toolbar, a block apart. */
    private static final float[] ROWS = {-16.0F, 0.0F, 16.0F};

    private final ModelPart root;
    private final ModelPart frame;

    public PlowModel(ModelPart root) {
        this.root = root;
        this.frame = root.getChild("frame");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Everything hangs off the hitch, so tipping the frame keeps it on the ball. Boxes below are given relative to
        // it: subtract (0, HITCH_Y, HITCH_Z) from a position on the plow.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                // The coupler on the ball, and the tongue back to the toolbar.
                .texOffs(88, 8).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(52, 8).addBox(-1.0F, -1.0F, -16.0F, 2.0F, 2.0F, 15.0F)
                // The toolbar, 2.75 blocks across.
                .texOffs(0, 0).addBox(-22.0F, -2.0F, -22.0F, 44.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The two braces of the A-frame, from the tongue out to the ends of the toolbar.
        float brace = (float) Math.atan2(20.0, 12.0);
        frame.addOrReplaceChild("left_brace", CubeListBuilder.create()
                .texOffs(0, 8).addBox(-1.0F, -1.0F, -23.0F, 2.0F, 2.0F, 23.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -8.0F, 0.0F, brace, 0.0F));
        frame.addOrReplaceChild("right_brace", CubeListBuilder.create()
                .texOffs(0, 8).addBox(-1.0F, -1.0F, -23.0F, 2.0F, 2.0F, 23.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -8.0F, 0.0F, -brace, 0.0F));
        for (int i = 0; i < ROWS.length; i++) {
            float x = ROWS[i];
            frame.addOrReplaceChild("leg_" + i, CubeListBuilder.create()
                    .texOffs(88, 16).addBox(x - 1.0F, 1.0F, -21.0F, 2.0F, 7.0F, 2.0F),
                    PartPose.ZERO);
            // The moldboard turns the soil over to one side, so it's set at an angle; the share cuts in front of it,
            // a pixel into the ground when the plow is down.
            frame.addOrReplaceChild("bottom_" + i, CubeListBuilder.create()
                    .texOffs(100, 16).addBox(-4.0F, -4.0F, -1.0F, 8.0F, 4.0F, 2.0F)
                    .texOffs(100, 24).addBox(-1.0F, -1.0F, 1.0F, 2.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(x, 11.0F, -21.0F, 0.0F, 0.45F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Sets how far up the plow is: 0 down in the ground, 1 raised to drive on the road. */
    public void setLift(float lift) {
        frame.xRot = -RAISED_ANGLE * lift;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
