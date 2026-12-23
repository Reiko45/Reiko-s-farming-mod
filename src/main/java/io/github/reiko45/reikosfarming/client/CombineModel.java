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
 * A pull-type grain combine: a header five blocks wide (seven with its wings) with a cutter bar along its front edge, a
 * yellow bat reel turning over it on two arms, and an auger along the back of its pan; a feeder house up from the middle of
 * the header into the tall red threshing body, which rides on two wheels; a wooden bagging platform with a railing on its
 * right side (+x here, which is drawn on its right), under the grain spout, where up to {@value #SHOWN_SACKS} filled sacks
 * stand; and the straw spreader's hood at the back. A tongue and a power shaft run forward to the tow ball. See
 * {@link AttachmentModel} for how it's placed and raised.
 *
 * <p>On top of the body are the grain tank, open and full of grain, and behind it the engine with its exhaust.
 */
public class CombineModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("combine"), "main");
    /** How many sacks it can show on its platform. */
    public static final int SHOWN_SACKS = 4;
    /** The header's half width in pixels, and so where its wings are hinged. */
    private static final float HEADER = 40.0F;
    private static final float WING = 16.0F;
    private static final int BATS = 5;
    /** The reel's bats reach this far out from its axle, in pixels; the wheels' radius is the same. */
    private static final float REEL_RADIUS = 6.0F;

    private final ModelPart reel;
    private final ModelPart auger;
    private final ModelPart leftReel;
    private final ModelPart rightReel;
    private final ModelPart leftAuger;
    private final ModelPart rightAuger;
    private final ModelPart sidePlates;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;
    private final ModelPart spreader;
    private final ModelPart[] sacks = new ModelPart[SHOWN_SACKS];

    public CombineModel(ModelPart root) {
        super(root);
        this.reel = frame().getChild("reel");
        this.auger = frame().getChild("auger");
        this.leftReel = wing(1).getChild("reel");
        this.rightReel = wing(-1).getChild("reel");
        this.leftAuger = wing(1).getChild("auger");
        this.rightAuger = wing(-1).getChild("auger");
        this.sidePlates = frame().getChild("side_plates");
        this.leftWheel = frame().getChild("left_wheel");
        this.rightWheel = frame().getChild("right_wheel");
        this.spreader = frame().getChild("spreader");
        for (int i = 0; i < SHOWN_SACKS; i++) {
            sacks[i] = frame().getChild("sack_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Boxes below are given relative to the hitch: subtract (0, HITCH_Y, HITCH_Z) from a position on the combine.
        CubeListBuilder frameBoxes = CubeListBuilder.create();
        // The coupler on the ball, the tongue back to the header, and the power shaft beside it.
        frameBoxes.texOffs(216, 102).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F);
        frameBoxes.texOffs(224, 64).addBox(-1.0F, -1.0F, -14.0F, 2.0F, 2.0F, 12.0F);
        frameBoxes.texOffs(224, 49).addBox(1.5F, -0.5F, -16.0F, 1.0F, 1.0F, 14.0F);
        // The header: its pan, the tall back wall, and the cutter bar along the front edge.
        frameBoxes.texOffs(0, 91).addBox(-HEADER, 8.0F, -24.0F, HEADER * 2, 1.0F, 12.0F);
        frameBoxes.texOffs(60, 62).addBox(-HEADER, -4.0F, -26.0F, HEADER * 2, 13.0F, 2.0F);
        frameBoxes.texOffs(0, 115).addBox(-HEADER, 8.5F, -12.0F, HEADER * 2, 1.0F, 2.0F);
        // The arms that carry the reel, from the top of the back wall.
        frameBoxes.texOffs(224, 91).addBox(HEADER - 1.5F, -4.0F, -24.0F, 1.5F, 2.0F, 9.0F);
        frameBoxes.texOffs(224, 91).addBox(-HEADER, -4.0F, -24.0F, 1.5F, 2.0F, 9.0F);
        // The feeder house, up from the middle of the header into the body.
        frameBoxes.texOffs(96, 29).addBox(-7.0F, -4.0F, -34.0F, 14.0F, 11.0F, 8.0F);
        // The threshing body, its roof, and the axle under it.
        frameBoxes.texOffs(0, 0).addBox(-11.0F, -16.0F, -60.0F, 22.0F, 20.0F, 26.0F);
        frameBoxes.texOffs(96, 0).addBox(-12.0F, -17.0F, -61.0F, 24.0F, 1.0F, 28.0F);
        frameBoxes.texOffs(164, 115).addBox(-14.0F, 3.5F, -50.5F, 28.0F, 1.0F, 1.0F);
        // The grain tank on top, its sides leaning out over the body, and the grain heaped in it.
        frameBoxes.texOffs(0, 110).addBox(-10.0F, -21.0F, -48.0F, 20.0F, 4.0F, 1.0F);
        frameBoxes.texOffs(0, 110).addBox(-10.0F, -21.0F, -35.0F, 20.0F, 4.0F, 1.0F);
        frameBoxes.texOffs(60, 46).addBox(-10.0F, -21.0F, -47.0F, 1.0F, 4.0F, 12.0F);
        frameBoxes.texOffs(60, 46).addBox(9.0F, -21.0F, -47.0F, 1.0F, 4.0F, 12.0F);
        frameBoxes.texOffs(36, 77).addBox(-9.0F, -19.0F, -47.0F, 18.0F, 2.0F, 12.0F);
        // The engine behind it, its air filter, and its exhaust.
        frameBoxes.texOffs(96, 77).addBox(-8.0F, -21.5F, -59.0F, 16.0F, 4.5F, 9.0F);
        frameBoxes.texOffs(162, 104).addBox(-5.5F, -24.5F, -56.0F, 3.0F, 3.0F, 3.0F);
        frameBoxes.texOffs(42, 110).addBox(-6.0F, -25.5F, -56.5F, 4.0F, 1.0F, 4.0F);
        frameBoxes.texOffs(245, 78).addBox(4.0F, -28.0F, -55.0F, 1.5F, 6.5F, 1.5F);
        frameBoxes.texOffs(174, 104).addBox(3.5F, -26.5F, -55.5F, 2.5F, 3.5F, 2.5F);
        // Doors bolted on over its works, and the belt guard on its left.
        frameBoxes.texOffs(231, 0).addBox(-11.5F, -14.0F, -46.0F, 1.0F, 12.0F, 10.0F);
        frameBoxes.texOffs(231, 22).addBox(10.5F, -14.0F, -44.0F, 1.0F, 12.0F, 8.0F);
        frameBoxes.texOffs(34, 46).addBox(-12.5F, -13.0F, -58.5F, 2.0F, 6.0F, 11.0F);
        // Lamps: two over the header, two at the back.
        frameBoxes.texOffs(200, 110).addBox(-10.5F, -15.5F, -34.5F, 3.0F, 2.0F, 1.0F);
        frameBoxes.texOffs(200, 110).addBox(7.5F, -15.5F, -34.5F, 3.0F, 2.0F, 1.0F);
        frameBoxes.texOffs(66, 110).addBox(-10.75F, -15.0F, -60.5F, 2.0F, 3.0F, 1.0F);
        frameBoxes.texOffs(66, 110).addBox(8.75F, -15.0F, -60.5F, 2.0F, 3.0F, 1.0F);
        // The grain spout out of the body's right side, over the bagging platform, with its pipe down to the sacks.
        frameBoxes.texOffs(200, 102).addBox(11.0F, -12.0F, -51.0F, 4.0F, 4.0F, 4.0F);
        frameBoxes.texOffs(58, 110).addBox(12.0F, -8.0F, -50.0F, 2.0F, 3.0F, 2.0F);
        // The bagging platform, and its railing.
        frameBoxes.texOffs(140, 29).addBox(11.0F, 2.0F, -58.0F, 10.0F, 1.0F, 16.0F);
        frameBoxes.texOffs(252, 64).addBox(20.0F, -5.0F, -58.0F, 1.0F, 7.0F, 1.0F);
        frameBoxes.texOffs(252, 64).addBox(20.0F, -5.0F, -43.0F, 1.0F, 7.0F, 1.0F);
        frameBoxes.texOffs(0, 46).addBox(20.0F, -6.0F, -58.0F, 1.0F, 1.0F, 16.0F);
        // The straw spreader's hood at the back.
        frameBoxes.texOffs(140, 46).addBox(-9.0F, -10.0F, -66.0F, 18.0F, 10.0F, 6.0F);
        PartDefinition frame = root.addOrReplaceChild("frame", frameBoxes, PartPose.offset(0.0F, HITCH_Y, HITCH_Z));

        // The plates closing the ends of the header. With wings on, the wings' own plates close the ends instead.
        frame.addOrReplaceChild("side_plates", CubeListBuilder.create().texOffs(200, 0).addBox(HEADER, -2.0F, -26.0F, 1.0F, 11.0F, 14.0F)
                .texOffs(200, 0).addBox(-HEADER - 1.0F, -2.0F, -26.0F, 1.0F, 11.0F, 14.0F), PartPose.ZERO);
        // The reel turns on an axle above the cutter bar; the auger along the back of the pan.
        reel(frame.addOrReplaceChild("reel", CubeListBuilder.create().texOffs(0, 118).addBox(-HEADER + 1.0F, -0.5F, -0.5F, HEADER * 2 - 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -2.0F, -16.0F)), -HEADER + 1.5F, HEADER * 2 - 3.0F, true);
        frame.addOrReplaceChild("auger", CubeListBuilder.create().texOffs(0, 104).addBox(-HEADER + 1.0F, -1.5F, -1.5F, HEADER * 2 - 2.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 6.5F, -21.5F));
        // The wheels either side of the body.
        for (int side = 1; side >= -1; side -= 2) {
            MachineWheels.at(200, 25).wheel(frame, side > 0 ? "left_wheel" : "right_wheel", REEL_RADIUS, 4.0F, 12, 1.0F, 3.0F, PartPose.offset(side * 13.5F, 4.0F, -50.0F));
        }
        // The spreader's spinning disc under its hood.
        frame.addOrReplaceChild("spreader", CubeListBuilder.create().texOffs(184, 91).addBox(-5.0F, -0.5F, -5.0F, 10.0F, 1.0F, 10.0F),
                PartPose.offset(0.0F, 1.0F, -63.0F));
        // The sacks standing on the platform: three along its inner side under the spout, one more by the railing.
        float[][] places = {{13.0F, -51.0F}, {13.0F, -56.5F}, {13.0F, -45.5F}, {17.0F, -51.0F}};
        for (int i = 0; i < SHOWN_SACKS; i++) {
            frame.addOrReplaceChild("sack_" + i, CubeListBuilder.create().texOffs(184, 102).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                    PartPose.offsetAndRotation(places[i][0], 2.0F, places[i][1], 0.0F, (i - 1.5F) * 0.35F, 0.0F));
        }
        // The wings: a block more of header each side, hinged at the header's ends: pan, back wall, cutter bar, an end plate,
        // and lengths of reel and auger that turn with the middle ones.
        for (int side = 1; side >= -1; side -= 2) {
            float in = Math.min(0.0F, side * WING); // the wing's inner edge in x, whichever side it's on
            PartDefinition wing = frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", CubeListBuilder.create()
                            .texOffs(184, 78).addBox(in, 8.0F, -24.0F, WING, 1.0F, 12.0F)
                            .texOffs(0, 63).addBox(in, -4.0F, -26.0F, WING, 13.0F, 2.0F)
                            .texOffs(164, 112).addBox(in, 8.5F, -12.0F, WING, 1.0F, 2.0F)
                            .texOffs(200, 0).addBox(side > 0 ? WING : -WING - 1.0F, -2.0F, -26.0F, 1.0F, 11.0F, 14.0F),
                    PartPose.offset(side * HEADER, 0.0F, 0.0F));
            reel(wing.addOrReplaceChild("reel", CubeListBuilder.create().texOffs(222, 115).addBox(in, -0.5F, -0.5F, WING, 1.0F, 1.0F),
                    PartPose.offset(0.0F, -2.0F, -16.0F)), in, WING, false);
            wing.addOrReplaceChild("auger", CubeListBuilder.create().texOffs(216, 109).addBox(in, -1.5F, -1.5F, WING, 3.0F, 3.0F),
                    PartPose.offset(0.0F, 6.5F, -21.5F));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** Puts {@value #BATS} bats round {@code reel}, from {@code x} across {@code width} pixels, with spokes out to them at the ends. */
    private static void reel(PartDefinition reel, float x, float width, boolean spokes) {
        for (int i = 0; i < BATS; i++) {
            CubeListBuilder bat = CubeListBuilder.create().texOffs(0, 120).addBox(x, -REEL_RADIUS - 0.5F, -0.5F, width, 1.0F, 1.0F);
            if (spokes) {
                bat.texOffs(252, 72).addBox(x - 0.5F, -REEL_RADIUS, -0.5F, 1.0F, REEL_RADIUS, 1.0F);
                bat.texOffs(252, 72).addBox(x + width - 0.5F, -REEL_RADIUS, -0.5F, 1.0F, REEL_RADIUS, 1.0F);
            }
            reel.addOrReplaceChild("bat_" + i, bat, PartPose.rotation(i * Mth.TWO_PI / BATS, 0.0F, 0.0F));
        }
    }

    /** Shows {@code count} of its sacks (at most {@value #SHOWN_SACKS}). */
    public void showSacks(int count) {
        for (int i = 0; i < SHOWN_SACKS; i++) {
            sacks[i].visible = i < count;
        }
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        // The bats come down over the cutter bar from above and sweep the grain back onto it; the auger turns faster.
        reel.xRot = -spin;
        leftReel.xRot = -spin;
        rightReel.xRot = -spin;
        auger.xRot = -spin * 2.0F;
        leftAuger.xRot = -spin * 2.0F;
        rightAuger.xRot = -spin * 2.0F;
        leftWheel.xRot = -spin;
        rightWheel.xRot = -spin;
        spreader.yRot = spin * 3.0F;
        sidePlates.visible = !wings;
    }
}
