package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.capybara.CapybaraEntity;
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
 * A capybara: a big barrel of a body on short legs, no tail, and a long, square head with a deep, blunt muzzle, small eyes and
 * nostrils high up (to keep above the water) and little round ears. Resting it lies down like a loaf, front paws out; flopped
 * for a scratch it lies right over on its side, chin up, legs out. A pup has a bigger head. Texture 128x64.
 */
public class CapybaraModel extends HierarchicalModel<CapybaraEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("capybara"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public CapybaraModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -4.5F, -8.0F, 10.0F, 9.0F, 16.0F),
                PartPose.offset(0.0F, 14.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-3.5F, -3.5F, -6.0F, 7.0F, 7.0F, 6.0F)
                        .texOffs(84, 0).addBox(-3.0F, -2.5F, -9.0F, 6.0F, 6.0F, 3.0F),
                PartPose.offset(0.0F, -3.0F, -7.5F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(104, 0).addBox(-1.0F, -1.5F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-2.5F, -3.5F, -1.5F, 0.0F, 0.0F, -0.2F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(104, 0).mirror().addBox(-1.0F, -1.5F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(2.5F, -3.5F, -1.5F, 0.0F, 0.0F, 0.2F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 28).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F);
        body.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-3.0F, 4.5F, 5.5F));
        body.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(3.0F, 4.5F, 5.5F));
        body.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-3.0F, 4.5F, -5.0F));
        body.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(3.0F, 4.5F, -5.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CapybaraEntity capybara, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // Breathing, slow and deep.
        float breath = Mth.sin(ageInTicks * 0.08F) * 0.015F;
        body.xScale = 1.0F + breath;
        body.yScale = 1.0F + breath;
        // An ear flick now and then.
        float flick = Math.max(0.0F, Mth.sin(ageInTicks * 0.05F) - 0.95F) * 8.0F;
        rightEar.zRot -= flick * 0.4F;
        leftEar.zRot += flick * 0.4F;

        switch (capybara.getRest()) {
            case SIT -> {
                // Lying down like a loaf, front paws stretched out a little, eyes half shut.
                body.y += 4.5F;
                rightFrontLeg.xRot = -1.45F;
                leftFrontLeg.xRot = -1.45F;
                rightFrontLeg.yScale = 0.7F;
                leftFrontLeg.yScale = 0.7F;
                rightHindLeg.xRot = 1.45F;
                leftHindLeg.xRot = 1.45F;
                rightHindLeg.yScale = 0.6F;
                leftHindLeg.yScale = 0.6F;
                head.y += 0.5F;
                head.xRot = 0.08F + Mth.sin(ageInTicks * 0.03F) * 0.03F;
                head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.3F;
            }
            case FLOP -> {
                // Right over on its side for a scratch: chin up, legs out, blissful.
                body.zRot = 1.48F;
                body.y = 19.0F;
                rightFrontLeg.xRot = -0.35F;
                leftFrontLeg.xRot = -0.25F;
                rightHindLeg.xRot = 0.35F;
                leftHindLeg.xRot = 0.25F;
                head.xRot = -0.3F;
                head.zRot = -0.15F;
                rightFrontLeg.zRot = Mth.sin(ageInTicks * 0.2F) * 0.05F;
            }
            case NONE -> {
                head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
                head.xRot = headPitch * Mth.DEG_TO_RAD * 0.7F;
                // An unhurried walk; paddling when it swims.
                float speed = capybara.isInWater() ? 1.2F : 0.9F;
                float stride = limbSwing * speed;
                float swing = 1.0F * Math.min(1.0F, limbSwingAmount);
                rightHindLeg.xRot = Mth.cos(stride) * swing;
                leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
                rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
                leftFrontLeg.xRot = Mth.cos(stride) * swing;
                body.y -= Math.abs(Mth.cos(stride)) * 0.4F * Math.min(1.0F, limbSwingAmount);
                head.xRot += Mth.sin(stride) * 0.04F * Math.min(1.0F, limbSwingAmount);
            }
        }

        if (young) {
            // A pup: a big head.
            head.xScale = 1.3F;
            head.yScale = 1.3F;
            head.zScale = 1.3F;
            head.z += 0.6F;
        }
    }
}
