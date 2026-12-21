package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.OpossumEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * An opossum: a long, rough-coated body, a pointed white face with a long snout and a pink nose, thin black ears, short legs
 * and a long, bare tail that curls at the tip. It scuttles low; playing dead, it lies on its side (the renderer tips it over)
 * stiff-legged, with its mouth open and its tongue out; a joey riding on its mother's back clings on with its legs splayed.
 * Texture 64x32.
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
                .texOffs(0, 0).addBox(-2.5F, -2.5F, -5.0F, 5.0F, 5.0F, 10.0F), PartPose.offset(0.0F, 18.5F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.5F, 5.0F, -0.25F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                .texOffs(14, 15).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-2.0F, -2.0F, -3.0F, 4.0F, 4.0F, 3.0F)
                        // The long snout, its top half: the jaw below opens.
                        .texOffs(44, 0).addBox(-1.0F, -0.5F, -6.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, 17.5F, -5.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(44, 4).addBox(-1.0F, 0.0F, -3.0F, 2.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 0.5F, -3.0F));
        jaw.addOrReplaceChild("tongue", CubeListBuilder.create()
                .texOffs(54, 3).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 1.0F, 2.0F), PartPose.offset(0.6F, -0.2F, -2.2F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(54, 0).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offset(-1.6F, -1.6F, -1.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(54, 0).mirror().addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offset(1.6F, -1.6F, -1.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(30, 7).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(30, 7).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        parts.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-1.7F, 21.0F, 3.5F));
        parts.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(1.7F, 21.0F, 3.5F));
        parts.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-1.7F, 21.0F, -3.5F));
        parts.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(1.7F, 21.0F, -3.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(OpossumEntity opossum, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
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
