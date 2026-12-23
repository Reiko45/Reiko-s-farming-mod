package io.github.reiko45.reikosfarming.client;


import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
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
 * A mouse: a small round body low to the ground, a pointed head with a pink nose, whiskers and two big round ears, four
 * tiny feet and a long thin tail.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Its feet patter as it scurries, its tail sways
 * behind it, and its nose twitches.
 */
public class MouseModel extends HierarchicalModel<MouseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mouse"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart frontRightFoot;
    private final ModelPart frontLeftFoot;
    private final ModelPart backRightFoot;
    private final ModelPart backLeftFoot;

    public MouseModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.frontRightFoot = root.getChild("right_front_foot");
        this.frontLeftFoot = root.getChild("left_front_foot");
        this.backRightFoot = root.getChild("right_back_foot");
        this.backLeftFoot = root.getChild("left_back_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(12, 7).addBox(-1.3333F, -1.3333F, -2.7333F, 2.6667F, 2.6667F, 1.6667F, new CubeDeformation(-0.1333F))
                        .texOffs(0, 0).addBox(-1.5F, -1.6F, -1.7333F, 3.0F, 3.0F, 3.6667F, new CubeDeformation(0.0F, 0.0F, -0.1333F))
                        .texOffs(21, 7).addBox(-1.3333F, -1.3333F, 1.55F, 2.6667F, 2.6667F, 1.0F, new CubeDeformation(-0.1333F, -0.1333F, -0.05F))
                        .texOffs(16, 12).addBox(-1.1667F, -2.0333F, -1.0333F, 2.3333F, 0.6667F, 2.6667F, new CubeDeformation(-0.0667F, -0.0333F, -0.0333F))
                        .texOffs(0, 7).addBox(-1.8333F, -0.7F, -0.6667F, 3.6667F, 2.0F, 2.3333F, new CubeDeformation(-0.0333F, -0.1F, -0.0667F)),
                PartPose.offset(0.0F, 22.0F, 0.5F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(14, 0).addBox(-1.5F, -1.4833F, -2.4333F, 3.0F, 2.6667F, 2.6667F, new CubeDeformation(-0.15F, -0.0833F, -0.0333F))
                        .texOffs(7, 16).addBox(-1.1667F, -1.7833F, -1.85F, 2.3333F, 0.6667F, 2.0F, new CubeDeformation(-0.1167F, -0.0833F, -0.05F))
                        .texOffs(0, 16).addBox(-1.0F, -0.95F, -3.2667F, 2.0F, 2.0F, 1.3333F, new CubeDeformation(-0.05F, -0.15F, -0.0667F))
                        .texOffs(16, 16).addBox(-0.6667F, -0.5167F, -3.85F, 1.3333F, 1.3333F, 1.0F, new CubeDeformation(-0.0667F, -0.1167F, -0.05F))
                        .texOffs(29, 7).addBox(-0.3333F, -0.5833F, -4.1583F, 0.6667F, 0.6667F, 0.6667F, new CubeDeformation(-0.0133F, -0.0333F, -0.1083F))
                        .texOffs(4, 20).addBox(-2.6F, -0.5F, -3.4F, 2.0F, 1.6F, 0.0F, ONE_FACE)
                        .texOffs(8, 20).addBox(0.6F, -0.5F, -3.4F, 2.0F, 1.6F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, 22.0F, -2.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 0).addBox(left ? -0.9F : -1.1F, -1.75F, -0.3333F, 2.0F, 2.0F, 0.6667F, new CubeDeformation(0.0F, -0.05F, -0.1333F))
                            .texOffs(12, 20).addBox(left ? -0.7333F : -0.9333F, -2.1333F, -0.3333F, 1.6667F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.1333F, -0.1333F, -0.1633F)),
                    PartPose.offsetAndRotation(1.1F * out, -1.3F, -0.7F, 0.1F, -0.35F * out, 0.35F * out));
        }
        PartDefinition tail = parts.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(26, 3).addBox(-0.5F, -0.5F, -0.3333F, 1.0F, 1.0F, 1.6667F, new CubeDeformation(-0.1F, -0.1F, -0.0333F))
                        .texOffs(0, 12).addBox(-0.3333F, -0.3333F, 1.0F, 0.6667F, 0.6667F, 3.0F, new CubeDeformation(-0.0333F, -0.0333F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 22.5F, 3.0F, -0.25F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(8, 12).addBox(-0.3333F, -0.3333F, -0.1F, 0.6667F, 0.6667F, 3.0F, new CubeDeformation(-0.1133F, -0.1133F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.7F, 0.45F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 16).addBox(-0.5F, -0.3F, -0.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.05F))
                            .texOffs(21, 16).addBox(-0.5F, 0.4917F, -0.8667F, 1.0F, 0.6667F, 1.3333F, new CubeDeformation(-0.1F, -0.1583F, -0.0667F))
                            .texOffs(14, 6).addBox(left ? 0.1233F : -0.4567F, 0.6583F, -1.0167F, 0.3333F, 0.3333F, 0.3333F,
                                    new CubeDeformation(-0.0567F, -0.0417F, -0.0167F))
                            .texOffs(16, 6).addBox(-0.1667F, 0.6583F, -1.0167F, 0.3333F, 0.3333F, 0.3333F, new CubeDeformation(-0.0567F, -0.0417F, -0.0167F))
                            .texOffs(18, 6).addBox(left ? -0.4567F : 0.1233F, 0.6583F, -1.0167F, 0.3333F, 0.3333F, 0.3333F,
                                    new CubeDeformation(-0.0567F, -0.0417F, -0.0167F)),
                    PartPose.offset(1.0F * out, 23.0F, -1.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "back_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 20).addBox(-0.5F, -0.3F, -0.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.05F))
                            .texOffs(26, 12).addBox(-0.5F, 0.4917F, -1.2083F, 1.0F, 0.6667F, 1.6667F, new CubeDeformation(-0.1F, -0.1583F, -0.0583F))
                            .texOffs(20, 6).addBox(left ? 0.1233F : -0.4567F, 0.6583F, -1.3667F, 0.3333F, 0.3333F, 0.3333F,
                                    new CubeDeformation(-0.0567F, -0.0417F, -0.0167F))
                            .texOffs(22, 6).addBox(-0.1667F, 0.6583F, -1.3667F, 0.3333F, 0.3333F, 0.3333F, new CubeDeformation(-0.0567F, -0.0417F, -0.0167F))
                            .texOffs(24, 6).addBox(left ? -0.4567F : 0.1233F, 0.6583F, -1.3667F, 0.3333F, 0.3333F, 0.3333F,
                                    new CubeDeformation(-0.0567F, -0.0417F, -0.0167F)),
                    PartPose.offset(1.0F * out, 23.0F, 2.0F));
        }
        return LayerDefinition.create(mesh, 32, 24);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MouseEntity mouse, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // Quick little steps.
        float step = limbSwing * 1.6F;
        frontRightFoot.xRot = Mth.cos(step) * 1.2F * limbSwingAmount;
        backLeftFoot.xRot = frontRightFoot.xRot;
        frontLeftFoot.xRot = Mth.cos(step + Mth.PI) * 1.2F * limbSwingAmount;
        backRightFoot.xRot = frontLeftFoot.xRot;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        // A twitching nose, and a tail that sways (faster when it runs).
        head.y += Mth.sin(ageInTicks * 1.3F) * 0.08F;
        tail.yRot = Mth.sin(ageInTicks * 0.25F + limbSwing) * (0.25F + limbSwingAmount * 0.4F);
    }
}
