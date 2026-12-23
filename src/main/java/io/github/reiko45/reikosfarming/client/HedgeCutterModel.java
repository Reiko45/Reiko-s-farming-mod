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
 * A hedge cutter: an orange headstock on the drawbar with its oil tank, a slewing post on top, and a boom that reaches up and out
 * to the side, with a short dipper hanging a flail head beside the tractor. The head is an upright hood open on the hedge's side,
 * with a rotor of steel flails spinning in it; a Wing Kit bolts a second head on its far side. Raised, the arm folds up and the
 * head hangs upright high beside the tractor; right-clicked, the arm slews round behind to the tractor's other side. See
 * {@link AttachmentModel} for how it's placed and raised.
 */
public class HedgeCutterModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("hedge_cutter"), "main");
    /** How far the arm folds up when it's raised. */
    private static final float FOLD = 70.0F * Mth.DEG_TO_RAD;

    private final ModelPart slew;
    private final ModelPart arm;
    private final ModelPart head;
    private final ModelPart rotor;
    private final ModelPart secondHead;
    private final ModelPart secondRotor;

    public HedgeCutterModel(ModelPart root) {
        super(root);
        this.slew = frame().getChild("slew");
        this.arm = slew.getChild("arm");
        this.head = arm.getChild("head");
        this.rotor = head.getChild("rotor");
        this.secondHead = head.getChild("second_head");
        this.secondRotor = secondHead.getChild("rotor");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Everything hangs off the hitch, so tipping the frame keeps it on the ball. Boxes below are given relative to it:
        // subtract (0, HITCH_Y, HITCH_Z) from a position on the cutter.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                .texOffs(30, 43).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)  // the coupler on the ball
                .texOffs(98, 37).addBox(-1.0F, -1.0F, -12.0F, 2.0F, 2.0F, 10.0F)  // the drawbar
                .texOffs(54, 0).addBox(-8.0F, -6.0F, -24.0F, 16.0F, 12.0F, 12.0F)  // the headstock
                .texOffs(54, 38).addBox(-6.0F, -12.0F, -24.0F, 12.0F, 6.0F, 8.0F)  // its oil tank
                .texOffs(110, 0).addBox(-2.0F, -22.0F, -16.0F, 4.0F, 16.0F, 4.0F)  // the slewing post
                .texOffs(109, 54).addBox(-4.5F, -13.0F, -21.5F, 3.0F, 1.0F, 3.0F)  // the tank's cap
                .texOffs(94, 49).addBox(3.0F, -7.5F, -14.5F, 4.0F, 3.5F, 3.5F)  // the valves
                .texOffs(110, 20).addBox(-9.0F, -4.0F, -22.0F, 1.0F, 8.0F, 8.0F)  // doors in its sides
                .texOffs(110, 20).addBox(8.0F, -4.0F, -22.0F, 1.0F, 8.0F, 8.0F)
                .texOffs(100, 56).addBox(-7.0F, 3.0F, -24.5F, 3.0F, 2.0F, 1.0F)  // lamps
                .texOffs(100, 56).addBox(4.0F, 3.0F, -24.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The wings AttachmentModel looks for: a Wing Kit's second head goes on the end of the arm instead (see second_head).
        frame.addOrReplaceChild("left_wing", CubeListBuilder.create(), PartPose.ZERO);
        frame.addOrReplaceChild("right_wing", CubeListBuilder.create(), PartPose.ZERO);

        // The arm turns on top of the post: round it to the side it works (slew), and up to fold away (arm).
        PartDefinition slew = frame.addOrReplaceChild("slew", CubeListBuilder.create(), PartPose.offset(0.0F, -20.0F, -14.0F));
        PartDefinition arm = slew.addOrReplaceChild("arm", CubeListBuilder.create()
                .texOffs(98, 24).addBox(38.5F, -25.0F, -1.5F, 3.0F, 10.0F, 3.0F),  // the dipper down to the head
                PartPose.ZERO);
        // The boom, up and out to the elbow 40 pixels out and 24 up, and the ram that lifts it.
        arm.addOrReplaceChild("boom", CubeListBuilder.create()
                .texOffs(0, 56).addBox(-1.0F, -1.5F, -1.5F, 47.0F, 3.0F, 3.0F)
                .texOffs(0, 66).addBox(3.0F, -0.5F, -2.5F, 41.0F, 1.0F, 1.0F),  // its hoses
                PartPose.rotation(0.0F, 0.0F, (float) Math.atan2(-24.0, 40.0)));
        arm.addOrReplaceChild("ram", CubeListBuilder.create()
                .texOffs(0, 62).addBox(0.0F, -1.0F, -1.0F, 24.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 10.0F, 2.5F, 0.0F, 0.0F, (float) Math.atan2(-22.0, 20.0)));

        // The flail head, upright beside the tractor, its middle 40 pixels out and 25 up: a hood round the back (towards the
        // tractor), top, bottom, front and rear of the rotor, open on the hedge's side.
        PartDefinition head = arm.addOrReplaceChild("head", hood(true), PartPose.offset(40.0F, 5.0F, 0.0F));
        head.addOrReplaceChild("rotor", rotor(), PartPose.offset(1.5F, 0.0F, 0.0F));
        PartDefinition second = head.addOrReplaceChild("second_head", hood(false), PartPose.offset(14.0F, 0.0F, 0.0F));
        second.addOrReplaceChild("rotor", rotor(), PartPose.offset(1.5F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A head's hood: its top and bottom caps and its front and rear plates, and the back plate if {@code back}. */
    private static CubeListBuilder hood(boolean back) {
        CubeListBuilder hood = CubeListBuilder.create()
                .texOffs(54, 24).addBox(-6.0F, -23.0F, -6.0F, 10.0F, 2.0F, 12.0F)
                .texOffs(54, 24).addBox(-6.0F, 21.0F, -6.0F, 10.0F, 2.0F, 12.0F)
                .texOffs(30, 0).addBox(-3.0F, -21.0F, -6.0F, 5.0F, 42.0F, 1.0F)
                .texOffs(30, 0).addBox(-3.0F, -21.0F, 5.0F, 5.0F, 42.0F, 1.0F);
        if (back) {
            hood.texOffs(0, 0).addBox(-6.0F, -21.0F, -6.0F, 3.0F, 42.0F, 12.0F);
        }
        return hood;
    }

    /** A rotor: an upright shaft with rows of flails sticking out four ways, staggered. */
    private static CubeListBuilder rotor() {
        CubeListBuilder rotor = CubeListBuilder.create().texOffs(42, 0).addBox(-1.5F, -20.0F, -1.5F, 3.0F, 40.0F, 3.0F);
        for (int row = 0; row < 5; row++) {
            float y = -18.0F + row * 8.0F;
            rotor.texOffs(108, 58).addBox(1.5F, y, -0.5F, 3.0F, 2.0F, 1.0F)
                    .texOffs(108, 58).addBox(-4.5F, y, -0.5F, 3.0F, 2.0F, 1.0F)
                    .texOffs(109, 49).addBox(-0.5F, y + 4.0F, 1.5F, 1.0F, 2.0F, 3.0F)
                    .texOffs(109, 49).addBox(-0.5F, y + 4.0F, -4.5F, 1.0F, 2.0F, 3.0F);
        }
        return rotor;
    }

    /**
     * Poses the arm: {@code side} from -1 (out to the tractor's right) to 1 (its left), slewing round behind between; and the
     * flails turned {@code rotor} radians.
     */
    public void pose(float side, float rotor) {
        slew.yRot = (side + 1.0F) * 0.5F * Mth.PI;
        this.rotor.yRot = rotor;
        secondRotor.yRot = rotor + 0.6F;
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        // Raised, the arm folds up and the head hangs upright from it, high beside the tractor.
        arm.zRot = -FOLD * lift;
        head.zRot = FOLD * lift;
        secondHead.visible = wings;
    }
}
