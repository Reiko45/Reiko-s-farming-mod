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
 * A rotary tedder: a green toolbar five blocks wide with four rotors hanging from it, each a gearbox on a post over a little
 * wheel, with six arms of paired spring tines that the tractor's power take-off spins round. An orange windrow board hangs
 * behind the middle when it's raking, and folds back out of the way when it's tedding. With a Wing Kit, a rotor more hinges out
 * each side, and folds up when it's raised. See {@link AttachmentModel} for how it's placed and raised.
 */
public class TedderModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("tedder"), "main");

    /** Where the rotors hang along the toolbar, in pixels from the middle. */
    private static final float[] ROTORS = {-30.0F, -10.0F, 10.0F, 30.0F};
    /** How far a wing's rotor is out from the wing's hinge. */
    private static final float WING_ROTOR = 10.0F;

    /** The rotors' tines, from the right-hand wing's to the left-hand wing's, and their wheels. */
    private final ModelPart[] tines;
    private final ModelPart[] wheels;
    private final ModelPart board;

    public TedderModel(ModelPart root) {
        super(root);
        ModelPart frame = frame();
        ModelPart[] rotors = {wing(-1).getChild("rotor"), frame.getChild("rotor_0"), frame.getChild("rotor_1"), frame.getChild("rotor_2"),
                frame.getChild("rotor_3"), wing(1).getChild("rotor")};
        this.tines = new ModelPart[rotors.length];
        this.wheels = new ModelPart[rotors.length];
        for (int i = 0; i < rotors.length; i++) {
            tines[i] = rotors[i].getChild("tines");
            wheels[i] = rotors[i].getChild("wheel");
        }
        this.board = frame.getChild("board");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Everything hangs off the hitch, so tipping the frame keeps it on the ball. Boxes below are given relative to it:
        // subtract (0, HITCH_Y, HITCH_Z) from a position on the tedder.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                .texOffs(202, 0).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)  // the coupler on the ball
                .texOffs(0, 0).addBox(-1.0F, -1.0F, -17.0F, 2.0F, 2.0F, 15.0F)  // the drawbar
                .texOffs(123, 0).addBox(-2.0F, -3.75F, -21.25F, 4.0F, 4.75F, 4.5F)  // the headstock up to the toolbar
                .texOffs(34, 0).addBox(2.0F, 0.0F, -16.0F, 2.0F, 2.0F, 14.0F)  // the power take-off shaft in its yellow guard
                .texOffs(81, 11).addBox(-40.0F, -4.0F, -21.0F, 80.0F, 2.0F, 2.0F)  // the toolbar the rotors hang from
                .texOffs(182, 0).addBox(-3.0F, -7.0F, -22.0F, 6.0F, 3.0F, 4.0F)  // the main gearbox on top
                .texOffs(222, 0).addBox(-9.0F, -3.0F, -26.0F, 1.0F, 1.0F, 5.0F)  // the windrow board's arms
                .texOffs(222, 0).addBox(8.0F, -3.0F, -26.0F, 1.0F, 1.0F, 5.0F)
                .texOffs(102, 15).addBox(-2.0F, -8.0F, -21.0F, 4.0F, 1.0F, 2.0F)  // the gearbox's cap, and lamps on the toolbar's ends
                .texOffs(245, 0).addBox(-39.0F, -5.0F, -21.5F, 3.0F, 2.0F, 1.0F)
                .texOffs(245, 0).addBox(36.0F, -5.0F, -21.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The windrow board, hinged on the ends of its arms behind the toolbar.
        frame.addOrReplaceChild("board", CubeListBuilder.create()
                .texOffs(81, 0).addBox(-10.0F, 0.0F, -1.0F, 20.0F, 10.0F, 1.0F),
                PartPose.offset(0.0F, -2.5F, -26.0F));
        for (int i = 0; i < ROTORS.length; i++) {
            rotor(frame, "rotor_" + i, ROTORS[i], -2.0F, -20.0F);
        }
        // The wings: a length more of toolbar each side, hinged at the toolbar's ends, each with a rotor of its own.
        for (int side = 1; side >= -1; side -= 2) {
            PartDefinition wing = frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", CubeListBuilder.create()
                    .texOffs(66, 15).addBox(side > 0 ? 0.0F : -16.0F, -1.0F, -1.0F, 16.0F, 2.0F, 2.0F)
                    .texOffs(170, 0).addBox(-1.0F, -2.0F, -2.0F, 2.0F, 4.0F, 4.0F),  // the hinge
                    PartPose.offset(side * 40.0F, -3.0F, -20.0F));
            rotor(wing, "rotor", side * WING_ROTOR, 1.0F, 0.0F);
        }
        return LayerDefinition.create(mesh, 256, 32);
    }

    /**
     * A rotor hung at {@code (x, y, z)} on {@code parent}: a gearbox on a post down to its wheel, and six arms of tines round
     * the post, a sixth of a turn apart.
     */
    private static void rotor(PartDefinition parent, String name, float x, float y, float z) {
        PartDefinition rotor = parent.addOrReplaceChild(name, CubeListBuilder.create()
                .texOffs(158, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F),
                PartPose.offset(x, y, z));
        PartDefinition tines = rotor.addOrReplaceChild("tines", CubeListBuilder.create(), PartPose.offset(0.0F, 5.0F, 0.0F));
        for (int arm = 0; arm < 6; arm++) {
            // An arm out from the post, with a pair of spring tines down off its end.
            tines.addOrReplaceChild("arm_" + arm, CubeListBuilder.create()
                    .texOffs(140, 0).addBox(-0.5F, -0.5F, 1.0F, 1.0F, 1.0F, 8.0F)
                    .texOffs(218, 0).addBox(-1.5F, 0.5F, 8.0F, 1.0F, 6.0F, 1.0F)
                    .texOffs(218, 0).addBox(0.5F, 0.5F, 8.0F, 1.0F, 6.0F, 1.0F),
                    PartPose.rotation(0.0F, arm * Mth.PI / 3.0F, 0.0F));
        }
        // The hoop that ties the arms together, in six lengths, and the wheel in its fork.
        for (int arm = 0; arm < 6; arm++) {
            tines.addOrReplaceChild("hoop_" + arm, CubeListBuilder.create()
                    .texOffs(126, 15).addBox(-3.25F, -0.75F, 5.0F, 6.5F, 0.5F, 0.5F),
                    PartPose.rotation(0.0F, (arm + 0.5F) * Mth.PI / 3.0F, 0.0F));
        }
        rotor.addOrReplaceChild("fork", CubeListBuilder.create()
                .texOffs(114, 15).addBox(-2.0F, 5.5F, -1.0F, 4.0F, 0.75F, 2.0F)
                .texOffs(234, 0).addBox(-2.0F, 6.0F, -1.0F, 0.5F, 3.5F, 2.0F)
                .texOffs(234, 0).addBox(1.5F, 6.0F, -1.0F, 0.5F, 3.5F, 2.0F),
                PartPose.ZERO);
        MachineWheels.at(66, 0).wheel(rotor, "wheel", 3.0F, 2.0F, 10, 0.75F, 1.0F, PartPose.offset(0.0F, 9.0F, 0.0F));
    }

    /** Turns the rotors {@code angle} radians round, each the other way from the next, so each pair throws the hay between them. */
    public void turnRotors(float angle) {
        for (int i = 0; i < tines.length; i++) {
            tines[i].yRot = i % 2 == 0 ? angle : -angle + Mth.PI / 6.0F;
        }
    }

    /** Lowers the windrow board {@code down} (0 folded back out of the way, 1 hanging down to lay a windrow). */
    public void lowerBoard(float down) {
        board.xRot = -Mth.HALF_PI * (1.0F - down);
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        for (ModelPart wheel : wheels) {
            wheel.xRot = -spin;
        }
    }
}
