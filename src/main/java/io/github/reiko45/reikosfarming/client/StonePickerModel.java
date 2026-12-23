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
 * A stone picker: a reel of four rubber paddles three blocks wide, rolling along the ground on arms from a steel cross beam, that
 * flicks the stones up over the low front lip of an orange steel bin behind it, on two small wheels. The heap of stones in the
 * bin rises as it fills. With a Wing Kit a block more of reel hinges out each side, and folds up when it's raised. See
 * {@link AttachmentModel} for how it's placed and raised.
 */
public class StonePickerModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("stone_picker"), "main");

    private final ModelPart reel;
    private final ModelPart leftWingReel;
    private final ModelPart rightWingReel;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;
    private final ModelPart heap;

    public StonePickerModel(ModelPart root) {
        super(root);
        ModelPart frame = frame();
        this.reel = frame.getChild("reel");
        this.leftWingReel = wing(1).getChild("reel");
        this.rightWingReel = wing(-1).getChild("reel");
        this.leftWheel = frame.getChild("left_wheel");
        this.rightWheel = frame.getChild("right_wheel");
        this.heap = frame.getChild("heap");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Everything hangs off the hitch, so tipping the frame keeps it on the ball. Boxes below are given relative to it:
        // subtract (0, HITCH_Y, HITCH_Z) from a position on the picker.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                .texOffs(112, 43).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)  // the coupler on the ball
                .texOffs(30, 51).addBox(-1.0F, -1.0F, -12.0F, 2.0F, 2.0F, 10.0F)  // the drawbar
                .texOffs(18, 88).addBox(-22.0F, -2.0F, -14.0F, 44.0F, 2.0F, 2.0F)  // the cross beam the reel hangs from
                .texOffs(108, 32).addBox(21.0F, -1.0F, -18.0F, 1.0F, 7.0F, 4.0F)  // the reel's left arm
                .texOffs(108, 32).addBox(-22.0F, -1.0F, -18.0F, 1.0F, 7.0F, 4.0F)  // and its right arm
                .texOffs(0, 36).addBox(-20.0F, 8.0F, -34.0F, 40.0F, 1.0F, 14.0F)  // the bin's floor
                .texOffs(0, 83).addBox(-20.0F, 4.0F, -21.0F, 40.0F, 4.0F, 1.0F)  // its low front lip
                .texOffs(30, 63).addBox(-20.0F, -1.0F, -35.0F, 40.0F, 9.0F, 1.0F)  // its back
                .texOffs(0, 0).addBox(19.0F, -1.0F, -34.0F, 1.0F, 9.0F, 13.0F)  // its left side
                .texOffs(0, 0).addBox(-20.0F, -1.0F, -34.0F, 1.0F, 9.0F, 13.0F)  // its right side
                .texOffs(36, 96).addBox(-20.5F, -1.5F, -35.5F, 41.0F, 1.0F, 1.75F)  // the rim round the bin
                .texOffs(0, 51).addBox(19.25F, -1.5F, -34.0F, 1.25F, 1.0F, 13.5F)
                .texOffs(0, 51).addBox(-20.5F, -1.5F, -34.0F, 1.25F, 1.0F, 13.5F)
                .texOffs(122, 20).addBox(-12.0F, 0.0F, -35.5F, 2.0F, 8.5F, 0.5F)  // posts behind it, lamps, and the reel's motor
                .texOffs(122, 20).addBox(10.0F, 0.0F, -35.5F, 2.0F, 8.5F, 0.5F)
                .texOffs(36, 99).addBox(-18.0F, 1.0F, -35.5F, 3.0F, 2.0F, 0.5F)
                .texOffs(36, 99).addBox(15.0F, 1.0F, -35.5F, 3.0F, 2.0F, 0.5F)
                .texOffs(112, 50).addBox(22.0F, 1.5F, -17.5F, 1.5F, 4.0F, 3.0F)
                .texOffs(0, 88).addBox(-3.0F, -3.0F, -14.5F, 6.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, -10.0F, 20.0F));
        // The reel turns on the arms' ends, five pixels up, so its paddles brush the ground.
        frame.addOrReplaceChild("reel", CubeListBuilder.create()
                .texOffs(18, 92).addBox(-21.75F, -1.0F, -1.0F, 43.5F, 2.0F, 2.0F)  // its shaft
                .texOffs(0, 78).addBox(-21.0F, -5.0F, -0.5F, 42.0F, 4.0F, 1.0F)  // its four paddles
                .texOffs(0, 78).addBox(-21.0F, 1.0F, -0.5F, 42.0F, 4.0F, 1.0F)
                .texOffs(0, 73).addBox(-21.0F, -0.5F, 1.0F, 42.0F, 1.0F, 4.0F)
                .texOffs(0, 73).addBox(-21.0F, -0.5F, -5.0F, 42.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, 5.0F, -16.0F));
        // The heap of stones on the bin's floor: drawn as tall as the bin is full.
        frame.addOrReplaceChild("heap", CubeListBuilder.create()
                .texOffs(28, 0).addBox(-19.0F, -8.0F, -6.0F, 38.0F, 8.0F, 12.0F),
                PartPose.offset(0.0F, 8.0F, -27.5F));
        MachineWheels.at(28, 20).wheel(frame, "left_wheel", 4.0F, 2.0F, 10, 0.75F, 1.5F, PartPose.offset(21.5F, 6.0F, -28.0F));
        MachineWheels.at(28, 20).wheel(frame, "right_wheel", 4.0F, 2.0F, 10, 0.75F, 1.5F, PartPose.offset(-21.5F, 6.0F, -28.0F));
        // The wings: a block more of reel each side, on an arm of its own, hinged at the ends of the cross beam.
        PartDefinition leftWing = frame.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(108, 32).addBox(15.0F, -2.0F, -2.0F, 1.0F, 7.0F, 4.0F)  // its arm
                .texOffs(108, 20).addBox(16.0F, 0.0F, -3.0F, 1.0F, 6.0F, 6.0F),  // its end plate
                PartPose.offset(22.0F, 0.0F, -16.0F));
        leftWing.addOrReplaceChild("reel", wingReel(0.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition rightWing = frame.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(108, 32).addBox(-16.0F, -2.0F, -2.0F, 1.0F, 7.0F, 4.0F)
                .texOffs(108, 20).addBox(-17.0F, 0.0F, -3.0F, 1.0F, 6.0F, 6.0F),
                PartPose.offset(-22.0F, 0.0F, -16.0F));
        rightWing.addOrReplaceChild("reel", wingReel(-16.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A wing's length of reel, starting {@code x} pixels from its hinge. */
    private static CubeListBuilder wingReel(float x) {
        return CubeListBuilder.create()
                .texOffs(0, 96).addBox(x, -1.0F, -1.0F, 16.0F, 2.0F, 2.0F)
                .texOffs(82, 83).addBox(x + 0.5F, -5.0F, -0.5F, 15.0F, 4.0F, 1.0F)
                .texOffs(82, 83).addBox(x + 0.5F, 1.0F, -0.5F, 15.0F, 4.0F, 1.0F)
                .texOffs(86, 78).addBox(x + 0.5F, -0.5F, 1.0F, 15.0F, 1.0F, 4.0F)
                .texOffs(86, 78).addBox(x + 0.5F, -0.5F, -5.0F, 15.0F, 1.0F, 4.0F);
    }

    /** Shows the heap of stones in the bin as full as {@code fill} (0 to 1). */
    public void fillBin(float fill) {
        heap.visible = fill > 0.0F;
        heap.yScale = Math.max(0.05F, Math.min(1.0F, fill));
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        // The reel rolls forward over the ground; the wheels turn the same way, a little slower being bigger.
        reel.xRot = -spin;
        leftWingReel.xRot = -spin;
        rightWingReel.xRot = -spin;
        leftWheel.xRot = -spin * 5.0F / 4.0F;
        rightWheel.xRot = -spin * 5.0F / 4.0F;
    }
}
