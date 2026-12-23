package io.github.reiko45.reikosfarming.client;


import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.OpossumEntity;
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
 * An opossum: a long, rough-coated body, a pointed white face with a long snout and a pink nose, thin black ears, short legs
 * and a long, bare tail that curls at the tip. It scuttles low; playing dead, it lies on its side (the renderer tips it over)
 * stiff-legged, with its mouth open and its tongue out; a joey riding on its mother's back clings on with its legs splayed.
 * Texture 128x80, drawn twice as fine as usual.
 */
public class OpossumModel extends HierarchicalModel<OpossumEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("opossum"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tongue;
    private final ModelPart tail;
    private final ModelPart tailTip;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public OpossumModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.jaw = head.getChild("jaw");
        this.tongue = jaw.getChild("tongue");
        this.tail = body.getChild("tail");
        this.tailTip = tail.getChild("tail_tip");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(22, 12).addBox(-2.25F, -2.15F, -5.05F, 4.5F, 4.5F, 4.5F, new CubeDeformation(-0.05F))
                        .texOffs(0, 12).addBox(-2.75F, -2.5F, -1.35F, 5.5F, 5.0F, 5.5F, new CubeDeformation(-0.05F, 0.0F, -0.15F))
                        .texOffs(44, 23).addBox(-2.0F, -2.0F, 3.75F, 4.0F, 4.0F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                        .texOffs(26, 23).addBox(-2.0F, -3.1F, -1.4F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F))
                        .texOffs(0, 31).addBox(-1.5F, -2.7F, -4.7F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(36, 0).addBox(0.0F, -3.9F, -4.4F, 0.0F, 1.6F, 8.8F, SIDE_FACE)
                        .texOffs(0, 0).addBox(-2.5F, 1.0F, -4.4F, 0.0F, 2.2F, 8.8F, SIDE_FACE)
                        .texOffs(18, 0).addBox(2.5F, 1.0F, -4.4F, 0.0F, 2.2F, 8.8F, SIDE_FACE),
                PartPose.offset(0.0F, 18.5F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(54, 5).addBox(-1.0F, -1.0F, -0.75F, 2.0F, 2.0F, 2.5F, new CubeDeformation(-0.2F, -0.2F, -0.05F))
                        .texOffs(40, 12).addBox(-0.75F, -0.75F, -0.15F, 1.5F, 1.5F, 6.5F, new CubeDeformation(-0.2F, -0.2F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 5.0F, -0.25F, 0.0F, 0.0F));
        PartDefinition tailTip = tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(56, 12).addBox(-0.5F, -0.5F, -0.25F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.3F, 0.0F, 0.0F));
        tailTip.addOrReplaceChild("tail_curl", CubeListBuilder.create()
                        .texOffs(56, 16).addBox(-0.5F, -0.5F, -0.3F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.18F, -0.18F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.6F, 0.45F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 23).addBox(-2.0F, -2.1F, -2.85F, 4.0F, 4.0F, 3.5F, new CubeDeformation(0.0F, -0.1F, -0.05F))
                        .texOffs(49, 31).addBox(-1.75F, -2.6F, -2.05F, 3.5F, 1.0F, 2.5F, new CubeDeformation(-0.15F, -0.2F, -0.05F))
                        .texOffs(14, 31).addBox(-2.5F, -0.85F, -1.7F, 5.0F, 2.5F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F))
                        .texOffs(39, 31).addBox(-1.5F, -1.2F, -4.35F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.15F))
                        .texOffs(55, 23).addBox(-1.0F, -0.775F, -6.15F, 2.0F, 1.5F, 2.5F, new CubeDeformation(-0.1F, -0.175F, -0.15F))
                        .texOffs(22, 21).addBox(-0.75F, -0.9F, -6.55F, 1.5F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.15F)),
                PartPose.offset(0.0F, 17.5F, -5.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(28, 31).addBox(-1.0F, -0.15F, -2.8F, 2.0F, 1.0F, 3.5F, new CubeDeformation(-0.1F, -0.15F, -0.1F)),
                PartPose.offset(0.0F, 0.5F, -3.0F));
        jaw.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(20, 36).addBox(-0.55F, -0.075F, -1.35F, 1.0F, 0.5F, 2.5F, new CubeDeformation(-0.05F, -0.075F, -0.15F))
                        .texOffs(31, 21).addBox(-0.55F, 0.2F, -1.575F, 1.0F, 1.0F, 0.5F, new CubeDeformation(-0.15F, 0.0F, -0.075F)),
                PartPose.offset(0.6F, -0.2F, -2.2F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 36).addBox(-1.0F, -1.55F, -0.25F, 2.0F, 2.0F, 0.5F, new CubeDeformation(-0.1F, -0.15F, 0.0F))
                            .texOffs(27, 21).addBox(-0.75F, -2.1F, -0.25F, 1.5F, 1.0F, 0.5F, new CubeDeformation(-0.15F, -0.2F, -0.03F)),
                    PartPose.offsetAndRotation(1.6F * out, -1.6F, -0.7F, 0.05F, -0.25F * out, 0.35F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(15, 23).addBox(left ? -1.1F : -1.4F, -2.3F, -1.6F, 2.5F, 3.5F, 3.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F))
                            .texOffs(8, 36).addBox(-0.75F, 0.75F, -0.5F, 1.5F, 2.0F, 1.5F, new CubeDeformation(-0.05F, -0.15F, -0.1F))
                            .texOffs(0, 36).addBox(-0.75F, 2.2F, -1.5F, 1.5F, 1.0F, 2.5F, new CubeDeformation(0.05F, -0.15F, -0.05F))
                            .texOffs(34, 21).addBox(left ? 0.3F : -0.8F, 2.6F, -2.05F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                            .texOffs(37, 21).addBox(left ? -0.0667F : -0.4333F, 2.6F, -2.05F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                            .texOffs(40, 21).addBox(left ? -0.4333F : -0.0667F, 2.6F, -2.05F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                            .texOffs(43, 21).addBox(left ? -0.8F : 0.3F, 2.6F, -2.05F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                    PartPose.offset(1.7F * out, 21.0F, 3.5F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 0).addBox(left ? -0.9F : -1.1F, -1.7F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                            .texOffs(14, 36).addBox(-0.75F, 0.8F, -0.75F, 1.5F, 2.0F, 1.5F, new CubeDeformation(-0.05F, -0.2F, -0.1F))
                            .texOffs(27, 36).addBox(-0.75F, 2.2F, -1.25F, 1.5F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.05F))
                            .texOffs(46, 21).addBox(left ? 0.3F : -0.8F, 2.6F, -1.95F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F))
                            .texOffs(49, 21).addBox(left ? -0.0667F : -0.4333F, 2.6F, -1.95F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F))
                            .texOffs(52, 21).addBox(left ? -0.4333F : -0.0667F, 2.6F, -1.95F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F))
                            .texOffs(55, 21).addBox(left ? -0.8F : 0.3F, 2.6F, -1.95F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F)),
                    PartPose.offset(1.7F * out, 21.0F, -3.5F));
        }
        return LayerDefinition.create(mesh, 64, 40);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(OpossumEntity opossum, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves visibility alone, so one drawn asleep would leave the rest without legs.
        for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
            leg.visible = true;
        }
        float partialTick = Mth.frac(ageInTicks);
        float keel = opossum.getKeel(partialTick);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * (1.0F - keel);
        head.xRot = headPitch * Mth.DEG_TO_RAD * (1.0F - keel);
        tongue.visible = keel > 0.6F;

        if (opossum.isAsleep()) {
            body.y += 2.0F;
            head.y += 3.0F;
            head.z += 1.0F;
            head.xRot = 0.5F;
            tail.yRot = 1.2F;
            tail.xRot = 0.3F;
            tailTip.yRot = 1.0F;
            for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
                leg.visible = false;
            }
            return;
        }

        // A low scuttle, the tail held out behind and swaying.
        float stride = limbSwing * 1.5F;
        float swing = 1.1F * Math.min(1.0F, limbSwingAmount) * (1.0F - keel);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        tail.yRot = Mth.sin(stride * 0.5F) * 0.3F * Math.min(1.0F, limbSwingAmount);
        tailTip.yRot = Mth.sin(ageInTicks * 0.06F) * 0.15F;

        if (keel > 0.0F) {
            // Played dead: stiff legs out, mouth gaping, tongue lolling, the tail limp.
            jaw.xRot = 0.7F * keel;
            rightFrontLeg.xRot = -0.6F * keel;
            leftFrontLeg.xRot = -0.6F * keel;
            rightHindLeg.xRot = 0.6F * keel;
            leftHindLeg.xRot = 0.6F * keel;
            head.xRot = -0.2F * keel;
            tail.xRot = Mth.lerp(keel, tail.xRot, 0.0F);
            tailTip.xRot = Mth.lerp(keel, tailTip.xRot, 0.6F);
            tailTip.yRot = 0.0F;
        }

        if (riding) {
            // A joey on its mother's back: legs splayed round her, clinging on.
            rightFrontLeg.zRot = 0.9F;
            leftFrontLeg.zRot = -0.9F;
            rightHindLeg.zRot = 0.9F;
            leftHindLeg.zRot = -0.9F;
            rightFrontLeg.xRot = 0.0F;
            leftFrontLeg.xRot = 0.0F;
            rightHindLeg.xRot = 0.0F;
            leftHindLeg.xRot = 0.0F;
            tail.xRot = -0.5F;
        }

        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }
}
