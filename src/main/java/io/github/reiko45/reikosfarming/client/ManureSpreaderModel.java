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
 * A manure spreader: a long wooden box on two big wheels behind a short tongue, its load heaped in it, and at its open back
 * two upright beaters with paddles that spin in opposite directions and fling the load out in a fan. A gearbox on the bar over
 * them takes the drive, and an end gate between the box and the beaters slides up while it's running and drops shut when it's
 * raised. With a Wing Kit, a spread vane stands out from each back corner, folding up over the box when it's raised.
 *
 * <p>Unlike the other attachments it doesn't tip up when it's raised: it's a cart, and stays on its wheels. See
 * {@link AttachmentModel} for how it's placed.
 */
public class ManureSpreaderModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("manure_spreader"), "main");
    /** How tall the heap in the box stands when it's full, in pixels. */
    private static final float HEAP_HEIGHT = 10.0F;
    /** How far the end gate slides up when it's open. */
    private static final float GATE_LIFT = 9.0F;
    private static final int PADDLES = 4;
    /** How fast the wheels turn for each radian of {@code spin}: they're 6 pixels in radius. */
    private static final float WHEEL_SPIN = 1.0F;
    /** Where the beaters, the end gate and the wings sit, back from the hitch. */
    private static final float BEATER_Z = -44.0F;
    private static final float GATE_Z = -41.5F;

    private final ModelPart load;
    private final ModelPart gate;
    private final ModelPart leftBeater;
    private final ModelPart rightBeater;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;

    public ManureSpreaderModel(ModelPart root) {
        super(root);
        this.load = frame().getChild("load");
        this.gate = frame().getChild("gate");
        this.leftBeater = frame().getChild("left_beater");
        this.rightBeater = frame().getChild("right_beater");
        this.leftWheel = frame().getChild("left_wheel");
        this.rightWheel = frame().getChild("right_wheel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Boxes below are given relative to the hitch: subtract (0, HITCH_Y, HITCH_Z) from a position on the spreader. The box's
        // floor stands 7 pixels off the ground, its sides 11 more; it runs from 9 to 45 pixels behind the ball.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                // The coupler on the ball, and the tongue back to the box.
                .texOffs(108, 26).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(108, 16).addBox(-1.0F, -1.0F, -10.0F, 2.0F, 2.0F, 8.0F)
                // The box: its floor (with the chain that creeps the load back), its sides, which run on past the floor to hold the
                // beaters, and its front.
                .texOffs(0, 134).addBox(-11.0F, 2.0F, -41.0F, 22.0F, 1.0F, 32.0F)
                .texOffs(0, 0).addBox(10.0F, -9.0F, -45.0F, 1.0F, 11.0F, 36.0F)
                .texOffs(0, 33).mirror().texOffs(0, 47).addBox(-11.0F, -9.0F, -45.0F, 1.0F, 11.0F, 36.0F).mirror(false)
                .texOffs(66, 191).addBox(-10.0F, -9.0F, -10.0F, 20.0F, 11.0F, 1.0F)
                // The axle under it, and the bar across the top at the back with the gearbox on it.
                .texOffs(68, 206).addBox(-11.0F, 3.5F, -34.5F, 22.0F, 1.0F, 1.0F)
                .texOffs(68, 203).addBox(-11.0F, -10.0F, BEATER_Z - 1.0F, 22.0F, 1.0F, 2.0F)
                .texOffs(108, 33).addBox(-3.0F, -12.0F, BEATER_Z - 1.5F, 6.0F, 2.0F, 3.0F)
                // Steel posts up the sides, the rail round the top, the shaft that drives the beaters, and lamps.
                .texOffs(116, 0).addBox(11.0F, -9.5F, -38.0F, 0.5F, 12.5F, 1.5F)
                .texOffs(116, 0).addBox(11.0F, -9.5F, -26.0F, 0.5F, 12.5F, 1.5F)
                .texOffs(116, 0).addBox(11.0F, -9.5F, -14.0F, 0.5F, 12.5F, 1.5F)
                .texOffs(116, 0).addBox(-11.5F, -9.5F, -38.0F, 0.5F, 12.5F, 1.5F)
                .texOffs(116, 0).addBox(-11.5F, -9.5F, -26.0F, 0.5F, 12.5F, 1.5F)
                .texOffs(116, 0).addBox(-11.5F, -9.5F, -14.0F, 0.5F, 12.5F, 1.5F)
                .texOffs(0, 167).addBox(9.75F, -10.0F, -40.0F, 1.5F, 1.0F, 31.5F)
                .texOffs(0, 167).addBox(-11.25F, -10.0F, -40.0F, 1.5F, 1.0F, 31.5F)
                .texOffs(108, 38).addBox(-3.0F, 0.0F, -9.0F, 6.0F, 3.0F, 2.0F)
                .texOffs(108, 43).addBox(11.0F, -1.5F, -45.5F, 1.0F, 3.0F, 1.5F)
                .texOffs(108, 43).addBox(-12.0F, -1.5F, -45.5F, 1.0F, 3.0F, 1.5F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The load, heaped up off the floor: drawn only as tall as the box is full.
        frame.addOrReplaceChild("load", CubeListBuilder.create()
                .texOffs(0, 94).addBox(-10.0F, -HEAP_HEIGHT, -30.0F, 20.0F, HEAP_HEIGHT, 30.0F),
                PartPose.offset(0.0F, 2.0F, -10.0F));
        // The end gate: down, it closes the back of the box; it slides up while the beaters run.
        frame.addOrReplaceChild("gate", CubeListBuilder.create()
                .texOffs(0, 200).addBox(-10.0F, -9.0F, -0.5F, 20.0F, 11.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, GATE_Z));
        // The wheels either side of the box, outside its sides.
        for (int side = 1; side >= -1; side -= 2) {
            MachineWheels.at(66, 167).wheel(frame, side > 0 ? "left_wheel" : "right_wheel", 6.0F, 3.0F, 12, 1.0F, 2.5F, PartPose.offset(side * 13.0F, 4.0F, -34.0F));
        }
        // The beaters: a shaft from the floor up to the bar, with paddles round it, each a quarter turn from the last.
        for (int side = 1; side >= -1; side -= 2) {
            PartDefinition beater = frame.addOrReplaceChild(side > 0 ? "left_beater" : "right_beater", CubeListBuilder.create()
                    .texOffs(108, 0).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 14.0F, 2.0F),
                    PartPose.offset(side * 5.0F, -2.0F, BEATER_Z));
            for (int i = 0; i < PADDLES; i++) {
                beater.addOrReplaceChild("paddle_" + i, CubeListBuilder.create()
                        .texOffs(68, 208).addBox(-4.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F),
                        PartPose.offsetAndRotation(0.0F, 5.0F - i * 3.5F, 0.0F, 0.0F, i * Mth.HALF_PI * 0.5F, 0.0F));
            }
        }
        // The wings: a spread vane standing out from each back corner, hinged at the side, to throw the spread wider.
        for (int side = 1; side >= -1; side -= 2) {
            float in = Math.min(0.0F, side * 12.0F);
            frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", CubeListBuilder.create()
                    .texOffs(42, 203).addBox(in, -8.0F, -0.5F, 12.0F, 8.0F, 1.0F),
                    PartPose.offset(side * 11.0F, 2.0F, BEATER_Z - 1.5F));
        }
        return LayerDefinition.create(mesh, 128, 256);
    }

    /** Heaps the load as high as the box is full: {@code fill} from 0 (empty) to 1 (full). */
    public void showLoad(float fill) {
        load.visible = fill > 0.0F;
        load.yScale = Math.max(0.12F, fill);
    }

    /** Turns the beaters to {@code angle}, in radians: the two turn opposite ways, throwing outwards. */
    public void turnBeaters(float angle) {
        leftBeater.yRot = angle;
        rightBeater.yRot = -angle;
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        frame().xRot = 0.0F; // a cart: it stays on its wheels raised or lowered
        gate.y = -GATE_LIFT * (1.0F - lift);
        leftWheel.xRot = -spin * WHEEL_SPIN;
        rightWheel.xRot = -spin * WHEEL_SPIN;
    }
}
