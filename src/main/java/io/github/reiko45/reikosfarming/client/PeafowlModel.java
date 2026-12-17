package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.peafowl.PeafowlEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A peafowl: a long body on long legs, a slender neck, a small head with its crest of fan-tipped feathers, wings folded along
 * its sides, and, on a peacock, the train: two rows of long eyed feathers (13 long, 12 shorter ones laid over them).
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Each train feather is a flat panel, its eyed face up as it
 * trails behind him and turned to the front when he raises it: the train's root tips from sloping down to the ground to
 * standing up behind him, and the feathers spread from a narrow bundle into a half circle. The panels sit a hair apart so they
 * don't flicker where they cross, and are drawn one-sided (a culled render type) so their two faces don't fight either.
 * A peahen and a chick have a short plain tail instead.
 */
public class PeafowlModel extends HierarchicalModel<PeafowlEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("peafowl"), "main");

    /** The train's long feathers and the shorter ones over them. */
    static final int LONG_FEATHERS = 13;
    static final int SHORT_FEATHERS = 12;
    static final int LONG_LENGTH = 24;
    static final int SHORT_LENGTH = 16;
    /** How far the outermost feathers spread either side, in radians: a half circle, nearly. */
    private static final float SPREAD = 1.45F;
    /** How much of that spread a folded train keeps. */
    private static final float FOLDED_SPREAD = 0.2F;
    /** How far a folded train's outermost feathers roll down over its sides, so it lies as a rounded bundle, not a flat strip. */
    private static final float FOLDED_ROLL = 0.8F;
    /** The train's root: sloping down to the ground behind him, hanging down from a roost, or raised up nearly straight. */
    private static final float TRAIN_FOLDED = -0.42F;
    private static final float TRAIN_ROOSTING = -1.25F;
    private static final float TRAIN_RAISED = 1.38F;
    /** How far apart (in pixels) the feathers lie, so they don't flicker where they cross. */
    private static final float LAYER_GAP = 0.03F;

    private static final float BODY_Y = 15.0F;
    private static final float HEAD_Y = 13.0F;
    private static final float HEAD_Z = -4.0F;
    private static final float WING_Y = 12.0F;
    private static final float WING_Z = -3.5F;
    private static final float LEG_Y = 18.0F;
    private static final float LEG_Z = 0.5F;
    private static final float TAIL_Y = 12.5F;
    private static final float TAIL_Z = 4.5F;
    /** How far it sinks when it roosts, legs tucked away. */
    private static final float ROOST_DROP = 5.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart tail;
    private final ModelPart train;
    private final ModelPart[] longFeathers = new ModelPart[LONG_FEATHERS];
    private final ModelPart[] shortFeathers = new ModelPart[SHORT_FEATHERS];
    private float partialTick;

    public PeafowlModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.tail = root.getChild("tail");
        this.train = root.getChild("train");
        for (int i = 0; i < LONG_FEATHERS; i++) {
            longFeathers[i] = train.getChild("long_" + i);
        }
        for (int i = 0; i < SHORT_FEATHERS; i++) {
            shortFeathers[i] = train.getChild("short_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 6.0F, 10.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The long neck, the head, the beak, and the crest: a little fan of feathers standing on top.
                        .texOffs(34, 0).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 7.0F, 2.0F)
                        .texOffs(44, 0).addBox(-1.5F, -8.5F, -2.0F, 3.0F, 3.0F, 4.0F)
                        .texOffs(58, 0).addBox(-0.5F, -7.0F, -4.0F, 1.0F, 1.0F, 2.0F)
                        .texOffs(58, 4).addBox(0.0F, -11.5F, -1.5F, 0.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, HEAD_Y, HEAD_Z));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 5.0F, 8.0F),
                PartPose.offset(-3.0F, WING_Y, WING_Z));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 16).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 5.0F, 8.0F),
                PartPose.offset(3.0F, WING_Y, WING_Z));
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(20, 16).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(24, 16).addBox(-1.0F, 5.0F, -2.0F, 2.0F, 1.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().mirror()
                .texOffs(20, 16).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(24, 16).addBox(-1.0F, 5.0F, -2.0F, 2.0F, 1.0F, 3.0F);
        root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.5F, LEG_Y, LEG_Z));
        root.addOrReplaceChild("left_leg", mirroredLeg, PartPose.offset(1.5F, LEG_Y, LEG_Z));
        // A peahen's (and a chick's) short tail.
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(36, 16).addBox(-2.0F, -1.0F, 0.0F, 4.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, TAIL_Y, TAIL_Z));
        // The train: flat feathers (no thickness) fanning out from one root, the shorter row a little in front.
        PartDefinition train = root.addOrReplaceChild("train", CubeListBuilder.create(), PartPose.offset(0.0F, TAIL_Y, TAIL_Z));
        for (int i = 0; i < LONG_FEATHERS; i++) {
            train.addOrReplaceChild("long_" + i, CubeListBuilder.create()
                            .texOffs(0, 32).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 0.0F, LONG_LENGTH),
                    PartPose.offset(0.0F, -LAYER_GAP * layer(i, LONG_FEATHERS), 0.0F));
        }
        for (int i = 0; i < SHORT_FEATHERS; i++) {
            train.addOrReplaceChild("short_" + i, CubeListBuilder.create()
                            .texOffs(64, 32).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 0.0F, SHORT_LENGTH),
                    PartPose.offset(0.0F, -LAYER_GAP * (LONG_FEATHERS + layer(i, SHORT_FEATHERS)), 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Which layer a feather lies in, in its row, each its own: the middle ones on top, the outer ones underneath. */
    static int layer(int index, int count) {
        float middle = (count - 1) / 2.0F;
        int rank = Math.round(Math.abs(index - middle) * 2.0F) - (index < middle ? 1 : 0);
        return count - 1 - rank;
    }

    /** Where a feather points when the train is spread, in radians either side of straight back. */
    private static float spread(int index, int count, float outermost) {
        return count == 1 ? 0.0F : -outermost + 2.0F * outermost * index / (count - 1);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(PeafowlEntity peafowl, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    /** {@code ageInTicks} carries the wing flap, as for hens (see {@link PeafowlRenderer#getBob}). */
    @Override
    public void setupAnim(PeafowlEntity peafowl, float limbSwing, float limbSwingAmount, float flap, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // Long, stately steps.
        float step = limbSwing * 0.7F;
        rightLeg.xRot = Mth.cos(step) * 1.0F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.0F * limbSwingAmount;
        head.z -= Mth.sin(step * 2.0F) * 0.6F * limbSwingAmount;

        rightWing.zRot = flap;
        leftWing.zRot = -flap;

        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;

        boolean peacock = peafowl.isPeacock();
        train.visible = peacock;
        tail.visible = !peacock;
        tail.xRot = -0.25F;

        boolean roosting = peafowl.isRoosting() && !peafowl.isBaby();
        rightLeg.visible = !roosting;
        leftLeg.visible = !roosting;
        if (roosting) {
            body.y += ROOST_DROP;
            rightWing.y += ROOST_DROP;
            leftWing.y += ROOST_DROP;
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
        for (int i = 0; i < LONG_FEATHERS; i++) {
            float side = spread(i, LONG_FEATHERS, 1.0F);
            longFeathers[i].yRot = side * SPREAD * spread + shiver * (i % 2 == 0 ? 1.0F : -1.0F);
            longFeathers[i].zRot = side * roll;
        }
        float shortOutermost = (float) (SHORT_FEATHERS - 1) / (LONG_FEATHERS - 1);
        for (int i = 0; i < SHORT_FEATHERS; i++) {
            float side = spread(i, SHORT_FEATHERS, shortOutermost);
            shortFeathers[i].yRot = side * SPREAD * spread - shiver * (i % 2 == 0 ? 1.0F : -1.0F);
            shortFeathers[i].zRot = side * roll;
        }
        // Showing off: wings held a little out and down, the head up and back.
        if (fan > 0.0F) {
            rightWing.zRot = Math.max(rightWing.zRot, fan * 0.25F);
            leftWing.zRot = Math.min(leftWing.zRot, -fan * 0.25F);
            rightWing.y += fan * 0.5F;
            leftWing.y += fan * 0.5F;
            head.z += fan * 0.8F;
            head.xRot -= fan * 0.15F;
        }
    }
}
