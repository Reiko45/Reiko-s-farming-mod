package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.platypus.PlatypusEntity;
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
 * A platypus: a flat, furry little body with a duck's bill, a beaver's paddle of a tail and big webbed feet. It rows along under
 * water with its front feet, steering with the rest, and swings its bill from side to side over the bottom to feel for food; on land
 * it waddles. A male has a spur at each heel. Texture 128x64.
 */
public class PlatypusModel extends HierarchicalModel<PlatypusEntity> implements MouthItemLayer.Mouth<PlatypusEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("platypus"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.45F;
    /** How far down its middle is from the model's origin. */
    private static final float MIDDLE = 18.5F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart bill;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailTip;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart rightSpur;
    private final ModelPart leftHindLeg;
    private final ModelPart leftSpur;

    public PlatypusModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.bill = head.getChild("bill");
        this.jaw = bill.getChild("jaw");
        this.tail = root.getChild("tail");
        this.tailTip = tail.getChild("tail_tip");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.rightSpur = rightHindLeg.getChild("right_spur");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.leftSpur = leftHindLeg.getChild("left_spur");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -3.75F, -8.0F, 12.0F, 8.0F, 16.0F, new CubeDeformation(0.0F, -0.25F, 0.0F))
                        .texOffs(56, 0).addBox(-5.0F, -4.4F, -6.0F, 10.0F, 1.0F, 13.0F)
                        .texOffs(102, 0).addBox(-5.0F, -3.3F, 8.0F, 10.0F, 7.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(88, 14).addBox(-5.0F, -3.4F, -10.4F, 10.0F, 7.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 18.5F, 0.0F));
        // A flat head, and a duck's bill joined on by a leathery shield.
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-4.5F, -3.0F, -7.0F, 9.0F, 6.0F, 8.0F)
                        .texOffs(100, 24).addBox(-3.5F, -3.7F, -6.0F, 7.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 18.5F, -9.0F, 0.02F, 0.0F, 0.0F));
        PartDefinition bill = head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(56, 14).addBox(-4.0F, -1.35F, -7.3F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F, -0.15F, -0.3F))
                        .texOffs(0, 38).addBox(-5.0F, -1.2F, -8.8F, 10.0F, 2.0F, 6.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F))
                        .texOffs(102, 10).addBox(-4.0F, -1.35F, -9.9F, 8.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.25F, -0.3F))
                        .texOffs(0, 46).addBox(-4.5F, -3.4F, -1.1F, 9.0F, 4.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.8F, -7.0F, 0.05F, 0.0F, 0.0F));
        bill.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(70, 24).addBox(-3.5F, 0.0F, -7.8F, 7.0F, 1.0F, 8.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.7F, -0.4F, 0.1F, 0.0F, 0.0F));
        // A beaver's paddle of a tail.
        PartDefinition tail = parts.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(22, 46).addBox(-4.0F, -1.5F, 0.0F, 8.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(34, 24).addBox(-5.0F, -1.5F, 2.4F, 10.0F, 3.0F, 8.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 18.6F, 10.0F, -0.08F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(86, 38).addBox(-4.5F, -1.0F, -0.2F, 9.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F))
                        .texOffs(112, 38).addBox(-3.0F, -1.0F, 3.2F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, 0.04F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Front feet webbed out past the claws, to row with.
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 38).addBox(left ? -1.0F : -3.0F, -1.5F, -1.9F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                            .texOffs(64, 38).addBox(left ? 0.4F : -5.4F, 1.9F, -4.8F, 5.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                            .texOffs(62, 46).addBox(left ? -0.6F : -6.4F, 1.9F, -5.9F, 7.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                            .texOffs(122, 10).addBox(left ? 4.95F : -5.95F, 2.0F, -6.9F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(114, 14).addBox(left ? 3.55F : -4.55F, 2.0F, -6.9F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(120, 14).addBox(left ? 2.15F : -3.15F, 2.0F, -6.9F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(114, 17).addBox(left ? 0.75F : -1.75F, 2.0F, -6.9F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(120, 17).addBox(left ? -0.45F : -0.55F, 2.0F, -6.9F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(5.0F * out, 20.6F, -5.5F, 0.0F, -0.35F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Hind feet to steer with, and the male's spurs.
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 38).addBox(left ? -1.0F : -3.0F, -1.5F, -1.9F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                            .texOffs(44, 46).addBox(left ? 0.6F : -4.6F, 1.9F, -1.0F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                            .texOffs(114, 20).addBox(left ? 3.35F : -4.35F, 2.0F, 3.3F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(120, 20).addBox(left ? 2.15F : -3.15F, 2.0F, 3.3F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(34, 35).addBox(left ? 0.95F : -1.95F, 2.0F, 3.3F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(4.8F * out, 20.6F, 6.0F, 0.0F, 0.5F * out, 0.0F));
            hindLeg.addOrReplaceChild(side + "spur", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 35).addBox(-0.5F, -0.5F, -0.1F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F)),
                    PartPose.offsetAndRotation(0.2F * out, 1.4F, 1.6F, 0.5F, -0.6F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PlatypusEntity platypus, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        rightSpur.visible = platypus.isMale() && !young;
        leftSpur.visible = rightSpur.visible;
        if (platypus.isInWater()) {
            swim(platypus, limbSwingAmount, ageInTicks, headPitch);
            return;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.4F;
        float amount = Math.min(1.0F, limbSwingAmount * 2.0F);
        float stride = limbSwing * 1.6F;
        float step = Mth.cos(stride) * 0.6F * amount;
        rightFrontLeg.yRot -= step;
        leftFrontLeg.yRot -= step;
        rightHindLeg.yRot += step;
        leftHindLeg.yRot += step;
        body.yRot = Mth.sin(stride) * 0.1F * amount;
        body.zRot = Mth.cos(stride) * 0.06F * amount;
        tail.yRot = -Mth.sin(stride) * 0.25F * amount;
        jaw.xRot += Math.max(0.0F, Mth.sin(ageInTicks * 0.05F + platypus.getId())) * 0.04F;
    }

    /** Under water: tipped the way it's going, and rowing with both front feet at once. */
    private void swim(PlatypusEntity platypus, float limbSwingAmount, float ageInTicks, float headPitch) {
        float tip = headPitch * Mth.DEG_TO_RAD;
        if (platypus.isForaging()) {
            tip = Math.max(tip, 0.45F);
        }
        // Tipped about its own middle, not about its feet.
        root.xRot = tip;
        root.y = MIDDLE * (1.0F - Mth.cos(tip));
        root.z = -MIDDLE * Mth.sin(tip);
        float row = ageInTicks * (0.22F + Math.min(0.45F, limbSwingAmount * 0.5F));
        float stroke = Mth.sin(row);
        rightFrontLeg.yRot += 0.3F - stroke * 0.8F;
        leftFrontLeg.yRot -= 0.3F - stroke * 0.8F;
        rightFrontLeg.zRot = 0.35F + Mth.cos(row) * 0.3F;
        leftFrontLeg.zRot = -rightFrontLeg.zRot;
        rightHindLeg.yRot = 1.0F + Mth.sin(row * 0.5F) * 0.15F;
        leftHindLeg.yRot = -1.0F + Mth.sin(row * 0.5F) * 0.15F;
        tail.xRot += Mth.sin(row + 1.0F) * 0.18F;
        tailTip.xRot += Mth.sin(row) * 0.2F;
        body.xRot = -stroke * 0.03F;
        if (platypus.isForaging()) {
            // Eyes, ears and nose shut, it feels for its food: its bill swings from side to side.
            head.yRot = Mth.sin(ageInTicks * 0.55F) * 0.6F;
            head.xRot += 0.15F;
            jaw.xRot += Math.max(0.0F, Mth.sin(ageInTicks * 0.8F)) * 0.25F;
        }
    }

    @Override
    public void translateToMouth(PlatypusEntity platypus, PoseStack pose) {
        root.translateAndRotate(pose);
        head.translateAndRotate(pose);
        bill.translateAndRotate(pose);
        pose.translate(0.0F, 0.6F / 16.0F, -7.0F / 16.0F);
    }
}
