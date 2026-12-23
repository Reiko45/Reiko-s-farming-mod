package io.github.reiko45.reikosfarming.client;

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
 * A disc mower: a red hood five blocks wide with a rubber curtain hanging off its front and back, over a steel cutter bar of
 * six oval knife discs that the tractor's power take-off spins through a gearbox on top, and two small wheels behind. With a
 * Wing Kit, a block more of hood, cutter bar and a disc hinges out each side, and folds up when it's raised. See
 * {@link AttachmentModel} for how it's placed and raised.
 */
public class MowerModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mower"), "main");

    private final ModelPart[] discs;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;
    private final ModelPart leftEnd;
    private final ModelPart rightEnd;

    public MowerModel(ModelPart root) {
        super(root);
        ModelPart frame = frame();
        this.discs = new ModelPart[] {wing(-1).getChild("disc"), frame.getChild("disc_0"), frame.getChild("disc_1"),
                frame.getChild("disc_2"), frame.getChild("disc_3"), frame.getChild("disc_4"), frame.getChild("disc_5"),
                wing(1).getChild("disc")};
        this.leftWheel = frame.getChild("left_wheel");
        this.rightWheel = frame.getChild("right_wheel");
        this.leftEnd = frame.getChild("left_end");
        this.rightEnd = frame.getChild("right_end");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Everything hangs off the hitch, so tipping the frame keeps it on the ball. Boxes below are given relative to it:
        // subtract (0, HITCH_Y, HITCH_Z) from a position on the mower.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                .texOffs(236, 30).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)  // the coupler on the ball
                .texOffs(98, 17).addBox(-1.0F, -1.0F, -16.0F, 2.0F, 2.0F, 14.0F)  // the drawbar back to the gearbox
                .texOffs(226, 16).addBox(2.0F, 0.0F, -14.0F, 2.0F, 2.0F, 12.0F)  // the power take-off shaft in its yellow guard
                .texOffs(130, 17).addBox(-4.0F, -4.0F, -20.0F, 8.0F, 6.0F, 6.0F)  // the gearbox on top of the hood
                .texOffs(34, 0).addBox(-40.0F, 2.0F, -26.0F, 80.0F, 1.0F, 16.0F)  // the hood's top
                .texOffs(0, 43).addBox(-40.0F, 3.0F, -11.0F, 80.0F, 4.0F, 1.0F)  // the hood's front
                .texOffs(0, 43).addBox(-40.0F, 3.0F, -26.0F, 80.0F, 4.0F, 1.0F)  // the hood's back
                .texOffs(0, 48).addBox(-40.0F, 7.0F, -11.0F, 80.0F, 2.0F, 1.0F)  // the rubber curtain hanging off the front
                .texOffs(0, 48).addBox(-40.0F, 7.0F, -26.0F, 80.0F, 2.0F, 1.0F)  // and off the back
                .texOffs(0, 34).addBox(-40.0F, 8.0F, -21.0F, 80.0F, 1.0F, 8.0F)  // the cutter bar the discs turn on
                .texOffs(194, 26).addBox(38.0F, 2.0F, -31.0F, 1.0F, 2.0F, 6.0F)  // the left wheel's arm
                .texOffs(210, 37).addBox(38.0F, 4.0F, -31.0F, 1.0F, 3.0F, 2.0F)
                .texOffs(194, 26).addBox(-39.0F, 2.0F, -31.0F, 1.0F, 2.0F, 6.0F)  // the right wheel's arm
                .texOffs(210, 37).addBox(-39.0F, 4.0F, -31.0F, 1.0F, 3.0F, 2.0F)
                .texOffs(176, 42).addBox(-36.0F, 1.0F, -19.0F, 32.0F, 1.0F, 2.0F)  // a stiffener along the hood, either side of the gearbox
                .texOffs(176, 42).addBox(4.0F, 1.0F, -19.0F, 32.0F, 1.0F, 2.0F)
                .texOffs(176, 26).addBox(-1.5F, 0.0F, -26.0F, 3.0F, 2.0F, 6.0F)  // the headstock's foot
                .texOffs(244, 37).addBox(-32.0F, 3.5F, -26.5F, 4.0F, 2.0F, 1.0F)  // lamps
                .texOffs(244, 37).addBox(28.0F, 3.5F, -26.5F, 4.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -10.0F, 20.0F));
        frame.addOrReplaceChild("left_end", CubeListBuilder.create()
                .texOffs(0, 0).addBox(40.0F, 2.0F, -26.0F, 1.0F, 7.0F, 16.0F),  // the hood's end plate
                PartPose.offset(0.0F, 0.0F, 0.0F));
        frame.addOrReplaceChild("right_end", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-41.0F, 2.0F, -26.0F, 1.0F, 7.0F, 16.0F),  // the hood's end plate
                PartPose.offset(0.0F, 0.0F, 0.0F));
        frame.addOrReplaceChild("disc_0", CubeListBuilder.create()
                .texOffs(208, 30).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F)  // a knife disc
                .texOffs(196, 45).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 1.0F, 1.0F)  // its two knives
                .texOffs(216, 37).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F),  // its cap
                PartPose.offset(-32.5F, 7.5F, -17.0F));
        frame.addOrReplaceChild("disc_1", CubeListBuilder.create()
                .texOffs(208, 30).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F)  // a knife disc
                .texOffs(196, 45).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 1.0F, 1.0F)  // its two knives
                .texOffs(216, 37).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F),  // its cap
                PartPose.offset(-19.5F, 7.5F, -17.0F));
        frame.addOrReplaceChild("disc_2", CubeListBuilder.create()
                .texOffs(208, 30).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F)  // a knife disc
                .texOffs(196, 45).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 1.0F, 1.0F)  // its two knives
                .texOffs(216, 37).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F),  // its cap
                PartPose.offset(-6.5F, 7.5F, -17.0F));
        frame.addOrReplaceChild("disc_3", CubeListBuilder.create()
                .texOffs(208, 30).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F)  // a knife disc
                .texOffs(196, 45).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 1.0F, 1.0F)  // its two knives
                .texOffs(216, 37).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F),  // its cap
                PartPose.offset(6.5F, 7.5F, -17.0F));
        frame.addOrReplaceChild("disc_4", CubeListBuilder.create()
                .texOffs(208, 30).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F)  // a knife disc
                .texOffs(196, 45).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 1.0F, 1.0F)  // its two knives
                .texOffs(216, 37).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F),  // its cap
                PartPose.offset(19.5F, 7.5F, -17.0F));
        frame.addOrReplaceChild("disc_5", CubeListBuilder.create()
                .texOffs(208, 30).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F)  // a knife disc
                .texOffs(196, 45).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 1.0F, 1.0F)  // its two knives
                .texOffs(216, 37).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F),  // its cap
                PartPose.offset(32.5F, 7.5F, -17.0F));
        MachineWheels.at(226, 0).wheel(frame, "left_wheel", 4.0F, 2.0F, 10, 1.0F, 1.5F, PartPose.offset(37.0F, 6.0F, -30.0F));
        MachineWheels.at(226, 0).wheel(frame, "right_wheel", 4.0F, 2.0F, 10, 1.0F, 1.5F, PartPose.offset(-37.0F, 6.0F, -30.0F));
        PartDefinition frameLeftWing = frame.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(34, 17).addBox(0.0F, 0.0F, -8.0F, 16.0F, 1.0F, 16.0F)  // the wing's hood
                .texOffs(176, 37).addBox(0.0F, 1.0F, 7.0F, 16.0F, 4.0F, 1.0F)
                .texOffs(176, 37).addBox(0.0F, 1.0F, -8.0F, 16.0F, 4.0F, 1.0F)
                .texOffs(162, 45).addBox(0.0F, 5.0F, 7.0F, 16.0F, 2.0F, 1.0F)
                .texOffs(162, 45).addBox(0.0F, 5.0F, -8.0F, 16.0F, 2.0F, 1.0F)
                .texOffs(176, 17).addBox(0.0F, 6.0F, -3.0F, 16.0F, 1.0F, 8.0F)  // its cutter bar
                .texOffs(0, 0).addBox(16.0F, 0.0F, -8.0F, 1.0F, 7.0F, 16.0F),  // its end plate
                PartPose.offset(40.0F, 2.0F, -18.0F));
        frameLeftWing.addOrReplaceChild("disc", CubeListBuilder.create()
                .texOffs(208, 30).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F)
                .texOffs(196, 45).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 1.0F, 1.0F)
                .texOffs(216, 37).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F),
                PartPose.offset(8.0F, 5.5F, 1.0F));
        PartDefinition frameRightWing = frame.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(34, 17).addBox(-16.0F, 0.0F, -8.0F, 16.0F, 1.0F, 16.0F)  // the wing's hood
                .texOffs(176, 37).addBox(-16.0F, 1.0F, 7.0F, 16.0F, 4.0F, 1.0F)
                .texOffs(176, 37).addBox(-16.0F, 1.0F, -8.0F, 16.0F, 4.0F, 1.0F)
                .texOffs(162, 45).addBox(-16.0F, 5.0F, 7.0F, 16.0F, 2.0F, 1.0F)
                .texOffs(162, 45).addBox(-16.0F, 5.0F, -8.0F, 16.0F, 2.0F, 1.0F)
                .texOffs(176, 17).addBox(-16.0F, 6.0F, -3.0F, 16.0F, 1.0F, 8.0F)  // its cutter bar
                .texOffs(0, 0).addBox(-17.0F, 0.0F, -8.0F, 1.0F, 7.0F, 16.0F),  // its end plate
                PartPose.offset(-40.0F, 2.0F, -18.0F));
        frameRightWing.addOrReplaceChild("disc", CubeListBuilder.create()
                .texOffs(208, 30).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F)
                .texOffs(196, 45).addBox(-5.0F, -0.25F, -0.5F, 10.0F, 1.0F, 1.0F)
                .texOffs(216, 37).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F),
                PartPose.offset(-8.0F, 5.5F, 1.0F));
        return LayerDefinition.create(mesh, 256, 64);
    }

    /**
     * Turns the discs {@code angle} radians round. Each turns the other way from the next, a quarter turn out of step, so
     * their knives pass between each other and throw the grass in towards the middle of each pair.
     */
    public void turnDiscs(float angle) {
        for (int i = 0; i < discs.length; i++) {
            discs[i].yRot = i % 2 == 0 ? angle : -angle + Mth.HALF_PI;
        }
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        leftWheel.xRot = -spin;
        rightWheel.xRot = -spin;
        // With wings on, the hood carries on out past where its ends would be.
        leftEnd.visible = !wings;
        rightEnd.visible = !wings;
    }
}
