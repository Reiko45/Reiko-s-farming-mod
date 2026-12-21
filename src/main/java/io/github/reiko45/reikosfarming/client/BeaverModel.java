package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beaver.BeaverEntity;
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
 * A beaver: a heavy, humped body on short legs, a blunt head with a broad muzzle, small round ears and two big orange teeth,
 * and the flat, scaly paddle of a tail. It waddles on land and paddles with its hind feet in the water, rears up to gnaw at a
 * trunk with its head tipped sideways, carries sticks off in its teeth, slaps its tail flat on the water when alarmed, and
 * sleeps lying low with its tail curled round. Texture 64x32.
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
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -3.0F, -5.0F, 7.0F, 6.0F, 10.0F),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-2.5F, -2.5F, -4.0F, 5.0F, 4.0F, 4.0F)
                        // The broad, blunt muzzle with its whiskers and black nose.
                        .texOffs(52, 0).addBox(-1.5F, -0.5F, -6.0F, 3.0F, 2.0F, 2.0F)
                        // The two great orange front teeth.
                        .texOffs(52, 4).addBox(-1.0F, 1.5F, -5.6F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -0.5F, -5.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(58, 4).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(-2.0F, -2.5F, -1.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(58, 4).mirror().addBox(-0.5F, -1.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(2.0F, -2.5F, -1.0F));
        // The flat paddle of a tail, trailing on the ground behind.
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, -0.5F, 0.0F, 4.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 1.5F, 5.0F, -0.55F, 0.0F, 0.0F));
        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(34, 8).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        CubeListBuilder mirroredFrontLeg = CubeListBuilder.create().texOffs(34, 8).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        CubeListBuilder hindLeg = CubeListBuilder.create().texOffs(42, 8).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F);
        CubeListBuilder mirroredHindLeg = CubeListBuilder.create().texOffs(42, 8).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F);
        body.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-2.2F, 3.0F, -3.0F));
        body.addOrReplaceChild("left_front_leg", mirroredFrontLeg, PartPose.offset(2.2F, 3.0F, -3.0F));
        body.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-2.5F, 3.0F, 3.0F));
        body.addOrReplaceChild("left_hind_leg", mirroredHindLeg, PartPose.offset(2.5F, 3.0F, 3.0F));
        return LayerDefinition.create(mesh, 64, 32);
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
