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
 * A rotary tiller: a red hood five blocks wide between two skids, over a rotor of L-shaped tines that the tractor's power
 * take-off spins through a gearbox on top, with a compost hopper behind the gearbox and a leveling board trailing off the
 * back. With a Wing Kit, a block more of hood and rotor hinges out each side, and folds up when it's raised. See
 * {@link AttachmentModel} for how it's placed and raised.
 */
public class RotaryTillerModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("rotary_tiller"), "main");

    /** Half the hood's width, and where the wings hinge on, in pixels: two and a half blocks. */
    private static final float HALF = 40.0F;
    /** How far below the hitch (the frame's origin) the rotor's axle is, and how far behind it. */
    private static final float AXLE_Y = 5.0F;
    private static final float AXLE_Z = -20.0F;
    /** How far below the hitch the top of the hood is. */
    private static final float HOOD_Y = -2.0F;
    /** How far the leveling board leans down from the back of the hood, to drag along the ground. */
    private static final float BOARD_ANGLE = 0.85F;
    /** How tall the compost heaped in a full hopper is, in pixels. */
    private static final float HEAP_HEIGHT = 7.0F;

    private final ModelPart rotor;
    private final ModelPart leftRotor;
    private final ModelPart rightRotor;
    private final ModelPart chainCase;
    private final ModelPart compost;

    public RotaryTillerModel(ModelPart root) {
        super(root);
        ModelPart frame = frame();
        this.rotor = frame.getChild("rotor");
        this.leftRotor = wing(1).getChild("rotor");
        this.rightRotor = wing(-1).getChild("rotor");
        this.chainCase = frame.getChild("chain_case");
        this.compost = frame.getChild("compost");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Everything hangs off the hitch, so tipping the frame keeps it on the ball. Boxes below are given relative to it:
        // subtract (0, HITCH_Y, HITCH_Z) from a position on the tiller.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                // The coupler on the ball.
                .texOffs(240, 37).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                // The hood: its top, the front plate over the rotor, and the back plate the soil's thrown against.
                .texOffs(66, 16).addBox(-HALF, HOOD_Y - 1.0F, -26.0F, 2.0F * HALF, 1.0F, 12.0F)
                .texOffs(0, 58).addBox(-HALF, HOOD_Y, -15.0F, 2.0F * HALF, 5.0F, 1.0F)
                .texOffs(0, 51).addBox(-HALF, HOOD_Y, -27.0F, 2.0F * HALF, 6.0F, 1.0F)
                // The headstock's crossbar along the front of the hood, that the lower links hold.
                .texOffs(162, 54).addBox(-14.0F, -3.0F, -14.0F, 28.0F, 2.0F, 2.0F)
                // The gearbox on top, and the compost hopper behind it: front and back walls, and the sides.
                .texOffs(84, 29).addBox(-4.0F, HOOD_Y - 7.0F, -18.0F, 8.0F, 6.0F, 6.0F)
                .texOffs(182, 29).addBox(-14.0F, HOOD_Y - 9.0F, -20.0F, 28.0F, 8.0F, 1.0F)
                .texOffs(182, 29).addBox(-14.0F, HOOD_Y - 9.0F, -25.0F, 28.0F, 8.0F, 1.0F)
                .texOffs(112, 29).addBox(-14.0F, HOOD_Y - 9.0F, -24.0F, 1.0F, 8.0F, 4.0F)
                .texOffs(112, 29).addBox(13.0F, HOOD_Y - 9.0F, -24.0F, 1.0F, 8.0F, 4.0F)
                // The rims along the hopper's walls, ribs along the hood either side of it, the top link's mast, and lamps.
                .texOffs(162, 62).addBox(-14.5F, HOOD_Y - 9.5F, -19.75F, 29.0F, 1.0F, 1.25F)
                .texOffs(162, 62).addBox(-14.5F, HOOD_Y - 9.5F, -25.5F, 29.0F, 1.0F, 1.25F)
                .texOffs(160, 65).addBox(-39.0F, HOOD_Y - 2.0F, -21.0F, 24.5F, 1.0F, 2.0F)
                .texOffs(160, 65).addBox(14.5F, HOOD_Y - 2.0F, -21.0F, 24.5F, 1.0F, 2.0F)
                .texOffs(250, 13).addBox(-3.0F, -8.0F, -12.5F, 1.0F, 6.0F, 1.5F)
                .texOffs(250, 13).addBox(2.0F, -8.0F, -12.5F, 1.0F, 6.0F, 1.5F)
                .texOffs(223, 53).addBox(-2.0F, -7.5F, -12.25F, 4.0F, 1.0F, 1.0F)
                .texOffs(244, 50).addBox(-34.0F, HOOD_Y + 1.0F, -27.5F, 3.0F, 2.0F, 1.0F)
                .texOffs(244, 50).addBox(31.0F, HOOD_Y + 1.0F, -27.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The skids either side of the hood, each a plate down to a worn steel shoe that rides on the ground.
        for (int side = 1; side >= -1; side -= 2) {
            frame.addOrReplaceChild(side > 0 ? "left_skid" : "right_skid", skid(side), PartPose.offset(side * (HALF + 0.5F), 0.0F, -20.0F));
        }
        // The lower links of the three-point hitch, from the coupler out to the ends of the crossbar.
        float link = (float) Math.atan2(12.0, 12.0);
        frame.addOrReplaceChild("left_link", CubeListBuilder.create()
                .texOffs(28, 0).addBox(-1.0F, -1.0F, -17.0F, 2.0F, 2.0F, 17.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -2.0F, 0.0F, link, 0.0F));
        frame.addOrReplaceChild("right_link", CubeListBuilder.create()
                .texOffs(28, 0).addBox(-1.0F, -1.0F, -17.0F, 2.0F, 2.0F, 17.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -2.0F, 0.0F, -link, 0.0F));
        // The power take-off shaft, in its yellow guard, from the tractor down to the gearbox.
        frame.addOrReplaceChild("pto", CubeListBuilder.create()
                .texOffs(114, 0).addBox(-1.0F, -1.0F, -12.0F, 2.0F, 2.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, -1.0F, -0.28F, 0.0F, 0.0F));
        // The chain case down the right-hand end, that drives the rotor from the gearbox: it moves to the end of the right wing
        // when there are wings.
        frame.addOrReplaceChild("chain_case", CubeListBuilder.create()
                .texOffs(66, 0).addBox(-1.0F, -9.0F, -3.0F, 2.0F, 10.0F, 6.0F),
                PartPose.offset(-HALF - 2.0F, AXLE_Y, AXLE_Z));
        // The leveling board trailing from the bottom of the back plate down to the ground, to smooth what the rotor threw up.
        frame.addOrReplaceChild("board", CubeListBuilder.create()
                .texOffs(0, 42).addBox(-HALF, 0.0F, -8.0F, 2.0F * HALF, 1.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, HOOD_Y + 6.0F, -26.5F, BOARD_ANGLE, 0.0F, 0.0F));
        // The compost heaped in the hopper, standing up from the hood: drawn only as tall as the hopper is full.
        frame.addOrReplaceChild("compost", CubeListBuilder.create()
                .texOffs(122, 29).addBox(-13.0F, -HEAP_HEIGHT, -2.0F, 26.0F, HEAP_HEIGHT, 4.0F),
                PartPose.offset(0.0F, HOOD_Y - 1.0F, -22.0F));
        // The rotor: an axle with a flange of tines every half block, each turned an eighth from the last so they bite in turn.
        PartDefinition rotor = frame.addOrReplaceChild("rotor", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-HALF + 1.0F, -1.0F, -1.0F, 2.0F * HALF - 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, AXLE_Y, AXLE_Z));
        for (int i = 0; i < 10; i++) {
            flange(rotor, "flange_" + i, -HALF + 4.0F + i * 8.0F, i);
        }
        // The wings: a block more of hood, rotor and leveling board each side, hinged at the top of the hood's ends, each
        // with its own skid at its far end. The right wing carries the chain case on.
        for (int side = 1; side >= -1; side -= 2) {
            float lo = Math.min(0.0F, side * 16.0F); // the wing's near edge, for boxes 16 wide
            PartDefinition wing = frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", CubeListBuilder.create()
                    // The hood's top, front and back, from the hinge out.
                    .texOffs(0, 25).addBox(lo, 0.0F, -6.0F, 16.0F, 1.0F, 12.0F)
                    .texOffs(210, 47).addBox(lo, 1.0F, 5.0F, 16.0F, 5.0F, 1.0F)
                    .texOffs(176, 47).addBox(lo, 1.0F, -7.0F, 16.0F, 6.0F, 1.0F)
                    // The hinge's knuckle.
                    .texOffs(244, 44).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 4.0F),
                    PartPose.offset(side * HALF, HOOD_Y - 1.0F, -20.0F));
            wing.addOrReplaceChild("skid", skid(side), PartPose.offset(side * 16.5F, 3.0F, 0.0F));
            wing.addOrReplaceChild("board", CubeListBuilder.create()
                    .texOffs(182, 38).addBox(lo, 0.0F, -8.0F, 16.0F, 1.0F, 8.0F),
                    PartPose.offsetAndRotation(0.0F, 7.0F, -6.5F, BOARD_ANGLE, 0.0F, 0.0F));
            PartDefinition wingRotor = wing.addOrReplaceChild("rotor", CubeListBuilder.create()
                    .texOffs(162, 58).addBox(lo, -1.0F, -1.0F, 16.0F, 2.0F, 2.0F),
                    PartPose.offset(0.0F, AXLE_Y - HOOD_Y + 1.0F, 0.0F));
            flange(wingRotor, "flange_0", side * 4.0F, 0);
            flange(wingRotor, "flange_1", side * 12.0F, 1);
            if (side < 0) {
                wing.addOrReplaceChild("chain_case", CubeListBuilder.create()
                        .texOffs(66, 0).addBox(-1.0F, -9.0F, -3.0F, 2.0F, 10.0F, 6.0F),
                        PartPose.offset(-18.0F, AXLE_Y - HOOD_Y + 1.0F, 0.0F));
            }
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** A skid: a plate down the end of the hood to the ground, with a steel shoe along its foot. Its origin is at its middle, level with the hitch. */
    private static CubeListBuilder skid(int side) {
        return CubeListBuilder.create()
                .texOffs(0, 0).addBox(-0.5F, HOOD_Y - 1.0F, -6.5F, 1.0F, 12.0F, 13.0F)
                .texOffs(82, 0).addBox(side > 0 ? -0.5F : -1.5F, 9.0F, -7.0F, 2.0F, 1.0F, 14.0F);
    }

    /**
     * A flange of four L-shaped tines on the rotor, {@code x} pixels along it: two blades across each other, with their tips
     * bent out to alternate sides. Every other flange is turned an eighth further round.
     */
    private static void flange(PartDefinition rotor, String name, float x, int index) {
        float bend = index % 2 == 0 ? 1.0F : -1.0F;
        rotor.addOrReplaceChild(name, CubeListBuilder.create()
                .texOffs(240, 29).addBox(-0.5F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F)
                .texOffs(250, 0).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 12.0F, 1.0F)
                .texOffs(56, 29).addBox(-1.0F, -0.5F, -6.0F, 2.0F, 1.0F, 12.0F)
                .texOffs(233, 53).addBox(bend > 0 ? 1.0F : -3.0F, -6.0F, -0.5F, 2.0F, 1.0F, 1.0F)
                .texOffs(233, 53).addBox(bend > 0 ? -3.0F : 1.0F, 5.0F, -0.5F, 2.0F, 1.0F, 1.0F)
                .texOffs(233, 53).addBox(bend > 0 ? 1.0F : -3.0F, -0.5F, 5.0F, 2.0F, 1.0F, 1.0F)
                .texOffs(233, 53).addBox(bend > 0 ? -3.0F : 1.0F, -0.5F, -6.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(x, 0.0F, 0.0F, index % 2 == 0 ? 0.0F : Mth.PI / 4.0F, 0.0F, 0.0F));
    }

    /**
     * Turns the rotor {@code angle} radians round. It turns the way the tractor's wheels do, so the tines sweep back along the
     * bottom and throw the soil up against the back of the hood.
     */
    public void turnRotor(float angle) {
        rotor.xRot = -angle;
        leftRotor.xRot = -angle;
        rightRotor.xRot = -angle;
    }

    /** Heaps {@code fill} (0 to 1) of the hopper with compost. */
    public void showCompost(float fill) {
        compost.visible = fill > 0.0F;
        compost.yScale = Math.max(0.15F, fill);
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        chainCase.visible = !wings;
    }
}
