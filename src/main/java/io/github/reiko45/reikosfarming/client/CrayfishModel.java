package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crayfish.CrayfishEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A crayfish: a grained carapace with a pointed rostrum and two stalked eyes, a jointed tail ending in a fan, a big claw
 * held out to each side of the head, four pairs of thin walking legs, and two long antennae sweeping back. Its legs ripple
 * as it walks, its claws open and close, and its antennae feel about. Texture 96x96, drawn three times as fine as usual.
 */
public class CrayfishModel extends HierarchicalModel<CrayfishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("crayfish"), "main");
    /** How many pairs of walking legs it has. */
    private static final int LEGS = 4;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart tailEnd;
    private final ModelPart rightClaw;
    private final ModelPart leftClaw;
    private final ModelPart rightFinger;
    private final ModelPart leftFinger;
    private final ModelPart rightAntenna;
    private final ModelPart leftAntenna;
    private final ModelPart[] rightLegs = new ModelPart[LEGS];
    private final ModelPart[] leftLegs = new ModelPart[LEGS];

    public CrayfishModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.tail = body.getChild("tail");
        this.tailEnd = tail.getChild("tail_end");
        this.rightClaw = body.getChild("right_claw");
        this.leftClaw = body.getChild("left_claw");
        this.rightFinger = rightClaw.getChild("right_hand").getChild("right_finger");
        this.leftFinger = leftClaw.getChild("left_hand").getChild("left_finger");
        this.rightAntenna = body.getChild("right_antenna");
        this.leftAntenna = body.getChild("left_antenna");
        for (int i = 0; i < LEGS; i++) {
            rightLegs[i] = body.getChild("right_leg_" + i);
            leftLegs[i] = body.getChild("left_leg_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.6667F, -1.6F, -2.45F, 3.3333F, 3.0F, 5.0F, new CubeDeformation(-0.0167F, -0.15F, -0.15F))
                        .texOffs(0, 8).addBox(-2.0F, -0.9F, -1.75F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.05F))
                        .texOffs(17, 0).addBox(-1.1667F, -1.8333F, -1.8F, 2.3333F, 0.6667F, 4.0F, new CubeDeformation(-0.0667F, -0.0833F, 0.0F))
                        .texOffs(9, 14).addBox(-1.3333F, -1.1F, -3.3167F, 2.6667F, 2.0F, 1.3333F, new CubeDeformation(-0.1333F, -0.05F, -0.0167F))
                        .texOffs(7, 22).addBox(-0.5F, -1.4333F, -4.0F, 1.0F, 0.6667F, 2.0F, new CubeDeformation(0.05F, -0.0333F, 0.05F))
                        .texOffs(28, 12).addBox(-0.3333F, -1.4583F, -4.8F, 0.6667F, 0.6667F, 1.0F, new CubeDeformation(-0.1133F, -0.1583F, 0.0F))
                        .texOffs(16, 12).addBox(-1.45F, -1.9F, -3.7F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F))
                        .texOffs(20, 12).addBox(0.45F, -1.9F, -3.7F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F))
                        .texOffs(27, 28).addBox(-1.2333F, -1.3833F, -3.4833F, 0.6667F, 0.6667F, 0.6667F, new CubeDeformation(-0.1333F, -0.0833F, -0.0833F))
                        .texOffs(24, 30).addBox(0.5667F, -1.3833F, -3.4833F, 0.6667F, 0.6667F, 0.6667F, new CubeDeformation(-0.1333F, -0.0833F, -0.0833F))
                        .texOffs(29, 5).addBox(-0.5167F, 0.1167F, -3.9F, 0.3333F, 0.6667F, 1.0F, new CubeDeformation(-0.0167F, -0.0833F, -0.1F))
                        .texOffs(0, 28).addBox(0.1833F, 0.1167F, -3.9F, 0.3333F, 0.6667F, 1.0F, new CubeDeformation(-0.0167F, -0.0833F, -0.1F))
                        .texOffs(12, 25).addBox(-0.4667F, -0.9967F, -5.2F, 0.3333F, 0.3333F, 2.0F, new CubeDeformation(-0.0967F, -0.0967F, 0.0F))
                        .texOffs(17, 25).addBox(0.1333F, -0.9967F, -5.2F, 0.3333F, 0.3333F, 2.0F, new CubeDeformation(-0.0967F, -0.0967F, 0.0F)),
                PartPose.offset(0.0F, 21.6F, -0.5F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(16, 8).addBox(-1.6667F, -1.075F, -0.3417F, 3.3333F, 2.0F, 1.3333F, new CubeDeformation(-0.1167F, -0.025F, -0.1417F))
                        .texOffs(0, 14).addBox(-1.5F, -1.05F, 0.6583F, 3.0F, 2.0F, 1.3333F, new CubeDeformation(-0.08F, -0.1F, -0.0917F))
                        .texOffs(7, 18).addBox(-1.6F, 0.4F, 0.0F, 0.0F, 0.9F, 1.9F, SIDE_FACE)
                        .texOffs(11, 18).addBox(1.6F, 0.4F, 0.0F, 0.0F, 0.9F, 1.9F, SIDE_FACE),
                PartPose.offset(0.0F, -0.2F, 2.3F));
        PartDefinition tailEnd = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(15, 18).addBox(-1.3333F, -0.8833F, -0.15F, 2.6667F, 1.6667F, 1.0F, new CubeDeformation(-0.0333F, 0.0167F, 0.05F))
                        .texOffs(23, 18).addBox(-1.1667F, -0.8833F, 0.75F, 2.3333F, 1.6667F, 1.0F, new CubeDeformation(-0.0667F, -0.1333F, 0.0F)),
                PartPose.offset(0.0F, 0.1F, 1.8F));
        PartDefinition fan = tailEnd.addOrReplaceChild("fan", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-0.6667F, -0.5083F, -0.1F, 1.3333F, 0.6667F, 2.0F, new CubeDeformation(-0.0167F, -0.1583F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, 1.6F, -0.1F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            fan.addOrReplaceChild(side + "lobe", CubeListBuilder.create().mirror(left)
                            .texOffs(21, 22).addBox(left ? -0.2167F : -1.1167F, -0.1667F, -0.05F, 1.3333F, 0.3333F, 2.0F,
                                    new CubeDeformation(-0.1167F, -0.0167F, -0.05F)),
                    PartPose.offsetAndRotation(0.5F * out, -0.1F, 0.0F, 0.0F, 0.42F * out, -0.06F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            fan.addOrReplaceChild(side + "outer_lobe", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 25).addBox(left ? -0.1F : -0.9F, -0.1567F, -0.1F, 1.0F, 0.3333F, 2.0F, new CubeDeformation(0.0F, -0.0367F, -0.1F)),
                    PartPose.offsetAndRotation(0.7F * out, 0.0F, -0.1F, 0.0F, 0.95F * out, -0.1F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition claw = body.addOrReplaceChild(side + "claw", CubeListBuilder.create().mirror(left)
                            .texOffs(17, 5).addBox(-0.5F, -0.5F, -1.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.05F))
                            .texOffs(6, 25).addBox(-0.6667F, -0.5F, -2.7167F, 1.3333F, 1.0F, 1.3333F, new CubeDeformation(-0.1167F, 0.0F, -0.0167F)),
                    PartPose.offsetAndRotation(1.4F * out, 0.6F, -2.0F, 0.0F, -0.45F * out, 0.0F));
            PartDefinition hand = claw.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 12).addBox(-0.5F, -0.5F, -0.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F))
                            .texOffs(17, 14).addBox(-1.0F, -0.6667F, -2.2F, 2.0F, 1.3333F, 2.0F, new CubeDeformation(-0.05F, -0.0667F, 0.0F))
                            .texOffs(13, 22).addBox(-1.1667F, -0.5F, -1.8667F, 2.3333F, 1.0F, 1.3333F, new CubeDeformation(-0.0667F, -0.05F, -0.0667F))
                            .texOffs(23, 5).addBox(left ? 0.05F : -1.05F, -0.5F, -3.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.03F, -0.1F))
                            .texOffs(28, 22).addBox(left ? 0.2167F : -0.8833F, -0.3333F, -4.4F, 0.6667F, 0.6667F, 1.0F,
                                    new CubeDeformation(-0.0833F, -0.0333F, -0.1F))
                            .texOffs(30, 0).addBox(left ? -0.1367F : -0.1967F, -0.3333F, -3.5333F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.1333F))
                            .texOffs(30, 2).addBox(left ? -0.1367F : -0.1967F, -0.3333F, -2.8333F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.1333F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -2.8F, 0.0F, 0.5F * out, 0.0F));
            hand.addOrReplaceChild(side + "finger", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 8).addBox(-0.5F, -0.5F, -1.75F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.12F, -0.05F))
                            .texOffs(22, 25).addBox(left ? -0.1583F : -0.5083F, -0.3333F, -2.4F, 0.6667F, 0.6667F, 1.0F,
                                    new CubeDeformation(-0.1083F, -0.0533F, -0.1F)),
                    PartPose.offset(-0.55F * out, 0.0F, -2.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "antenna", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 25).addBox(-0.3333F, -0.3333F, -0.8F, 0.6667F, 0.6667F, 1.0F, new CubeDeformation(-0.1333F, -0.1333F, -0.1F))
                            .texOffs(25, 14).addBox(-0.1667F, -0.1667F, -3.5F, 0.3333F, 0.3333F, 3.0F, new CubeDeformation(-0.0467F, -0.0467F, -0.1F))
                            .texOffs(0, 18).addBox(-0.1667F, -0.1667F, -6.25F, 0.3333F, 0.3333F, 3.0F, new CubeDeformation(-0.0967F, -0.0967F, -0.05F)),
                    PartPose.offsetAndRotation(0.6F * out, -0.8F, -3.6F, -0.25F, -0.55F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg0 = body.addOrReplaceChild(side + "leg_0", CubeListBuilder.create().mirror(left)
                            .texOffs(3, 28).addBox(left ? -0.25F : -1.75F, -0.3333F, -0.3333F, 2.0F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.05F, -0.1133F, -0.1133F)),
                    PartPose.offset(1.6F * out, 1.2F, -1.8F));
            leg0.addOrReplaceChild(side + "shin_0", CubeListBuilder.create().mirror(left)
                            .texOffs(9, 28).addBox(left ? -0.25F : -1.75F, -0.3333F, -0.3333F, 2.0F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.15F, -0.1633F, -0.1633F)),
                    PartPose.offsetAndRotation(1.6F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.35F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg1 = body.addOrReplaceChild(side + "leg_1", CubeListBuilder.create().mirror(left)
                            .texOffs(15, 28).addBox(left ? -0.25F : -1.75F, -0.3333F, -0.3333F, 2.0F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.05F, -0.1133F, -0.1133F)),
                    PartPose.offset(1.6F * out, 1.2F, -0.6F));
            leg1.addOrReplaceChild(side + "shin_1", CubeListBuilder.create().mirror(left)
                            .texOffs(21, 28).addBox(left ? -0.25F : -1.75F, -0.3333F, -0.3333F, 2.0F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.15F, -0.1633F, -0.1633F)),
                    PartPose.offsetAndRotation(1.6F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.35F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg2 = body.addOrReplaceChild(side + "leg_2", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 30).addBox(left ? -0.25F : -1.75F, -0.3333F, -0.3333F, 2.0F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.05F, -0.1133F, -0.1133F)),
                    PartPose.offset(1.6F * out, 1.2F, 0.6F));
            leg2.addOrReplaceChild(side + "shin_2", CubeListBuilder.create().mirror(left)
                            .texOffs(6, 30).addBox(left ? -0.25F : -1.75F, -0.3333F, -0.3333F, 2.0F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.15F, -0.1633F, -0.1633F)),
                    PartPose.offsetAndRotation(1.6F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.35F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg3 = body.addOrReplaceChild(side + "leg_3", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 30).addBox(left ? -0.25F : -1.75F, -0.3333F, -0.3333F, 2.0F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.05F, -0.1133F, -0.1133F)),
                    PartPose.offset(1.6F * out, 1.2F, 1.8F));
            leg3.addOrReplaceChild(side + "shin_3", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 30).addBox(left ? -0.25F : -1.75F, -0.3333F, -0.3333F, 2.0F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.15F, -0.1633F, -0.1633F)),
                    PartPose.offsetAndRotation(1.6F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.35F * out));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CrayfishEntity crayfish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // The legs ripple front to back as it walks, each pair a step behind the one before, and splay down to the ground.
        float walk = Math.min(1.0F, limbSwingAmount * 1.6F);
        for (int i = 0; i < LEGS; i++) {
            float phase = limbSwing * 2.2F + i * 1.3F;
            float swing = Mth.cos(phase) * 0.45F * walk;
            float lift = Math.max(0.0F, Mth.sin(phase)) * 0.3F * walk;
            rightLegs[i].yRot = swing;
            leftLegs[i].yRot = -swing;
            rightLegs[i].zRot = -0.55F + lift;
            leftLegs[i].zRot = 0.55F - lift;
        }
        // The claws sway as it goes, and open and close now and then as it picks at the bottom.
        float sway = Mth.sin(ageInTicks * 0.08F) * 0.06F + Mth.cos(limbSwing * 1.1F) * 0.1F * walk;
        rightClaw.yRot -= sway;
        leftClaw.yRot += sway;
        rightClaw.xRot = -0.05F + Mth.sin(ageInTicks * 0.05F) * 0.05F;
        leftClaw.xRot = -0.05F + Mth.sin(ageInTicks * 0.05F + 1.0F) * 0.05F;
        float pinch = Math.max(0.0F, Mth.sin(ageInTicks * 0.11F)) * 0.45F;
        rightFinger.yRot = -pinch;
        leftFinger.yRot = pinch;
        // The antennae feel about, slowly and out of step.
        rightAntenna.yRot += Mth.sin(ageInTicks * 0.09F) * 0.15F;
        leftAntenna.yRot += Mth.sin(ageInTicks * 0.09F + 2.1F) * 0.15F;
        rightAntenna.xRot += Mth.cos(ageInTicks * 0.07F) * 0.08F;
        leftAntenna.xRot += Mth.cos(ageInTicks * 0.07F + 1.3F) * 0.08F;
        // The tail held a little curled down, flicking under when it bolts (a negative turn about x brings its tip down).
        float curl = crayfish.getDeltaMovement().horizontalDistanceSqr() > 0.004 && walk > 0.6F ? 0.35F : 0.0F;
        tail.xRot = -(0.08F + curl + Mth.sin(ageInTicks * 0.06F) * 0.03F);
        tailEnd.xRot = -(0.1F + curl);
    }
}
