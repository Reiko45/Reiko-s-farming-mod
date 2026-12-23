package io.github.reiko45.reikosfarming.client;


import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.AlligatorEntity;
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
 * An alligator: a long, low, armoured body with rows of scutes standing up along its back, four short legs sprawled out at
 * its sides, a broad flat head with its eyes on bumps on top and a long rounded snout, a lower jaw hinged under it, and a
 * long tail in three pieces, thick at the root and flattened to a crest at the tip.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It walks with its legs going in diagonal pairs and its
 * body and tail swinging side to side; in the water it folds its legs back along its sides and sweeps itself along with its
 * tail; basking it lies flat with its legs out and its jaws wide open; and it snaps its jaws as it bites. A hatchling is the
 * same model drawn small, with a bigger head. Texture 256x144, drawn twice as fine as usual.
 */
public class AlligatorModel extends HierarchicalModel<AlligatorEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("alligator"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailTip;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontFoot;
    private final ModelPart leftFrontFoot;
    private final ModelPart rightHindFoot;
    private final ModelPart leftHindFoot;

    public AlligatorModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.tail = body.getChild("tail");
        this.tailMiddle = tail.getChild("middle");
        this.tailTip = tailMiddle.getChild("tip");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontFoot = rightFrontLeg.getChild("right_front_foot");
        this.leftFrontFoot = leftFrontLeg.getChild("left_front_foot");
        this.rightHindFoot = rightHindLeg.getChild("right_hind_foot");
        this.leftHindFoot = leftHindLeg.getChild("left_hind_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(24, 42).addBox(-3.75F, -2.0F, -8.4F, 7.5F, 4.5F, 4.0F, new CubeDeformation(-0.05F, -0.1F, -0.2F))
                        .texOffs(0, 0).addBox(-4.75F, -2.3F, -5.4F, 9.5F, 5.0F, 11.0F, new CubeDeformation(-0.15F, 0.0F, 0.0F))
                        .texOffs(67, 42).addBox(-4.0F, -1.95F, 4.85F, 8.0F, 4.5F, 3.5F, new CubeDeformation(-0.2F, -0.05F, -0.15F))
                        .texOffs(41, 0).addBox(-3.5F, -2.8F, -7.35F, 7.0F, 1.0F, 14.5F, new CubeDeformation(-0.1F, 0.0F, -0.15F))
                        .texOffs(84, 0).addBox(-2.4F, -3.6F, -7.0F, 0.0F, 1.5F, 14.0F, SIDE_FACE)
                        .texOffs(0, 16).addBox(-0.8F, -3.6F, -7.0F, 0.0F, 1.5F, 14.0F, SIDE_FACE)
                        .texOffs(28, 16).addBox(0.8F, -3.6F, -7.0F, 0.0F, 1.5F, 14.0F, SIDE_FACE)
                        .texOffs(56, 16).addBox(2.4F, -3.6F, -7.0F, 0.0F, 1.5F, 14.0F, SIDE_FACE),
                PartPose.offset(0.0F, 18.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 32).addBox(-3.5F, -2.35F, -4.4F, 7.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.15F, -0.2F))
                        .texOffs(59, 51).addBox(-4.0F, -1.05F, -3.7F, 8.0F, 2.5F, 4.0F, new CubeDeformation(-0.2F, -0.05F, -0.1F))
                        .texOffs(39, 59).addBox(-2.75F, -2.75F, -2.7F, 5.5F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.15F, -0.1F))
                        .texOffs(21, 59).addBox(-3.0F, -3.7F, -3.95F, 2.0F, 2.0F, 2.5F, new CubeDeformation(-0.05F, -0.15F, -0.1F))
                        .texOffs(30, 59).addBox(1.0F, -3.7F, -3.95F, 2.0F, 2.0F, 2.5F, new CubeDeformation(-0.05F, -0.15F, -0.1F))
                        .texOffs(83, 51).addBox(-3.0F, -1.0F, -7.8F, 6.0F, 2.5F, 4.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                        .texOffs(39, 51).addBox(-2.5F, -0.55F, -12.1F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.05F, -0.0F, -0.15F))
                        .texOffs(56, 59).addBox(-2.0F, -0.55F, -12.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.15F, 0.0F))
                        .texOffs(66, 59).addBox(-1.0F, -1.1F, -12.2F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(110, 27).addBox(-1.0F, -1.2F, -7.6F, 2.0F, 0.5F, 4.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(78, 32).addBox(-2.52F, 1.2F, -11.7F, 0.0F, 1.0F, 7.6F, SIDE_FACE)
                        .texOffs(94, 32).addBox(2.52F, 1.2F, -11.7F, 0.0F, 1.0F, 7.6F, SIDE_FACE)
                        .texOffs(102, 26).addBox(-1.8F, 1.2F, -12.45F, 3.6F, 1.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -0.5F, -8.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 42).addBox(-2.5F, -0.25F, -9.7F, 5.0F, 1.5F, 7.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(74, 59).addBox(-2.0F, -0.02F, -10.3F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F))
                        .texOffs(0, 59).addBox(-3.25F, -0.2F, -3.2F, 6.5F, 1.5F, 4.0F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(0, 51).addBox(-2.1F, -0.9F, -9.4F, 0.0F, 1.0F, 6.4F, SIDE_FACE)
                        .texOffs(13, 51).addBox(2.1F, -0.9F, -9.4F, 0.0F, 1.0F, 6.4F, SIDE_FACE),
                PartPose.offset(0.0F, 1.5F, -2.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(56, 32).addBox(-3.0F, -1.7F, -0.5F, 6.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(47, 42).addBox(-2.75F, -1.7F, 3.75F, 5.5F, 4.0F, 4.5F, new CubeDeformation(-0.15F, -0.2F, -0.15F))
                        .texOffs(112, 0).addBox(-1.6F, -3.0F, 0.0F, 0.0F, 1.6F, 8.0F, SIDE_FACE)
                        .texOffs(102, 16).addBox(1.6F, -3.0F, 0.0F, 0.0F, 1.6F, 8.0F, SIDE_FACE),
                PartPose.offset(0.0F, -0.5F, 7.5F));
        PartDefinition middle = tail.addOrReplaceChild("middle", CubeListBuilder.create()
                        .texOffs(90, 42).addBox(-2.25F, -1.75F, -0.25F, 4.5F, 3.5F, 4.5F, new CubeDeformation(-0.15F, -0.05F, -0.05F))
                        .texOffs(108, 42).addBox(-1.75F, -1.5F, 3.65F, 3.5F, 3.0F, 4.5F, new CubeDeformation(-0.05F, 0.0F, -0.15F))
                        .texOffs(0, 32).addBox(-0.9F, -3.0F, 0.0F, 0.0F, 1.6F, 8.0F, SIDE_FACE)
                        .texOffs(16, 32).addBox(0.9F, -3.0F, 0.0F, 0.0F, 1.6F, 8.0F, SIDE_FACE),
                PartPose.offset(0.0F, 0.5F, 7.5F));
        middle.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(103, 51).addBox(-1.25F, -1.5F, -0.2F, 2.5F, 2.5F, 4.0F, new CubeDeformation(0.05F))
                        .texOffs(112, 10).addBox(-1.0F, -1.3F, 3.3F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(118, 22).addBox(-0.75F, -1.1F, 6.75F, 1.5F, 1.5F, 2.5F, new CubeDeformation(-0.2F, -0.1F, -0.05F))
                        .texOffs(84, 16).addBox(0.0F, -3.1F, 0.0F, 0.0F, 2.0F, 8.6F, SIDE_FACE),
                PartPose.offset(0.0F, 0.5F, 7.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 51).addBox(-1.5F, -1.25F, -1.75F, 3.0F, 4.0F, 3.5F, new CubeDeformation(0.0F, -0.05F, -0.15F))
                            .texOffs(118, 16).addBox(-1.25F, 2.15F, -1.25F, 2.5F, 3.0F, 2.5F, new CubeDeformation(-0.1F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(4.0F * out, 0.5F, -5.0F, 0.0F, 0.0F, -0.55F * out));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 27).addBox(-1.5F, -0.175F, -2.25F, 3.0F, 1.5F, 3.5F, new CubeDeformation(-0.1F, -0.175F, -0.15F))
                            .texOffs(124, 10).addBox(left ? 0.85F : -1.35F, 0.65F, -2.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                            .texOffs(124, 12).addBox(left ? 0.1167F : -0.6167F, 0.65F, -2.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                            .texOffs(124, 14).addBox(left ? -0.6167F : 0.1167F, 0.65F, -2.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                            .texOffs(122, 27).addBox(left ? -1.35F : 0.85F, 0.65F, -2.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 4.5F, 0.0F, 0.0F, 0.0F, 0.55F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 32).addBox(-1.75F, -1.4F, -2.0F, 3.5F, 4.5F, 4.0F, new CubeDeformation(-0.05F, -0.2F, -0.2F))
                            .texOffs(116, 51).addBox(-1.25F, 2.15F, -1.25F, 2.5F, 3.0F, 2.5F, new CubeDeformation(-0.1F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(4.0F * out, 0.5F, 5.5F, 0.0F, 0.0F, -0.55F * out));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(97, 27).addBox(-1.5F, -0.175F, -2.25F, 3.0F, 1.5F, 3.5F, new CubeDeformation(-0.1F, -0.175F, -0.15F))
                            .texOffs(125, 27).addBox(left ? 0.85F : -1.35F, 0.65F, -2.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                            .texOffs(122, 29).addBox(left ? 0.1167F : -0.6167F, 0.65F, -2.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                            .texOffs(125, 29).addBox(left ? -0.6167F : 0.1167F, 0.65F, -2.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                            .texOffs(125, 32).addBox(left ? -1.35F : 0.85F, 0.65F, -2.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 4.5F, 0.0F, 0.0F, 0.0F, 0.55F * out));
        }
        return LayerDefinition.create(mesh, 128, 72);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(AlligatorEntity gator, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.3F;

        float step = limbSwing * 0.9F;
        float swing = Math.min(1.0F, limbSwingAmount * 1.5F);
        // The tail always sways a little, slower when it lies still.
        float sway = Mth.sin(ageInTicks * 0.05F) * 0.05F;
        if (gator.isInWater()) {
            // Swimming: legs folded back along its sides, the tail sweeping it along.
            float sweep = Mth.sin(ageInTicks * 0.3F) * (0.15F + swing * 0.25F);
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.xRot = 1.3F;
                leg.zRot *= 0.3F;
            }
            tail.yRot = sweep;
            tailMiddle.yRot = sweep * 1.4F;
            tailTip.yRot = sweep * 1.8F;
            body.yRot = -sweep * 0.2F;
        } else {
            // Walking: diagonal pairs of legs, the body and tail swinging side to side with each stride.
            rightFrontLeg.xRot = Mth.cos(step) * 0.8F * swing;
            leftHindLeg.xRot = Mth.cos(step) * 0.8F * swing;
            leftFrontLeg.xRot = Mth.cos(step + Mth.PI) * 0.8F * swing;
            rightHindLeg.xRot = Mth.cos(step + Mth.PI) * 0.8F * swing;
            float wiggle = Mth.sin(step) * 0.12F * swing;
            body.yRot = wiggle;
            tail.yRot = -wiggle * 1.5F + sway;
            tailMiddle.yRot = -wiggle + sway;
            tailTip.yRot = -wiggle * 0.5F + sway;
        }

        if (gator.isBasking()) {
            // Lying flat out on the bank, legs splayed and jaws wide open to cool off.
            body.y += 2.5F;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.zRot *= 2.2F;
            }
            rightFrontLeg.yRot = 0.4F;
            leftFrontLeg.yRot = -0.4F;
            rightHindLeg.yRot = -0.4F;
            leftHindLeg.yRot = 0.4F;
            jaw.xRot = 0.55F;
            head.xRot = -0.1F;
        }
        // However far its legs splay, its feet stay flat on the ground.
        rightFrontFoot.zRot = -rightFrontLeg.zRot;
        leftFrontFoot.zRot = -leftFrontLeg.zRot;
        rightHindFoot.zRot = -rightHindLeg.zRot;
        leftHindFoot.zRot = -leftHindLeg.zRot;

        // A bite: the jaws gape and slam shut.
        if (attackTime > 0.0F) {
            jaw.xRot = Mth.sin(attackTime * Mth.PI) * 0.9F;
            head.xRot -= Mth.sin(attackTime * Mth.PI) * 0.2F;
        }

        // A hatchling: a big head on a little body.
        if (young) {
            head.xScale = 1.5F;
            head.yScale = 1.5F;
            head.zScale = 1.3F;
        }
    }
}
