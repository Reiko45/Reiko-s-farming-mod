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
 * <p>Parts of one material all share one patch of the texture: the red paint, the dark steel, the yellow of the reel, the
 * galvanised auger, the sheet metal of the pan, the tires, the platform's wood and the sacks' burlap.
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

    // Where each material's patch of the texture is.
    private static final int[] RED = {0, 0};
    private static final int[] STEEL = {0, 48};
    private static final int[] YELLOW = {0, 64};
    private static final int[] AUGER = {0, 72};
    private static final int[] PAN = {0, 80};
    private static final int[] TIRE = {168, 0};
    private static final int[] WOOD = {200, 0};
    private static final int[] SACK = {200, 20};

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

    private static CubeListBuilder at(CubeListBuilder builder, int[] patch) {
        return builder.texOffs(patch[0], patch[1]);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Boxes below are given relative to the hitch: subtract (0, HITCH_Y, HITCH_Z) from a position on the combine.
        CubeListBuilder frameBoxes = CubeListBuilder.create();
        // The coupler on the ball, the tongue back to the header, and the power shaft beside it.
        at(frameBoxes, STEEL).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F);
        at(frameBoxes, STEEL).addBox(-1.0F, -1.0F, -14.0F, 2.0F, 2.0F, 12.0F);
        at(frameBoxes, STEEL).addBox(1.5F, -0.5F, -16.0F, 1.0F, 1.0F, 14.0F);
        // The header: its pan, the tall back wall, and the cutter bar along the front edge.
        at(frameBoxes, PAN).addBox(-HEADER, 8.0F, -24.0F, HEADER * 2, 1.0F, 12.0F);
        at(frameBoxes, RED).addBox(-HEADER, -4.0F, -26.0F, HEADER * 2, 13.0F, 2.0F);
        at(frameBoxes, STEEL).addBox(-HEADER, 8.5F, -12.0F, HEADER * 2, 1.0F, 2.0F);
        // The arms that carry the reel, from the top of the back wall.
        at(frameBoxes, STEEL).addBox(HEADER - 1.5F, -4.0F, -26.0F, 1.5F, 2.0F, 11.0F);
        at(frameBoxes, STEEL).addBox(-HEADER, -4.0F, -26.0F, 1.5F, 2.0F, 11.0F);
        // The feeder house, up from the middle of the header into the body.
        at(frameBoxes, RED).addBox(-7.0F, -4.0F, -34.0F, 14.0F, 11.0F, 8.0F);
        // The threshing body, its roof, and the axle under it.
        at(frameBoxes, RED).addBox(-11.0F, -16.0F, -60.0F, 22.0F, 20.0F, 26.0F);
        at(frameBoxes, RED).addBox(-12.0F, -17.0F, -61.0F, 24.0F, 1.0F, 28.0F);
        at(frameBoxes, STEEL).addBox(-14.0F, 3.5F, -50.5F, 28.0F, 1.0F, 1.0F);
        // The grain spout out of the body's right side, over the bagging platform, with its pipe down to the sacks.
        at(frameBoxes, PAN).addBox(11.0F, -12.0F, -51.0F, 4.0F, 4.0F, 4.0F);
        at(frameBoxes, STEEL).addBox(12.0F, -8.0F, -50.0F, 2.0F, 3.0F, 2.0F);
        // The bagging platform, and its railing.
        at(frameBoxes, WOOD).addBox(11.0F, 2.0F, -58.0F, 10.0F, 1.0F, 16.0F);
        at(frameBoxes, WOOD).addBox(20.0F, -5.0F, -58.0F, 1.0F, 7.0F, 1.0F);
        at(frameBoxes, WOOD).addBox(20.0F, -5.0F, -43.0F, 1.0F, 7.0F, 1.0F);
        at(frameBoxes, WOOD).addBox(20.0F, -6.0F, -58.0F, 1.0F, 1.0F, 16.0F);
        // The straw spreader's hood at the back.
        at(frameBoxes, RED).addBox(-9.0F, -10.0F, -66.0F, 18.0F, 10.0F, 6.0F);
        PartDefinition frame = root.addOrReplaceChild("frame", frameBoxes, PartPose.offset(0.0F, HITCH_Y, HITCH_Z));

        // The plates closing the ends of the header. With wings on, the wings' own plates close the ends instead.
        frame.addOrReplaceChild("side_plates", at(at(CubeListBuilder.create(), RED).addBox(HEADER, -2.0F, -26.0F, 1.0F, 11.0F, 14.0F), RED)
                .addBox(-HEADER - 1.0F, -2.0F, -26.0F, 1.0F, 11.0F, 14.0F), PartPose.ZERO);
        // The reel turns on an axle above the cutter bar; the auger along the back of the pan.
        reel(frame.addOrReplaceChild("reel", at(CubeListBuilder.create(), STEEL).addBox(-HEADER + 1.0F, -0.5F, -0.5F, HEADER * 2 - 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -2.0F, -16.0F)), -HEADER + 1.5F, HEADER * 2 - 3.0F, true);
        frame.addOrReplaceChild("auger", at(CubeListBuilder.create(), AUGER).addBox(-HEADER + 1.0F, -1.5F, -1.5F, HEADER * 2 - 2.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 6.5F, -21.5F));
        // The wheels either side of the body.
        for (int side = 1; side >= -1; side -= 2) {
            frame.addOrReplaceChild(side > 0 ? "left_wheel" : "right_wheel", at(CubeListBuilder.create(), TIRE)
                    .addBox(-1.5F, -REEL_RADIUS, -REEL_RADIUS, 3.0F, REEL_RADIUS * 2, REEL_RADIUS * 2), PartPose.offset(side * 13.0F, 4.0F, -50.0F));
        }
        // The spreader's spinning disc under its hood.
        frame.addOrReplaceChild("spreader", at(CubeListBuilder.create(), PAN).addBox(-5.0F, -0.5F, -5.0F, 10.0F, 1.0F, 10.0F),
                PartPose.offset(0.0F, 1.0F, -63.0F));
        // The sacks standing on the platform: three along its inner side under the spout, one more by the railing.
        float[][] places = {{13.0F, -51.0F}, {13.0F, -56.5F}, {13.0F, -45.5F}, {17.0F, -51.0F}};
        for (int i = 0; i < SHOWN_SACKS; i++) {
            frame.addOrReplaceChild("sack_" + i, at(CubeListBuilder.create(), SACK).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                    PartPose.offsetAndRotation(places[i][0], 2.0F, places[i][1], 0.0F, (i - 1.5F) * 0.35F, 0.0F));
        }
        // The wings: a block more of header each side, hinged at the header's ends: pan, back wall, cutter bar, an end plate,
        // and lengths of reel and auger that turn with the middle ones.
        for (int side = 1; side >= -1; side -= 2) {
            float in = Math.min(0.0F, side * WING); // the wing's inner edge in x, whichever side it's on
            PartDefinition wing = frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", at(at(at(at(CubeListBuilder.create(), PAN)
                            .addBox(in, 8.0F, -24.0F, WING, 1.0F, 12.0F), RED)
                            .addBox(in, -4.0F, -26.0F, WING, 13.0F, 2.0F), STEEL)
                            .addBox(in, 8.5F, -12.0F, WING, 1.0F, 2.0F), RED)
                            .addBox(side > 0 ? WING : -WING - 1.0F, -2.0F, -26.0F, 1.0F, 11.0F, 14.0F),
                    PartPose.offset(side * HEADER, 0.0F, 0.0F));
            reel(wing.addOrReplaceChild("reel", at(CubeListBuilder.create(), STEEL).addBox(in, -0.5F, -0.5F, WING, 1.0F, 1.0F),
                    PartPose.offset(0.0F, -2.0F, -16.0F)), in, WING, false);
            wing.addOrReplaceChild("auger", at(CubeListBuilder.create(), AUGER).addBox(in, -1.5F, -1.5F, WING, 3.0F, 3.0F),
                    PartPose.offset(0.0F, 6.5F, -21.5F));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** Puts {@value #BATS} bats round {@code reel}, from {@code x} across {@code width} pixels, with spokes out to them at the ends. */
    private static void reel(PartDefinition reel, float x, float width, boolean spokes) {
        for (int i = 0; i < BATS; i++) {
            CubeListBuilder bat = at(CubeListBuilder.create(), YELLOW).addBox(x, -REEL_RADIUS - 0.5F, -0.5F, width, 1.0F, 1.0F);
            if (spokes) {
                at(bat, YELLOW).addBox(x - 0.5F, -REEL_RADIUS, -0.5F, 1.0F, REEL_RADIUS, 1.0F);
                at(bat, YELLOW).addBox(x + width - 0.5F, -REEL_RADIUS, -0.5F, 1.0F, REEL_RADIUS, 1.0F);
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
