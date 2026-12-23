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
 * A three-row seeder: an A-frame from the tow ball to a toolbar carrying a long seed box, and for each row an opener
 * (a leg with a disc that cuts the furrow) and a press wheel behind it that closes the furrow and turns as it goes, and
 * two more rows on its wings. See {@link AttachmentModel} for how it's placed and raised.
 */
public class SeederModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("seeder"), "main");
    /** Where the three rows are across the toolbar, a block apart. */
    private static final float[] ROWS = {-16.0F, 0.0F, 16.0F};

    private final ModelPart[] wheels = new ModelPart[ROWS.length + 2];

    public SeederModel(ModelPart root) {
        super(root);
        for (int i = 0; i < ROWS.length; i++) {
            wheels[i] = frame().getChild("wheel_" + i);
        }
        wheels[ROWS.length] = wing(1).getChild("wheel");
        wheels[ROWS.length + 1] = wing(-1).getChild("wheel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Boxes below are given relative to the hitch: subtract (0, HITCH_Y, HITCH_Z) from a position on the seeder.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                // The coupler on the ball, and the tongue back to the toolbar.
                .texOffs(168, 18).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(188, 0).addBox(-1.0F, -1.0F, -16.0F, 2.0F, 2.0F, 15.0F)
                // The toolbar, 2.75 blocks across.
                .texOffs(154, 28).addBox(-22.0F, -2.0F, -22.0F, 44.0F, 3.0F, 3.0F)
                // The seed box on top of it, behind, and its lid.
                .texOffs(50, 0).addBox(-20.0F, -12.0F, -28.0F, 40.0F, 10.0F, 8.0F)
                .texOffs(50, 18).addBox(-21.0F, -13.0F, -29.0F, 42.0F, 1.0F, 10.0F)
                // The lid's latches and hinges, the feet that hold the box up, lamps, and the headstock.
                .texOffs(38, 25).addBox(-14.0F, -13.5F, -19.5F, 2.0F, 3.0F, 1.0F)
                .texOffs(38, 25).addBox(12.0F, -13.5F, -19.5F, 2.0F, 3.0F, 1.0F)
                .texOffs(248, 27).addBox(-19.0F, -9.0F, -28.5F, 3.0F, 2.0F, 1.0F)
                .texOffs(248, 27).addBox(16.0F, -9.0F, -28.5F, 3.0F, 2.0F, 1.0F)
                .texOffs(236, 20).addBox(-2.5F, -4.0F, -19.5F, 5.0F, 4.0F, 2.5F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        float brace = (float) Math.atan2(20.0, 12.0);
        frame.addOrReplaceChild("left_brace", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -1.0F, -23.0F, 2.0F, 2.0F, 23.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -8.0F, 0.0F, brace, 0.0F));
        frame.addOrReplaceChild("right_brace", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -1.0F, -23.0F, 2.0F, 2.0F, 23.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -8.0F, 0.0F, -brace, 0.0F));
        for (int i = 0; i < ROWS.length; i++) {
            float x = ROWS[i];
            // The opener's leg down from the toolbar, and its disc, a pixel into the ground when the seeder is down.
            frame.addOrReplaceChild("opener_" + i, CubeListBuilder.create()
                    .texOffs(244, 10).addBox(x - 1.0F, 1.0F, -21.0F, 2.0F, 8.0F, 2.0F)
                    // The rubber tube that the seed runs down from the box.
                    .texOffs(252, 10).addBox(x - 0.5F, -2.5F, -24.0F, 1.0F, 9.0F, 1.0F),
                    PartPose.ZERO);
            disc(frame, "disc_" + i, x, 8.5F, -21.0F);
            // The press wheel's bracket down from the seed box, and the wheel on its axle, resting on the ground.
            frame.addOrReplaceChild("bracket_" + i, CubeListBuilder.create()
                    .texOffs(238, 0).addBox(x + 1.5F, -2.0F, -27.0F, 1.0F, 9.0F, 2.0F),
                    PartPose.ZERO);
            pressWheel(frame, "wheel_" + i, x, 7.0F, -26.0F);
        }
        // The wings: a block more of toolbar each side, hinged at its ends, each with a short seed box and one more row.
        for (int side = 1; side >= -1; side -= 2) {
            float out = side * WING_SPAN; // the far end, from the hinge
            float row = side * 10.0F; // the extra row, a block out from the last one
            PartDefinition wing = frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", CubeListBuilder.create()
                    .texOffs(0, 25).addBox(Math.min(0.0F, out), -2.0F, -1.5F, WING_SPAN, 3.0F, 3.0F)
                    .texOffs(154, 18).addBox(-1.5F, -2.5F, -2.0F, 3.0F, 4.0F, 4.0F)
                    .texOffs(146, 0).addBox(Math.min(side * 1.5F, side * 14.5F), -12.0F, -7.5F, 13.0F, 10.0F, 8.0F)
                    .texOffs(188, 17).addBox(Math.min(side * 1.0F, side * 15.0F), -13.0F, -8.5F, 14.0F, 1.0F, 10.0F)
                    .texOffs(244, 10).addBox(row - 1.0F, 1.0F, -0.5F, 2.0F, 8.0F, 2.0F)
                    .texOffs(238, 0).addBox(row + 1.5F, -2.0F, -6.5F, 1.0F, 9.0F, 2.0F),
                    PartPose.offset(side * HINGE_X, 0.0F, -20.5F));
            disc(wing, "disc", row, 8.5F, -0.5F);
            pressWheel(wing, "wheel", row, 7.0F, -5.5F);
        }
        return LayerDefinition.create(mesh, 256, 64);
    }

    /** The steel disc at the foot of an opener, that cuts the furrow. */
    private static void disc(PartDefinition parent, String name, float x, float y, float z) {
        MachineWheels.at(244, 0).wheel(parent, name, 2.5F, 0.75F, 8, 0.25F, 1.0F, PartPose.offset(x, y, z));
    }

    /** The wheel that presses the soil down on the seed. */
    private static void pressWheel(PartDefinition parent, String name, float x, float y, float z) {
        MachineWheels.at(222, 0).wheel(parent, name, 3.0F, 2.5F, 10, 0.75F, 1.5F, PartPose.offset(x, y, z));
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        for (ModelPart wheel : wheels) {
            wheel.xRot = -spin; // rolling forward: the top of the wheel moves towards the tractor
        }
    }
}
