package io.github.reiko45.reikosfarming.client;


import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.BadgerEntity;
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
 * A badger: a long, low, broad body on short black legs, grizzled grey above and black beneath, a striped wedge of a face
 * with a pig-like nose, little white-tipped ears and a short stubby tail. It shuffles along low to the ground, puts its nose
 * down and scratches at the earth with its forepaws to snuffle, and sleeps flat on its belly, head turned back along its side
 * and tail tucked round. Texture 128x112, drawn twice as fine as usual.
 */
public class BadgerModel extends HierarchicalModel<BadgerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("badger"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public BadgerModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.tail = body.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 13).addBox(-3.0F, -2.65F, -6.2F, 6.0F, 5.5F, 5.0F, new CubeDeformation(0.0F, -0.05F, -0.2F))
                        .texOffs(0, 0).addBox(-3.5F, -3.1F, -2.0F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.05F, -0.05F, 0.05F))
                        .texOffs(12, 32).addBox(-3.0F, -2.7F, 4.6F, 6.0F, 5.0F, 1.5F, new CubeDeformation(-0.2F, -0.1F, 0.0F))
                        .texOffs(20, 24).addBox(-2.75F, -3.6F, -1.75F, 5.5F, 1.0F, 6.5F, new CubeDeformation(-0.15F, -0.1F, -0.15F))
                        .texOffs(27, 32).addBox(-2.5F, -3.2F, -5.75F, 5.0F, 1.0F, 4.5F, new CubeDeformation(-0.15F, -0.05F, -0.1F))
                        .texOffs(28, 0).addBox(-2.75F, 2.3F, -5.2F, 5.5F, 1.0F, 10.0F, new CubeDeformation(-0.15F, -0.1F, -0.2F))
                        .texOffs(22, 13).addBox(-3.6F, 0.4F, -1.8F, 0.0F, 2.6F, 6.6F, SIDE_FACE)
                        .texOffs(50, 13).addBox(-3.1F, 0.4F, -5.8F, 0.0F, 2.6F, 4.4F, SIDE_FACE)
                        .texOffs(36, 13).addBox(3.6F, 0.4F, -1.8F, 0.0F, 2.6F, 6.6F, SIDE_FACE)
                        .texOffs(44, 24).addBox(3.1F, 0.4F, -5.8F, 0.0F, 2.6F, 4.4F, SIDE_FACE)
                        .texOffs(45, 45).addBox(-2.6F, 0.2F, 6.15F, 5.2F, 2.2F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-3.0F, -2.0F, -3.6F, 6.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(0, 45).addBox(-2.5F, -2.65F, -2.6F, 5.0F, 1.0F, 3.0F, new CubeDeformation(-0.05F, -0.1F, 0.05F))
                        .texOffs(0, 39).addBox(-3.25F, -0.65F, -2.6F, 6.5F, 2.5F, 3.0F, new CubeDeformation(-0.05F, -0.05F, -0.2F))
                        .texOffs(46, 32).addBox(-1.75F, -1.2F, -5.55F, 3.5F, 3.0F, 2.5F, new CubeDeformation(-0.05F, -0.2F, -0.15F))
                        .texOffs(26, 45).addBox(-1.25F, -0.6F, -7.05F, 2.5F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                        .texOffs(58, 32).addBox(-1.0F, -0.9F, -7.65F, 2.0F, 1.5F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.05F))
                        .texOffs(19, 39).addBox(-1.0F, 1.05F, -6.55F, 2.0F, 1.0F, 3.5F, new CubeDeformation(0.05F, -0.1F, -0.1F)),
                PartPose.offset(0.0F, -0.5F, -6.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 35).addBox(-1.0F, -1.1F, -0.5F, 2.0F, 1.5F, 1.0F, new CubeDeformation(-0.2F, -0.15F, -0.1F)),
                    PartPose.offsetAndRotation(2.2F * out, -2.0F, -0.7F, 0.0F, -0.15F * out, 0.25F * out));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(30, 39).addBox(-1.0F, -0.7F, -0.7F, 2.0F, 1.5F, 3.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(28, 11).addBox(-1.1F, 0.0F, 1.6F, 2.2F, 0.0F, 1.9F, FLAT_FACE)
                        .texOffs(59, 0).addBox(-0.75F, -0.5F, 1.8F, 1.5F, 1.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, 6.0F, -0.35F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 32).addBox(left ? -1.25F : -1.75F, -2.2F, -1.6F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.15F, -0.2F, 0.0F))
                            .texOffs(40, 39).addBox(-1.0F, 1.0F, -0.75F, 2.0F, 2.5F, 2.0F, new CubeDeformation(-0.05F, -0.2F, -0.15F))
                            .texOffs(16, 45).addBox(-1.0F, 3.1F, -1.7F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, -0.1F))
                            .texOffs(37, 11).addBox(left ? 0.55F : -1.05F, 3.575F, -2.25F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.075F, -0.2F))
                            .texOffs(40, 11).addBox(left ? 0.0167F : -0.5167F, 3.575F, -2.25F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.075F, -0.2F))
                            .texOffs(43, 11).addBox(left ? -0.5167F : 0.0167F, 3.575F, -2.25F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.075F, -0.2F))
                            .texOffs(46, 11).addBox(left ? -1.05F : 0.55F, 3.575F, -2.25F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.075F, -0.2F)),
                    PartPose.offset(2.2F * out, 20.0F, 4.5F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(53, 24).addBox(left ? -1.15F : -1.35F, -1.6F, -1.25F, 2.5F, 3.0F, 2.5F, new CubeDeformation(-0.15F, 0.0F, -0.05F))
                            .texOffs(48, 39).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 2.5F, 2.0F, new CubeDeformation(0.05F, -0.15F, -0.05F))
                            .texOffs(35, 45).addBox(-1.25F, 3.1F, -1.55F, 2.5F, 1.0F, 2.5F, new CubeDeformation(-0.1F, 0.0F, 0.05F))
                            .texOffs(59, 2).addBox(left ? 0.59F : -1.09F, 3.575F, -2.7F, 0.5F, 0.5F, 1.5F, new CubeDeformation(-0.09F, -0.075F, -0.15F))
                            .texOffs(59, 4).addBox(left ? 0.03F : -0.53F, 3.575F, -2.7F, 0.5F, 0.5F, 1.5F, new CubeDeformation(-0.09F, -0.075F, -0.15F))
                            .texOffs(59, 6).addBox(left ? -0.53F : 0.03F, 3.575F, -2.7F, 0.5F, 0.5F, 1.5F, new CubeDeformation(-0.09F, -0.075F, -0.15F))
                            .texOffs(59, 8).addBox(left ? -1.09F : 0.59F, 3.575F, -2.7F, 0.5F, 0.5F, 1.5F, new CubeDeformation(-0.09F, -0.075F, -0.15F)),
                    PartPose.offset(2.2F * out, 20.0F, -4.0F));
        }
        return LayerDefinition.create(mesh, 64, 56);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BadgerEntity badger, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        rightHindLeg.visible = true;
        leftHindLeg.visible = true;
        rightFrontLeg.visible = true;
        leftFrontLeg.visible = true;
        float partialTick = Mth.frac(ageInTicks);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;

        if (badger.isAsleep()) {
            // Flat on its belly, legs tucked under, its head laid down and turned back along its side, tail curled round to
            // meet it; breathing slowly.
            body.y = 21.0F;
            head.y += 0.6F;
            head.yRot = 0.75F;
            head.xRot = 0.3F;
            head.zRot = 0.12F;
            tail.yRot = 0.9F;
            float breath = 1.0F + Mth.sin(ageInTicks * 0.08F) * 0.02F;
            body.xScale = breath;
            body.yScale = breath;
            rightHindLeg.visible = false;
            leftHindLeg.visible = false;
            rightFrontLeg.visible = false;
            leftFrontLeg.visible = false;
            return;
        }

        // A low, rolling shuffle on its short legs.
        float stride = limbSwing * 1.4F;
        float swing = 1.0F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        body.zRot = Mth.sin(stride) * 0.05F * Math.min(1.0F, limbSwingAmount);
        tail.yRot = Mth.sin(stride) * 0.25F * Math.min(1.0F, limbSwingAmount);

        float snuffle = badger.getSnuffle(partialTick);
        if (snuffle > 0.0F) {
            // Nose down in the turf, scratching at it with the forepaws in turn.
            head.xRot = 0.55F * snuffle;
            head.y += 0.6F * snuffle;
            head.yRot += Mth.sin(ageInTicks * 2.0F) * 0.1F * snuffle;
            body.xRot = 0.1F * snuffle;
            float scratch = Mth.sin(ageInTicks * 1.6F) * 0.7F * snuffle;
            rightFrontLeg.xRot = -0.4F * snuffle + scratch;
            leftFrontLeg.xRot = -0.4F * snuffle - scratch;
        }

        if (young) {
            // A cub: a big head on a little body.
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }
}
