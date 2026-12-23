package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.SkunkEntity;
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
 * A skunk: a low, round-backed body on short legs, a small head with a narrow snout and tiny ears, and a great plume of a
 * tail carried up behind it. It waddles; warning, it stamps its front feet with its tail straight up; spraying, its rear goes
 * up and its tail stands stiff; digging, its nose goes down and its front claws scrabble. Texture 128x128, drawn twice as fine as usual.
 */
public class SkunkModel extends HierarchicalModel<SkunkEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("skunk"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart plume;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public SkunkModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.tail = body.getChild("tail");
        this.plume = tail.getChild("plume");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(14, 21).addBox(-2.5F, -2.15F, -5.05F, 5.0F, 4.5F, 4.5F, new CubeDeformation(0.0F, -0.05F, -0.05F))
                        .texOffs(0, 0).addBox(-3.0F, -2.5F, -1.25F, 6.0F, 5.0F, 5.5F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                        .texOffs(51, 39).addBox(-2.25F, -2.1F, 4.0F, 4.5F, 4.0F, 1.0F, new CubeDeformation(-0.05F, 0.0F, 0.0F))
                        .texOffs(26, 39).addBox(-2.0F, -3.1F, -1.1F, 4.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.1F))
                        .texOffs(0, 47).addBox(-2.0F, -2.7F, -4.6F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.05F, 0.05F))
                        .texOffs(44, 0).addBox(-2.75F, 1.2F, -4.0F, 0.0F, 1.9F, 8.0F, SIDE_FACE)
                        .texOffs(0, 11).addBox(2.75F, 1.2F, -4.0F, 0.0F, 1.9F, 8.0F, SIDE_FACE),
                PartPose.offset(0.0F, 18.5F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-1.5F, -1.5F, -0.65F, 3.0F, 3.0F, 4.5F, new CubeDeformation(-0.2F, -0.2F, -0.05F))
                        .texOffs(54, 21).addBox(0.0F, -2.2F, 0.4F, 0.0F, 1.6F, 3.6F, SIDE_FACE)
                        .texOffs(44, 39).addBox(0.0F, 0.8F, 0.6F, 0.0F, 1.6F, 3.4F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, -1.2F, 4.5F, 0.9F, 0.0F, 0.0F));
        tail.addOrReplaceChild("plume", CubeListBuilder.create()
                        .texOffs(23, 0).addBox(-1.75F, -1.75F, -0.8F, 3.5F, 3.5F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.2F))
                        .texOffs(33, 21).addBox(-2.5F, -1.25F, 0.05F, 5.0F, 2.5F, 5.5F, new CubeDeformation(-0.2F, -0.05F, -0.15F))
                        .texOffs(10, 52).addBox(-1.25F, -1.25F, 5.45F, 2.5F, 2.5F, 1.5F, new CubeDeformation(-0.15F))
                        .texOffs(16, 11).addBox(0.0F, -3.4F, -0.4F, 0.0F, 2.4F, 7.4F, SIDE_FACE)
                        .texOffs(31, 11).addBox(0.0F, 1.0F, -0.4F, 0.0F, 2.4F, 7.4F, SIDE_FACE)
                        .texOffs(18, 31).addBox(-3.6F, 0.0F, -0.4F, 2.2F, 0.0F, 7.4F, FLAT_FACE)
                        .texOffs(38, 31).addBox(1.4F, 0.0F, -0.4F, 2.2F, 0.0F, 7.4F, FLAT_FACE)
                        .texOffs(46, 11).addBox(-1.3F, -2.8F, 0.0F, 0.0F, 2.2F, 6.6F, SIDE_FACE)
                        .texOffs(0, 21).addBox(1.3F, -2.8F, 0.0F, 0.0F, 2.2F, 6.6F, SIDE_FACE)
                        .texOffs(60, 0).addBox(0.0F, -1.6F, 6.4F, 0.0F, 3.2F, 2.0F, SIDE_FACE)
                        .texOffs(0, 56).addBox(-1.6F, 0.0F, 6.4F, 3.2F, 0.0F, 2.0F, FLAT_FACE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.5F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 31).addBox(-2.5F, -2.0F, -3.5F, 5.0F, 4.0F, 4.0F, new CubeDeformation(0.05F, 0.05F, -0.05F))
                        .texOffs(41, 47).addBox(-2.0F, -2.65F, -2.7F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, -0.15F, -0.1F))
                        .texOffs(24, 47).addBox(-3.0F, -0.4F, -2.45F, 6.0F, 2.0F, 2.5F, new CubeDeformation(-0.2F, 0.0F, -0.05F))
                        .texOffs(55, 47).addBox(-1.25F, -0.4F, -5.0F, 2.5F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(27, 52).addBox(-1.0F, 0.0F, -6.3F, 2.0F, 1.5F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(54, 27).addBox(-0.75F, -0.15F, -6.7F, 1.5F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.05F, -0.1F))
                        .texOffs(42, 52).addBox(-1.0F, 1.3F, -5.65F, 2.0F, 0.5F, 2.5F, new CubeDeformation(-0.2F, 0.0F, -0.05F)),
                PartPose.offset(0.0F, 18.0F, -5.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 31).addBox(-0.75F, -1.0F, -0.5F, 1.5F, 1.5F, 1.0F, new CubeDeformation(-0.15F, -0.2F, -0.15F)),
                    PartPose.offsetAndRotation(1.8F * out, -1.9F, -0.9F, 0.0F, -0.2F * out, 0.25F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(15, 39).addBox(left ? -1.1F : -1.4F, -2.25F, -1.6F, 2.5F, 3.5F, 3.0F, new CubeDeformation(-0.15F, -0.05F, 0.0F))
                            .texOffs(35, 52).addBox(-1.0F, 0.8F, -0.5F, 2.0F, 2.0F, 1.5F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                            .texOffs(0, 52).addBox(-1.0F, 2.15F, -1.8F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.15F, -0.1F))
                            .texOffs(44, 10).addBox(left ? 0.425F : -0.925F, 2.6F, -2.05F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(46, 10).addBox(left ? -0.025F : -0.475F, 2.6F, -2.05F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(48, 10).addBox(left ? -0.475F : -0.025F, 2.6F, -2.05F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(50, 10).addBox(left ? -0.925F : 0.425F, 2.6F, -2.05F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F)),
                    PartPose.offset(1.8F * out, 21.0F, 3.5F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 47).addBox(left ? -0.9F : -1.1F, -1.65F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, -0.05F, 0.0F))
                            .texOffs(51, 52).addBox(-1.0F, 1.1F, -0.75F, 2.0F, 1.5F, 1.5F, new CubeDeformation(-0.2F, 0.0F, -0.05F))
                            .texOffs(18, 52).addBox(-1.0F, 2.15F, -1.55F, 2.0F, 1.0F, 2.5F, new CubeDeformation(-0.15F))
                            .texOffs(60, 6).addBox(left ? 0.425F : -0.925F, 2.6F, -2.25F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(60, 8).addBox(left ? -0.025F : -0.475F, 2.6F, -2.25F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(60, 11).addBox(left ? -0.475F : -0.025F, 2.6F, -2.25F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(60, 13).addBox(left ? -0.925F : 0.425F, 2.6F, -2.25F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.125F, -0.1F, 0.0F)),
                    PartPose.offset(1.8F * out, 21.0F, -3.5F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SkunkEntity skunk, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves visibility alone, so one drawn asleep would leave the rest without legs.
        for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
            leg.visible = true;
        }
        float partialTick = Mth.frac(ageInTicks);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;

        if (skunk.isAsleep()) {
            // Curled up in a ball under its tail.
            body.y += 2.0F;
            head.y += 3.0F;
            head.z += 1.0F;
            head.xRot = 0.4F;
            head.yRot = 0.4F;
            tail.xRot = 2.2F;
            plume.xRot = 1.0F;
            for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
                leg.visible = false;
            }
            return;
        }

        // A waddle, the body rolling and the plume swaying.
        float stride = limbSwing * 1.6F;
        float swing = 1.2F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        body.zRot = Mth.sin(stride) * 0.08F * Math.min(1.0F, limbSwingAmount);
        plume.zRot = Mth.sin(stride * 0.5F + 1.0F) * 0.15F * Math.min(1.0F, limbSwingAmount) + Mth.sin(ageInTicks * 0.07F) * 0.05F;

        if (skunk.isDigging()) {
            // Nose down, front claws scrabbling at the ground.
            head.xRot = 0.7F;
            head.y += 1.0F;
            float scrabble = Mth.sin(ageInTicks * 1.6F) * 0.6F;
            rightFrontLeg.xRot = -0.5F + scrabble;
            leftFrontLeg.xRot = -0.5F - scrabble;
            body.xRot = 0.12F;
        }

        if (skunk.isWarning()) {
            // Stamping, its tail straight up and fluffed out.
            float stamp = Math.max(0.0F, Mth.sin(ageInTicks * 0.8F));
            rightFrontLeg.y -= stamp * 1.5F;
            leftFrontLeg.y -= Math.max(0.0F, Mth.sin(ageInTicks * 0.8F + Mth.PI)) * 1.5F;
            tail.xRot = 1.5F;
            plume.xRot = 0.1F;
            plume.xScale = 1.2F;
            plume.yScale = 1.2F;
            head.xRot -= 0.15F;
        }

        float spray = skunk.getSprayPose(partialTick);
        if (spray > 0.0F) {
            // Rear end up and toward the target, the tail stiff overhead.
            body.xRot = 0.3F * spray;
            body.y -= 0.6F * spray;
            rightHindLeg.xRot = -0.2F * spray;
            leftHindLeg.xRot = -0.2F * spray;
            tail.xRot = Mth.lerp(spray, tail.xRot, 1.7F);
            plume.xRot = Mth.lerp(spray, plume.xRot, -0.1F);
        }

        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }
}
