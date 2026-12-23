package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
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
 * A raccoon: a stocky, round-backed body, a broad head with a black mask, a pointed snout and little rounded ears, short legs
 * with black hands, and a thick, ringed tail. It ambles with its back humped; rummaging or washing, it sits up on its haunches
 * with its hands busy in front of it; asleep it curls round with its nose in its tail. Texture 128x96, drawn twice as fine as usual.
 */
public class RaccoonModel extends HierarchicalModel<RaccoonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("raccoon"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public RaccoonModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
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
                        .texOffs(26, 0).addBox(-3.0F, -2.55F, -5.7F, 6.0F, 5.5F, 5.0F, new CubeDeformation(0.0F, -0.15F, -0.2F))
                        .texOffs(0, 0).addBox(-3.5F, -3.0F, -1.65F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.15F))
                        .texOffs(22, 22).addBox(-2.5F, -2.8F, 3.95F, 5.0F, 5.0F, 1.5F, new CubeDeformation(0.0F, -0.2F, -0.05F))
                        .texOffs(0, 22).addBox(-2.5F, -3.65F, -2.0F, 5.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, -0.2F))
                        .texOffs(42, 29).addBox(-2.25F, -3.05F, -5.05F, 4.5F, 1.0F, 3.5F, new CubeDeformation(-0.05F))
                        .texOffs(0, 12).addBox(-2.75F, 2.5F, -4.65F, 5.5F, 1.0F, 8.5F, new CubeDeformation(-0.15F, -0.1F, -0.05F)),
                PartPose.offset(0.0F, 17.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(35, 22).addBox(-1.25F, -1.25F, -0.8F, 2.5F, 2.5F, 4.0F, new CubeDeformation(-0.05F, -0.05F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.5F, 5.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(48, 12).addBox(-1.75F, -1.75F, -0.35F, 3.5F, 3.5F, 3.5F, new CubeDeformation(-0.15F, -0.15F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.8F, -0.08F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(48, 22).addBox(-1.5F, -1.5F, -0.45F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, -0.15F))
                        .texOffs(58, 29).addBox(-1.0F, -1.0F, 2.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.9F, 0.22F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 12).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 5.0F, 4.0F, new CubeDeformation(0.05F))
                        .texOffs(46, 35).addBox(-2.5F, -3.65F, -2.7F, 5.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, -0.15F, 0.0F))
                        .texOffs(10, 29).addBox(-3.75F, -1.0F, -2.9F, 7.5F, 3.0F, 2.5F, new CubeDeformation(-0.05F, -0.2F, -0.1F))
                        .texOffs(27, 35).addBox(-3.5F, 0.8F, -2.25F, 7.0F, 1.5F, 2.5F, new CubeDeformation(-0.1F, -0.2F, -0.05F))
                        .texOffs(30, 29).addBox(-1.5F, -0.55F, -6.1F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.15F, -0.1F))
                        .texOffs(48, 8).addBox(-1.0F, -1.05F, -5.2F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.1F, 0.05F))
                        .texOffs(0, 40).addBox(-1.25F, 1.05F, -5.8F, 2.5F, 1.0F, 3.0F, new CubeDeformation(-0.2F, -0.15F, -0.2F))
                        .texOffs(48, 19).addBox(-0.75F, -0.9F, -6.6F, 1.5F, 1.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 15.5F, -5.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 8).addBox(-1.25F, -1.5F, -0.5F, 2.5F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.1F))
                            .texOffs(53, 19).addBox(-0.75F, -2.1F, -0.5F, 1.5F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, -0.15F)),
                    PartPose.offsetAndRotation(2.1F * out, -3.0F, -1.4F, 0.05F, -0.2F * out, 0.2F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 0).addBox(left ? -1.3F : -1.7F, -2.7F, -2.1F, 3.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F))
                            .texOffs(11, 35).addBox(left ? -0.95F : -1.05F, 0.9F, -0.55F, 2.0F, 2.5F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.15F))
                            .texOffs(0, 35).addBox(-1.0F, 3.1F, -2.05F, 2.0F, 1.0F, 3.5F, new CubeDeformation(-0.0F, -0.05F, -0.1F))
                            .texOffs(62, 0).addBox(left ? 0.475F : -0.975F, 3.575F, -2.25F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.075F, -0.075F, 0.0F))
                            .texOffs(62, 1).addBox(left ? -0.0083F : -0.4917F, 3.575F, -2.25F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.075F, -0.075F, 0.0F))
                            .texOffs(62, 2).addBox(left ? -0.4917F : -0.0083F, 3.575F, -2.25F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.075F, -0.075F, 0.0F))
                            .texOffs(62, 3).addBox(left ? -0.975F : 0.475F, 3.575F, -2.25F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.075F, -0.075F, 0.0F)),
                    PartPose.offset(2.2F * out, 20.0F, 3.8F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 29).addBox(left ? -1.15F : -1.35F, -2.05F, -1.25F, 2.5F, 3.5F, 2.5F, new CubeDeformation(-0.15F, -0.05F, -0.05F))
                            .texOffs(19, 35).addBox(-1.0F, 1.05F, -1.0F, 2.0F, 2.5F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.2F))
                            .texOffs(11, 40).addBox(-1.0F, 3.15F, -1.7F, 2.0F, 1.0F, 2.5F, new CubeDeformation(-0.1F, -0.15F, -0.1F))
                            .texOffs(58, 19).addBox(left ? 0.53F : -1.03F, 3.525F, -2.75F, 0.5F, 0.5F, 1.5F, new CubeDeformation(-0.08F, -0.025F, -0.2F))
                            .texOffs(60, 22).addBox(left ? 0.01F : -0.51F, 3.525F, -2.75F, 0.5F, 0.5F, 1.5F, new CubeDeformation(-0.08F, -0.025F, -0.2F))
                            .texOffs(60, 24).addBox(left ? -0.51F : 0.01F, 3.525F, -2.75F, 0.5F, 0.5F, 1.5F, new CubeDeformation(-0.08F, -0.025F, -0.2F))
                            .texOffs(60, 26).addBox(left ? -1.03F : 0.53F, 3.525F, -2.75F, 0.5F, 0.5F, 1.5F, new CubeDeformation(-0.08F, -0.025F, -0.2F)),
                    PartPose.offset(2.2F * out, 20.0F, -3.8F));
        }
        return LayerDefinition.create(mesh, 64, 48);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(RaccoonEntity raccoon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves visibility alone, so one drawn asleep would leave the rest without legs.
        for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
            leg.visible = true;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;

        if (raccoon.isAsleep()) {
            // Curled up: legs tucked under, the head down on its paws and the tail wrapped round.
            body.y += 2.5F;
            head.y += 4.0F;
            head.z += 0.5F;
            head.xRot = 0.35F;
            head.yRot = -0.35F;
            tail.yRot = -1.3F;
            tail.xRot = 0.1F;
            tail.y += 0.5F;
            for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
                leg.visible = false;
            }
            return;
        }

        // An ambling walk, the tail swinging.
        float stride = limbSwing * 1.4F;
        float swing = 1.1F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        tail.yRot = Mth.sin(stride * 0.5F) * 0.25F * Math.min(1.0F, limbSwingAmount) + Mth.sin(ageInTicks * 0.05F) * 0.06F;

        int busy = raccoon.getBusy();
        if (busy != RaccoonEntity.IDLE || raccoon.hasLoot()) {
            // Up on its haunches, the front of the body raised and the hands out in front, busy.
            float work = busy == RaccoonEntity.IDLE ? 0.0F : 1.0F;
            body.xRot = -0.55F;
            body.y += 0.5F;
            head.y -= 1.5F;
            head.z += 1.0F;
            head.xRot += 0.35F;
            float rub = Mth.sin(ageInTicks * (busy == RaccoonEntity.WASHING ? 0.9F : 0.6F)) * 0.35F * work;
            rightFrontLeg.y -= 2.2F;
            leftFrontLeg.y -= 2.2F;
            rightFrontLeg.z -= 1.0F;
            leftFrontLeg.z -= 1.0F;
            rightFrontLeg.xRot = -1.05F + rub;
            leftFrontLeg.xRot = -1.05F - rub;
            rightFrontLeg.zRot = 0.15F;
            leftFrontLeg.zRot = -0.15F;
            if (busy == RaccoonEntity.WASHING) {
                head.xRot += 0.25F; // watching its hands in the water
            }
            if (busy == RaccoonEntity.IDLE) {
                // Just carrying: the hands held together, walking on its hind legs a little.
                rightFrontLeg.xRot = -0.9F;
                leftFrontLeg.xRot = -0.9F;
                body.xRot = -0.3F;
            }
        }

        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }

    /** Moves {@code pose} to between its hands, where it holds what it has taken. */
    public void translateToHands(PoseStack pose) {
        pose.translate((rightFrontLeg.x + leftFrontLeg.x) / 32.0F, (rightFrontLeg.y + 4.0F) / 16.0F,
                (rightFrontLeg.z - 3.0F) / 16.0F);
    }
}
