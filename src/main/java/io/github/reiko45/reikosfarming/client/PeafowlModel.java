package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.peafowl.PeafowlEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A peafowl: a long body on long legs, a slender neck, a small head with its crest of fan-tipped feathers, wings folded along
 * its sides that open when it flaps ({@link BirdWings}), and, on a peacock, the train: long eyed feathers in three rows, the shorter laid
 * over the longer.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Each train feather is a flat panel, its eyed face up as it
 * trails behind him and turned to the front when he raises it: the train's root tips from sloping down to the ground to
 * standing up behind him, and the feathers spread from a narrow bundle into a half circle. The panels sit a hair apart so they
 * don't flicker where they cross, and are drawn one-sided (a culled render type) so their two faces don't fight either.
 * A peahen and a chick have a short plain tail instead.
 */
public class PeafowlModel extends HierarchicalModel<PeafowlEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("peafowl"), "main");

    /** The train's long feathers, and the two rows of shorter ones over them. */
    private static final int LONG_FEATHERS = 13;
    private static final int MIDDLE_FEATHERS = 12;
    private static final int SHORT_FEATHERS = 11;
    private static final float LONG_LENGTH = 24.0F;
    private static final float MIDDLE_LENGTH = 17.0F;
    private static final float SHORT_LENGTH = 10.5F;
    /** How far the outermost feathers spread either side, in radians: a half circle, nearly. */
    private static final float SPREAD = 1.45F;
    /** How much of that spread a folded train keeps. */
    private static final float FOLDED_SPREAD = 0.2F;
    /**
     * How far a folded train's outermost feathers roll down over its sides, in radians, and how wide a curve they lie round, in pixels,
     * so it's a rounded bundle, not a flat strip.
     */
    private static final float FOLDED_ROLL = 0.75F;
    private static final float FOLDED_CURVE = 4.0F;
    /** The train's root: sloping down to the ground behind him, hanging down from a roost, or raised up nearly straight. */
    private static final float TRAIN_FOLDED = -0.42F;
    private static final float TRAIN_ROOSTING = -1.25F;
    private static final float TRAIN_RAISED = 1.38F;
    /** How far apart (in pixels) the feathers lie, so they don't flicker where they cross. */
    private static final float LAYER_GAP = 0.03F;

    private static final float TAIL_Y = 12.5F;
    private static final float TAIL_Z = 4.5F;
    /** How far it sinks when it roosts, legs tucked away. */
    private static final float ROOST_DROP = 5.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart tail;
    private final ModelPart train;
    private final ModelPart[] longFeathers = new ModelPart[LONG_FEATHERS];
    private final ModelPart[] middleFeathers = new ModelPart[MIDDLE_FEATHERS];
    private final ModelPart[] shortFeathers = new ModelPart[SHORT_FEATHERS];
    private float partialTick;

    public PeafowlModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.wings = new BirdWings(root);
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.tail = root.getChild("tail");
        this.train = root.getChild("train");
        feathers(train, "long_", longFeathers);
        feathers(train, "middle_", middleFeathers);
        feathers(train, "short_", shortFeathers);
    }

    private static void feathers(ModelPart train, String name, ModelPart[] row) {
        for (int i = 0; i < row.length; i++) {
            row[i] = train.getChild(name + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-3.0F, -3.0F, -4.625F, 6.0F, 6.0F, 9.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(66, 24).addBox(-2.5F, -3.5F, -3.875F, 5.0F, 0.5F, 8.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(62, 17).addBox(-1.75F, -4.0F, -2.125F, 3.5F, 0.5F, 6.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(105, 17).addBox(-2.5F, -2.75F, -5.25F, 5.0F, 5.0F, 1.0F)
                        .texOffs(88, 35).addBox(-2.0F, -2.0F, -6.0F, 4.0F, 3.5F, 1.0F)
                        .texOffs(93, 24).addBox(-2.5F, 2.5F, -3.75F, 5.0F, 1.0F, 7.5F)
                        .texOffs(24, 40).addBox(-2.5F, -2.75F, 4.375F, 5.0F, 4.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, 15.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(110, 10).addBox(-1.25F, -8.375F, -2.25F, 2.5F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(49, 40).addBox(-1.0F, -8.75F, -1.625F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(66, 40).addBox(-0.75F, -5.75F, -1.625F, 1.5F, 0.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(118, 24).addBox(-1.0F, -6.0F, -0.75F, 2.0F, 6.5F, 2.0F)
                        .texOffs(117, 17).addBox(-1.25F, -3.25F, -1.0F, 2.5F, 3.5F, 2.5F)
                        .texOffs(10, 40).addBox(-1.75F, -1.0F, -1.375F, 3.5F, 2.0F, 3.5F, new CubeDeformation(0.04F, 0.04F, -0.085F)),
                PartPose.offset(0.0F, 13.0F, -4.0F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(122, 6).addBox(-0.5F, -0.625F, -1.75F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(75, 33).addBox(-0.5F, 0.15F, -1.25F, 1.0F, 0.5F, 1.5F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, -6.75F, -2.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition crest = head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(122, 0).addBox(0.0F, -3.25F, -0.75F, 0.0F, 3.25F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -8.5F, 0.5F, -0.1F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            crest.addOrReplaceChild(side + "crest_side", CubeListBuilder.create().mirror(left)
                            .texOffs(123, 10).addBox(left ? 0.0F : 0.0F, -3.25F, -0.75F, 0.0F, 3.25F, 2.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.55F * out, 0.28F * out));
        }
        crest.addOrReplaceChild("crest_front", CubeListBuilder.create()
                        .texOffs(67, 35).addBox(0.0F, -3.0F, -0.75F, 0.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -0.25F, 0.32F, 0.0F, 0.0F));
        crest.addOrReplaceChild("crest_back", CubeListBuilder.create()
                        .texOffs(71, 35).addBox(0.0F, -3.0F, -0.75F, 0.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.25F, -0.36F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(75, 35).addBox(-2.0F, -1.0F, -0.375F, 4.0F, 2.0F, 2.5F, new CubeDeformation(0.04F, 0.04F, -0.085F))
                        .texOffs(53, 35).addBox(-1.75F, -0.875F, 1.75F, 3.5F, 1.5F, 3.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(94, 40).addBox(-1.25F, -0.625F, 5.0F, 2.5F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offset(0.0F, 12.5F, 4.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 0).addBox(left ? 0.0F : -1.0F, -0.125F, 0.0F, 1.0F, 5.0F, 5.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(0, 40).addBox(left ? -0.1F : -0.9F, 0.25F, 4.5F, 1.0F, 4.0F, 4.0F, new CubeDeformation(-0.06F, 0.04F, 0.04F))
                            .texOffs(98, 35).addBox(left ? -0.225F : -0.775F, 0.5F, 7.5F, 1.0F, 2.0F, 2.5F, new CubeDeformation(-0.225F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(3.0F * out, 11.75F, -3.75F, -0.1F, -0.03F * out, -0.05F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 40).addBox(left ? 0.0F : -5.5F, -0.5F, -0.5F, 5.5F, 1.0F, 1.5F)
                            .texOffs(105, 35).addBox(left ? 0.0F : -5.5F, -0.25F, 1.0F, 5.5F, 0.5F, 3.0F, new CubeDeformation(0.04F))
                            .texOffs(82, 17).addBox(left ? 0.0F : -5.5F, 0.0F, 0.0F, 5.5F, 0.0F, 6.0F),
                    PartPose.offset(2.75F * out, 12.25F, -2.75F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 33).addBox(left ? -0.1F : -3.4F, -0.5F, -0.25F, 3.5F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                            .texOffs(31, 35).addBox(left ? 0.0F : -6.0F, 0.0F, 0.0F, 6.0F, 0.0F, 5.0F),
                    PartPose.offset(5.5F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 40).addBox(-1.0F, -1.5F, -1.25F, 2.0F, 3.0F, 2.5F, new CubeDeformation(0.04F))
                            .texOffs(45, 40).addBox(-0.5F, 1.15F, -0.5F, 1.0F, 4.5F, 1.0F, new CubeDeformation(-0.125F, -0.1F, -0.125F))
                            .texOffs(84, 33).addBox(-0.25F, 3.5F, 0.125F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                    PartPose.offset(1.5F * out, 18.0F, 0.5F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 35).addBox(-0.25F, 0.0F, -2.275F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.025F)),
                    PartPose.offsetAndRotation(0.0F, 5.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(59, 40).addBox(-0.25F, 0.0F, -2.65F, 0.5F, 0.5F, 3.0F, new CubeDeformation(0.04F, 0.04F, -0.11F)),
                    PartPose.offset(0.0F, 5.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 40).addBox(-0.25F, 0.0F, -2.2125F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.08F, 0.08F, -0.0075F)),
                    PartPose.offsetAndRotation(0.0F, 5.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 33).addBox(-0.25F, 0.0F, -1.3125F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.08F, 0.08F, -0.1075F)),
                    PartPose.offsetAndRotation(0.0F, 5.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
        }
        // The train: flat feathers (no thickness) fanning out from one root in three rows, the shorter ones over the longer.
        PartDefinition train = root.addOrReplaceChild("train", CubeListBuilder.create(), PartPose.offset(0.0F, TAIL_Y, TAIL_Z));
        row(train, "long_", LONG_FEATHERS, LONG_LENGTH, 0, 0, 0);
        row(train, "middle_", MIDDLE_FEATHERS, MIDDLE_LENGTH, LONG_FEATHERS, 62, 0);
        row(train, "short_", SHORT_FEATHERS, SHORT_LENGTH, LONG_FEATHERS + MIDDLE_FEATHERS, 31, 24);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A row of the train's feathers, lying over {@code under} others. */
    private static void row(PartDefinition train, String name, int count, float length, int under, int u, int v) {
        CubeListBuilder feather = CubeListBuilder.create().texOffs(u, v).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 0.0F, length);
        for (int i = 0; i < count; i++) {
            train.addOrReplaceChild(name + i, feather, PartPose.offset(0.0F, -LAYER_GAP * (under + layer(i, count)), 0.0F));
        }
    }

    /** Which layer a feather lies in, in its row, each its own: the middle ones on top, the outer ones underneath. */
    private static int layer(int index, int count) {
        float middle = (count - 1) / 2.0F;
        int rank = Math.round(Math.abs(index - middle) * 2.0F) - (index < middle ? 1 : 0);
        return count - 1 - rank;
    }

    /**
     * Spreads a row of the train's feathers to {@code spread} of a half circle, each between two of the long ones, rolled down over his
     * sides by {@code roll}, every other one turned by {@code shiver} and the rest the other way.
     */
    private static void spread(ModelPart[] row, float spread, float roll, float shiver) {
        for (int i = 0; i < row.length; i++) {
            float side = (2.0F * i - (row.length - 1)) / (LONG_FEATHERS - 1);
            row[i].yRot = side * SPREAD * spread + (i % 2 == 0 ? shiver : -shiver);
            float around = side * roll;
            row[i].zRot = around;
            row[i].x += Mth.sin(around) * FOLDED_CURVE;
            row[i].y += (1.0F - Mth.cos(around)) * FOLDED_CURVE;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(PeafowlEntity peafowl, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(PeafowlEntity peafowl, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // Long, stately steps.
        float step = limbSwing * 0.7F;
        rightLeg.xRot = Mth.cos(step) * 1.0F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.0F * limbSwingAmount;
        head.z -= Mth.sin(step * 2.0F) * 0.6F * limbSwingAmount;

        wings.flap(Mth.lerp(partialTick, peafowl.oFlapSpeed, peafowl.flapSpeed), Mth.lerp(partialTick, peafowl.oFlap, peafowl.flap));

        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        if (peafowl.isBaby()) {
            head.xScale = head.yScale = head.zScale = 1.2F;
        }

        boolean peacock = peafowl.isPeacock();
        train.visible = peacock;
        tail.visible = !peacock;
        tail.xRot = -0.25F;

        boolean roosting = peafowl.isRoosting() && !peafowl.isBaby();
        rightLeg.visible = !roosting;
        leftLeg.visible = !roosting;
        if (roosting) {
            body.y += ROOST_DROP;
            wings.move(0.0F, ROOST_DROP, 0.0F);
            head.y += ROOST_DROP + 1.0F;
            head.z += 1.0F;
            tail.y += ROOST_DROP;
            train.y += ROOST_DROP;
            tail.xRot = 0.4F;
        }
        if (!peacock) {
            return;
        }

        // The train: from a narrow bundle sloping to the ground (or hanging from the roost) to a raised, spread fan.
        float fan = peafowl.fanAmount(partialTick);
        float raised = Mth.sin(fan * Mth.HALF_PI);
        float spread = Mth.lerp(fan, FOLDED_SPREAD, 1.0F);
        train.xRot = Mth.lerp(raised, roosting ? TRAIN_ROOSTING : TRAIN_FOLDED, TRAIN_RAISED);
        // He rattles it now and then while it's up: a quick shiver through the feathers.
        float shiver = 0.0F;
        if (fan > 0.5F) {
            int phase = peafowl.tickCount % 30;
            shiver = phase < 8 ? Mth.sin((peafowl.tickCount + partialTick) * 3.1F) * 0.035F * (8 - phase) / 8.0F : 0.0F;
        }
        float roll = FOLDED_ROLL * (1.0F - fan);
        spread(longFeathers, spread, roll, shiver);
        spread(middleFeathers, spread, roll, -shiver);
        spread(shortFeathers, spread, roll, shiver);
        // Showing off: wings held a little out and down, the head up and back.
        if (fan > 0.0F) {
            wings.droop(fan * 0.25F);
            wings.move(0.0F, fan * 0.5F, 0.0F);
            head.z += fan * 0.8F;
            head.xRot -= fan * 0.15F;
        }
    }
}
