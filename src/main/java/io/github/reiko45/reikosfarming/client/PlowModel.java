package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A three-bottom plow: an A-frame from the tow ball to a toolbar, with a leg, moldboard and share for each of the three
 * rows it tills, and a fourth and fifth on its wings. See {@link AttachmentModel} for how it's placed and raised.
 */
public class PlowModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("plow"), "main");
    /** Where the three legs stand across the toolbar, a block apart. */
    private static final float[] ROWS = {-16.0F, 0.0F, 16.0F};

    public PlowModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Everything hangs off the hitch, so tipping the frame keeps it on the ball. Boxes below are given relative to
        // it: subtract (0, HITCH_Y, HITCH_Z) from a position on the plow.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                // The coupler on the ball, and the tongue back to the toolbar.
                .texOffs(106, 8).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(50, 0).addBox(-1.0F, -1.0F, -16.0F, 2.0F, 2.0F, 15.0F)
                // The toolbar, 2.75 blocks across.
                .texOffs(0, 25).addBox(-22.0F, -2.0F, -22.0F, 44.0F, 3.0F, 3.0F)
                // The headstock over the middle of it, and the braces' plate.
                .texOffs(92, 0).addBox(-2.5F, -4.0F, -22.75F, 5.0F, 3.0F, 4.5F)
                .texOffs(94, 21).addBox(-3.0F, -2.0F, -10.0F, 6.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The two braces of the A-frame, from the tongue out to the ends of the toolbar.
        float brace = (float) Math.atan2(20.0, 12.0);
        frame.addOrReplaceChild("left_brace", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -1.0F, -23.0F, 2.0F, 2.0F, 23.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -8.0F, 0.0F, brace, 0.0F));
        frame.addOrReplaceChild("right_brace", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -1.0F, -23.0F, 2.0F, 2.0F, 23.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -8.0F, 0.0F, -brace, 0.0F));
        for (int i = 0; i < ROWS.length; i++) {
            float x = ROWS[i];
            frame.addOrReplaceChild("leg_" + i, CubeListBuilder.create()
                    .texOffs(84, 0).addBox(x - 1.0F, 1.0F, -21.0F, 2.0F, 7.0F, 2.0F)
                    // The clamp that holds it on the bar, and the disc that slices the sod ahead of it.
                    .texOffs(111, 0).addBox(x - 1.5F, -2.5F, -22.5F, 3.0F, 4.0F, 4.0F),
                    PartPose.ZERO);
            // The moldboard turns the soil over to one side, so it's set at an angle; the share cuts in front of it,
            // a pixel into the ground when the plow is down.
            frame.addOrReplaceChild("bottom_" + i, CubeListBuilder.create()
                    .texOffs(106, 15).addBox(-4.0F, -4.0F, -1.0F, 8.0F, 4.0F, 2.0F)
                    .texOffs(114, 21).addBox(-1.0F, -1.0F, 1.0F, 2.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(x, 11.0F, -21.0F, 0.0F, 0.45F, 0.0F));
        }
        // The wings: a block more of toolbar each side, hinged at its ends, with one more leg and bottom on each.
        for (int side = 1; side >= -1; side -= 2) {
            float out = side * WING_SPAN; // the far end, from the hinge
            float row = side * 10.0F; // the extra row, a block out from the last one
            PartDefinition wing = frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", CubeListBuilder.create()
                    .texOffs(0, 31).addBox(Math.min(0.0F, out), -2.0F, -1.5F, WING_SPAN, 3.0F, 3.0F)
                    .texOffs(92, 8).addBox(-1.5F, -2.5F, -2.0F, 3.0F, 4.0F, 4.0F)
                    .texOffs(84, 0).addBox(row - 1.0F, 1.0F, -0.5F, 2.0F, 7.0F, 2.0F),
                    PartPose.offset(side * HINGE_X, 0.0F, -20.5F));
            wing.addOrReplaceChild("bottom", CubeListBuilder.create()
                    .texOffs(106, 15).addBox(-4.0F, -4.0F, -1.0F, 8.0F, 4.0F, 2.0F)
                    .texOffs(114, 21).addBox(-1.0F, -1.0F, 1.0F, 2.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(row, 11.0F, -0.5F, 0.0F, 0.45F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }
}
