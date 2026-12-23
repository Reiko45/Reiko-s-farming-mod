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
 * A hay baler: a pick-up reel three blocks wide (five with its wings) under a hood, with rows of spring tines that turn
 * as it goes and lift the cut grass up into a throat, and behind it a long bale chamber on two wheels, with a flywheel
 * on its side. Finished bales come out onto a chute at the back, and up to two more ride on top of the chamber. A beam
 * across the front carries it on a short tongue from the tow ball. See {@link AttachmentModel} for how it's placed and
 * raised.
 */
public class BalerModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("baler"), "main");
    /** How many bales it can show: one on the chute and two on top of the chamber. */
    public static final int SHOWN_BALES = 3;
    private static final int BARS = 4;
    /** How fast its wheels turn against the reel: the reel's tines reach 4 pixels out, the same as the wheels' radius. */
    private static final float WHEEL_SPIN = 1.0F;

    private final ModelPart reel;
    private final ModelPart leftReel;
    private final ModelPart rightReel;
    private final ModelPart sidePlates;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;
    private final ModelPart flywheel;
    private final ModelPart[] bales = new ModelPart[SHOWN_BALES];

    public BalerModel(ModelPart root) {
        super(root);
        this.reel = frame().getChild("reel");
        this.leftReel = wing(1).getChild("reel");
        this.rightReel = wing(-1).getChild("reel");
        this.sidePlates = frame().getChild("side_plates");
        this.leftWheel = frame().getChild("left_wheel");
        this.rightWheel = frame().getChild("right_wheel");
        this.flywheel = frame().getChild("flywheel");
        for (int i = 0; i < SHOWN_BALES; i++) {
            bales[i] = frame().getChild("bale_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Boxes below are given relative to the hitch: subtract (0, HITCH_Y, HITCH_Z) from a position on the baler.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                // The coupler on the ball, the tongue, and the beam across the front of the pick-up.
                .texOffs(21, 93).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(54, 81).addBox(-1.0F, -1.1F, -12.0F, 2.0F, 2.0F, 10.0F)
                .texOffs(21, 100).addBox(-23.0F, -2.0F, -11.0F, 46.0F, 3.0F, 3.0F)
                // The hood over the reel, and the throat behind it that leads up into the chamber.
                .texOffs(0, 69).addBox(-22.0F, 0.0F, -22.0F, 44.0F, 1.0F, 11.0F)
                .texOffs(76, 56).addBox(-10.0F, 0.0F, -27.0F, 20.0F, 8.0F, 5.0F)
                // The bale chamber, up off the ground on its wheels, and the axle under it.
                .texOffs(0, 0).addBox(-7.0F, -4.0F, -46.0F, 14.0F, 11.0F, 19.0F)
                .texOffs(86, 110).addBox(-9.0F, 5.5F, -36.5F, 18.0F, 1.0F, 1.0F)
                // Shields bolted on over its sides, and the box the balls of twine are kept in.
                .texOffs(107, 16).addBox(6.5F, -2.0F, -45.0F, 1.0F, 7.0F, 9.0F)
                .texOffs(66, 0).addBox(-7.5F, -2.0F, -45.0F, 1.0F, 7.0F, 15.0F)
                .texOffs(0, 93).addBox(-10.0F, -3.0F, -27.0F, 6.0F, 3.0F, 4.5F)
                // The gearbox behind the hitch, and the shaft that drives it.
                .texOffs(78, 81).addBox(-2.5F, -4.0F, -27.0F, 5.0F, 4.5F, 5.0F)
                .texOffs(76, 42).addBox(-1.0F, -3.0F, -22.0F, 2.0F, 2.0F, 12.0F)
                // Rails along the top that the bales ride on, and lamps at the back.
                .texOffs(66, 22).addBox(-6.0F, -4.5F, -46.0F, 1.5F, 0.5F, 19.0F)
                .texOffs(66, 22).addBox(4.5F, -4.5F, -46.0F, 1.5F, 0.5F, 19.0F)
                .texOffs(74, 110).addBox(-6.75F, 3.5F, -46.5F, 2.0F, 2.0F, 1.0F)
                .texOffs(74, 110).addBox(4.75F, 3.5F, -46.5F, 2.0F, 2.0F, 1.0F)
                // The chute the bales slide out onto, at the back.
                .texOffs(78, 91).addBox(-6.0F, 6.0F, -54.0F, 12.0F, 1.0F, 8.0F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The plates closing the ends of the pick-up. With wings on, the wings' own plates close the ends instead.
        frame.addOrReplaceChild("side_plates", CubeListBuilder.create()
                .texOffs(0, 30).addBox(22.0F, 0.0F, -22.0F, 1.0F, 8.0F, 11.0F)
                .texOffs(0, 30).addBox(-23.0F, 0.0F, -22.0F, 1.0F, 8.0F, 11.0F),
                PartPose.ZERO);
        // The reel turns on an axle under the hood, its tines just clear of the ground.
        reel(frame.addOrReplaceChild("reel", CubeListBuilder.create()
                .texOffs(38, 106).addBox(-21.0F, -1.0F, -1.0F, 42.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 5.5F, -17.0F)), -21.0F, 42.0F);
        // The wheels either side of the chamber, and the flywheel that drives the plunger.
        for (int side = 1; side >= -1; side -= 2) {
            MachineWheels.at(107, 0).wheel(frame, side > 0 ? "left_wheel" : "right_wheel", 4.0F, 3.0F, 10, 1.0F, 2.0F, PartPose.offset(side * 10.5F, 6.0F, -36.0F));
        }
        MachineWheels.at(24, 30).wheel(frame, "flywheel", 4.0F, 1.5F, 12, 1.0F, 1.5F, PartPose.offset(9.0F, -1.0F, -31.0F));
        // The bales: one sliding out onto the chute, and two riding on top of the chamber.
        float[][] bales = {{0.0F, -55.0F}, {-10.0F, -45.0F}, {-10.0F, -36.0F}};
        for (int i = 0; i < SHOWN_BALES; i++) {
            frame.addOrReplaceChild("bale_" + i, CubeListBuilder.create()
                    .texOffs(42, 42).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 6.0F, 9.0F),
                    PartPose.offset(0.0F, bales[i][0], bales[i][1]));
        }
        // The wings: a block more of pick-up each side, hinged at the hood's ends: hood, beam, an end plate to close the
        // end, and a length of reel that turns with the middle one.
        for (int side = 1; side >= -1; side -= 2) {
            float in = Math.min(0.0F, side * WING_SPAN); // the wing's inner edge in x, whichever side it's on
            PartDefinition wing = frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", CubeListBuilder.create()
                    .texOffs(0, 81).addBox(in, 0.0F, -22.0F, WING_SPAN, 1.0F, 11.0F)
                    .texOffs(0, 106).addBox(Math.min(side, side * (WING_SPAN + 1.0F)), -2.0F, -11.0F, WING_SPAN, 3.0F, 3.0F)
                    .texOffs(0, 30).addBox(side > 0 ? WING_SPAN : -WING_SPAN - 1.0F, 0.0F, -22.0F, 1.0F, 8.0F, 11.0F),
                    PartPose.offset(side * HINGE_X, 0.0F, 0.0F));
            reel(wing.addOrReplaceChild("reel", CubeListBuilder.create()
                    .texOffs(38, 110).addBox(in, -1.0F, -1.0F, WING_SPAN, 2.0F, 2.0F),
                    PartPose.offset(0.0F, 5.5F, -17.0F)), in, WING_SPAN);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Puts {@value #BARS} tine bars round {@code reel}, from {@code x} across {@code width} pixels. */
    private static void reel(PartDefinition reel, float x, float width) {
        for (int i = 0; i < BARS; i++) {
            reel.addOrReplaceChild("bar_" + i, CubeListBuilder.create()
                    .texOffs(0, 114).addBox(x, -3.0F, -0.5F, width, 1.0F, 1.0F)
                    // A flat strip of spring tines sticking out past the bar: every other pixel of it is see-through.
                    .texOffs(0, 116).addBox(x, -4.0F, 0.0F, width, 2.0F, 0.0F),
                    PartPose.rotation(i * Mth.HALF_PI, 0.0F, 0.0F));
        }
    }

    /** Shows {@code count} of its bales (at most {@value #SHOWN_BALES}): the one on the chute first. */
    public void showBales(int count) {
        for (int i = 0; i < SHOWN_BALES; i++) {
            bales[i].visible = i < count;
        }
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        // The tines sweep up at the front and back over the top, lifting the grass towards the chamber.
        reel.xRot = spin;
        leftReel.xRot = spin;
        rightReel.xRot = spin;
        leftWheel.xRot = -spin * WHEEL_SPIN;
        rightWheel.xRot = -spin * WHEEL_SPIN;
        flywheel.xRot = -spin * 0.5F;
        sidePlates.visible = !wings;
    }
}
