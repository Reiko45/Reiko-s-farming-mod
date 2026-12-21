package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.SkunkEntity;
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
 * A skunk: a low, round-backed body on short legs, a small head with a narrow snout and tiny ears, and a great plume of a
 * tail carried up behind it. It waddles; warning, it stamps its front feet with its tail straight up; spraying, its rear goes
 * up and its tail stands stiff; digging, its nose goes down and its front claws scrabble. Texture 64x32.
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
                .texOffs(0, 0).addBox(-3.0F, -2.5F, -5.0F, 6.0F, 5.0F, 10.0F), PartPose.offset(0.0F, 18.5F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -1.2F, 4.5F, 0.9F, 0.0F, 0.0F));
        tail.addOrReplaceChild("plume", CubeListBuilder.create()
                .texOffs(14, 15).addBox(-3.0F, -2.5F, -0.5F, 6.0F, 5.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.5F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-2.5F, -2.0F, -4.0F, 5.0F, 4.0F, 4.0F)
                        .texOffs(50, 0).addBox(-1.0F, 0.0F, -6.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 18.0F, -5.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(58, 0).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(-1.6F, -2.0F, -1.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(58, 0).mirror().addBox(-0.5F, -1.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(1.6F, -2.0F, -1.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(50, 4).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(50, 4).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        parts.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-1.8F, 21.0F, 3.5F));
        parts.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(1.8F, 21.0F, 3.5F));
        parts.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-1.8F, 21.0F, -3.5F));
        parts.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(1.8F, 21.0F, -3.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SkunkEntity skunk, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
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
