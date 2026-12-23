package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beaver.BeaverEntity;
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
 * A beaver: a heavy, humped body on short legs, a blunt head with a broad muzzle, small round ears and two big orange teeth,
 * and the flat, scaly paddle of a tail. It waddles on land and paddles with its hind feet in the water, rears up to gnaw at a
 * trunk with its head tipped sideways, carries sticks off in its teeth, slaps its tail flat on the water when alarmed, and
 * sleeps lying low with its tail curled round. Texture 128x96, drawn twice as fine as usual.
 */
public class BeaverModel extends HierarchicalModel<BeaverEntity> implements MouthItemLayer.Mouth<BeaverEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("beaver"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public BeaverModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.tail = body.getChild("tail");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(26, 0).addBox(-3.0F, -2.65F, -5.15F, 6.0F, 5.5F, 4.5F, new CubeDeformation(0.0F, -0.15F, -0.15F))
                        .texOffs(0, 0).addBox(-3.5F, -3.0F, -1.6F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(0, 21).addBox(-3.0F, -2.75F, 3.8F, 6.0F, 5.5F, 1.5F, new CubeDeformation(-0.2F, -0.15F, 0.0F))
                        .texOffs(15, 21).addBox(-2.75F, -3.65F, -1.35F, 5.5F, 1.0F, 5.5F, new CubeDeformation(-0.15F, -0.05F, -0.15F))
                        .texOffs(18, 28).addBox(-2.25F, -3.05F, -4.7F, 4.5F, 1.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                        .texOffs(0, 12).addBox(-2.75F, 2.55F, -4.2F, 5.5F, 1.0F, 8.0F, new CubeDeformation(-0.05F, -0.15F, -0.2F)),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(27, 12).addBox(-2.5F, -2.65F, -3.6F, 5.0F, 4.5F, 4.0F, new CubeDeformation(0.0F, -0.15F, 0.0F))
                        .texOffs(17, 34).addBox(-2.25F, -3.15F, -2.8F, 4.5F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.15F, 0.0F))
                        .texOffs(0, 28).addBox(-3.0F, -1.1F, -3.0F, 6.0F, 3.0F, 3.0F, new CubeDeformation(-0.05F, -0.15F, -0.15F))
                        .texOffs(35, 28).addBox(-1.75F, -0.85F, -5.55F, 3.5F, 2.5F, 2.5F, new CubeDeformation(-0.05F, -0.15F, -0.15F))
                        .texOffs(0, 38).addBox(-1.5F, -1.25F, -5.1F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.05F))
                        .texOffs(32, 38).addBox(-1.0F, -1.2F, -6.1F, 2.0F, 1.5F, 1.0F, new CubeDeformation(-0.15F, -0.2F, -0.1F))
                        .texOffs(61, 0).addBox(-0.925F, 1.2F, -5.6F, 1.0F, 1.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                        .texOffs(61, 2).addBox(-0.075F, 1.2F, -5.6F, 1.0F, 1.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                        .texOffs(32, 34).addBox(-1.25F, 1.25F, -5.05F, 2.5F, 1.0F, 2.5F, new CubeDeformation(-0.15F, -0.15F, -0.05F)),
                PartPose.offset(0.0F, -0.5F, -5.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 38).addBox(-0.75F, -1.0F, -0.5F, 1.5F, 1.5F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.15F)),
                    PartPose.offsetAndRotation(2.1F * out, -2.4F, -0.8F, 0.0F, -0.2F * out, 0.2F * out));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(42, 34).addBox(-1.5F, -0.7F, -0.9F, 3.0F, 1.5F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F))
                        .texOffs(45, 12).addBox(-1.75F, -0.5F, 0.4F, 3.5F, 1.0F, 6.0F, new CubeDeformation(-0.15F, -0.1F, 0.0F))
                        .texOffs(37, 21).addBox(-2.25F, -0.5F, 1.3F, 4.5F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.18F, -0.1F))
                        .texOffs(0, 34).addBox(-2.5F, -0.25F, 2.25F, 5.0F, 0.5F, 3.5F, new CubeDeformation(-0.1F, -0.01F, -0.15F))
                        .texOffs(24, 38).addBox(-1.25F, -0.5F, 5.8F, 2.5F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.05F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 1.5F, 5.0F, -0.55F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 21).addBox(left ? -0.9F : -1.1F, -1.6F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, 0.05F, 0.05F))
                            .texOffs(18, 38).addBox(-0.75F, 1.0F, -0.75F, 1.5F, 1.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                            .texOffs(10, 38).addBox(-1.0F, 2.15F, -1.25F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.0F))
                            .texOffs(61, 4).addBox(left ? 0.36F : -0.86F, 2.575F, -1.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.11F, -0.075F, -0.15F))
                            .texOffs(61, 6).addBox(left ? -0.0467F : -0.4533F, 2.575F, -1.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.11F, -0.075F, -0.15F))
                            .texOffs(47, 8).addBox(left ? -0.4533F : -0.0467F, 2.575F, -1.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.11F, -0.075F, -0.15F))
                            .texOffs(50, 8).addBox(left ? -0.86F : 0.36F, 2.575F, -1.9F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.11F, -0.075F, -0.15F)),
                    PartPose.offset(2.2F * out, 3.0F, -3.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(47, 0).addBox(left ? -1.4F : -1.6F, -2.7F, -2.0F, 3.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F))
                            .texOffs(52, 34).addBox(-1.0F, 1.0F, -0.65F, 2.0F, 1.5F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.05F))
                            .texOffs(47, 28).addBox(-1.5F, 2.175F, -2.35F, 3.0F, 1.0F, 3.5F, new CubeDeformation(-0.1F, -0.175F, -0.05F))
                            .texOffs(53, 8).addBox(left ? 0.95F : -1.45F, 2.525F, -2.95F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.075F, -0.2F))
                            .texOffs(56, 8).addBox(left ? 0.15F : -0.65F, 2.525F, -2.95F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.075F, -0.2F))
                            .texOffs(59, 8).addBox(left ? -0.65F : 0.15F, 2.525F, -2.95F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.075F, -0.2F))
                            .texOffs(26, 10).addBox(left ? -1.45F : 0.95F, 2.525F, -2.95F, 0.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.075F, -0.2F)),
                    PartPose.offset(2.5F * out, 3.0F, 3.0F));
        }
        return LayerDefinition.create(mesh, 64, 48);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BeaverEntity beaver, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.4F;
        float moving = Math.min(1.0F, limbSwingAmount);

        if (beaver.isAsleep()) {
            // Lying low, chin on its paws, the tail curled round beside it.
            body.y += 2.2F;
            head.xRot = 0.3F;
            head.yRot = 0.25F;
            head.y += 0.6F;
            rightFrontLeg.xRot = -1.3F;
            leftFrontLeg.xRot = -1.3F;
            rightHindLeg.xRot = 1.3F;
            leftHindLeg.xRot = 1.3F;
            tail.xRot = -0.05F;
            tail.yRot = 0.9F;
            // Breathing slow.
            body.yScale = 1.0F + Mth.sin(ageInTicks * 0.08F) * 0.02F;
            return;
        }

        if (beaver.isInWater()) {
            // Swimming low: the big webbed hind feet paddling in turn, the front paws tucked to the chest, the tail sculling.
            float paddle = ageInTicks * 0.35F;
            rightHindLeg.xRot = 0.6F + Mth.sin(paddle) * 0.8F;
            leftHindLeg.xRot = 0.6F + Mth.sin(paddle + Mth.PI) * 0.8F;
            rightFrontLeg.xRot = 0.9F;
            leftFrontLeg.xRot = 0.9F;
            tail.xRot = -0.1F + Mth.sin(paddle * 0.5F) * 0.15F;
            head.xRot -= 0.25F;
        } else {
            // A heavy waddle, the body rolling from side to side.
            float stride = limbSwing * 1.4F;
            float swing = 1.1F * moving;
            rightHindLeg.xRot = Mth.cos(stride) * swing;
            leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
            rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
            leftFrontLeg.xRot = Mth.cos(stride) * swing;
            body.zRot = Mth.sin(stride) * 0.07F * moving;
            tail.yRot = Mth.sin(stride) * 0.15F * moving;
        }

        switch (beaver.getWork()) {
            case GNAWING -> {
                // Reared up against the trunk, head tipped sideways, the teeth chiselling away.
                body.xRot = -0.4F;
                body.y -= 0.6F;
                head.xRot = 0.25F;
                head.zRot = 0.4F;
                head.yRot = Mth.sin(ageInTicks * 2.8F) * 0.12F;
                rightFrontLeg.xRot = -1.0F;
                leftFrontLeg.xRot = -1.0F;
                rightHindLeg.xRot = 0.4F;
                leftHindLeg.xRot = 0.4F;
                tail.xRot = -0.2F;
            }
            case BUILDING -> {
                // A stick in its teeth, head held up; at the dam it pats the mud down with its front paws.
                head.xRot -= 0.2F;
                if (moving < 0.1F && !beaver.isInWater()) {
                    rightFrontLeg.xRot = -0.5F + Mth.sin(ageInTicks * 1.4F) * 0.5F;
                    leftFrontLeg.xRot = -0.5F + Mth.sin(ageInTicks * 1.4F + Mth.PI) * 0.5F;
                }
            }
            default -> {
            }
        }

        float slap = beaver.getSlap(partialTick);
        if (slap > 0.0F) {
            // Up goes the tail, and down with a crack on the water.
            tail.xRot = -0.55F + slap * 1.7F;
        }

        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }

    @Override
    public void translateToMouth(BeaverEntity beaver, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 1.9F / 16.0F, -5.2F / 16.0F);
    }
}
