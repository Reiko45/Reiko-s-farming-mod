package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.chipmunk.ChipmunkEntity;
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
 * A chipmunk: a little round body striped down the back, a pointed, striped face with rounded ears, cheeks that swell out sideways as
 * they fill, and a thin brush of a tail it holds straight up when it runs. It sits up to stuff its cheeks with both hands, and
 * scrabbles in the grass. Texture 64x32.
 */
public class ChipmunkModel extends HierarchicalModel<ChipmunkEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("chipmunk"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightCheek;
    private final ModelPart leftCheek;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public ChipmunkModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightCheek = head.getChild("right_cheek");
        this.leftCheek = head.getChild("left_cheek");
        this.tail = body.getChild("tail");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.0F, -3.5F, 5.0F, 4.0F, 7.0F),
                PartPose.offset(0.0F, 20.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(24, 0).addBox(-2.0F, -2.5F, -4.0F, 4.0F, 4.0F, 4.0F)
                        .texOffs(40, 0).addBox(-1.0F, -0.5F, -5.0F, 2.0F, 2.0F, 1.0F)
                        .texOffs(0, 20).addBox(-0.5F, -0.75F, -5.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F))
                        .texOffs(46, 0).addBox(-2.0F, -3.5F, -1.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(46, 0).mirror().addBox(1.0F, -3.5F, -1.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -1.0F, -3.0F));
        // The cheeks: hidden in the head while they're empty.
        head.addOrReplaceChild("right_cheek", CubeListBuilder.create().texOffs(0, 11).addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F),
                PartPose.offset(-1.2F, 0.2F, -2.0F));
        head.addOrReplaceChild("left_cheek", CubeListBuilder.create().texOffs(0, 11).mirror().addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F),
                PartPose.offset(1.2F, 0.2F, -2.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(12, 11).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -0.8F, 3.2F, 0.45F, 0.0F, 0.0F));
        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(50, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F);
        CubeListBuilder mirroredFrontLeg = CubeListBuilder.create().texOffs(50, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F);
        CubeListBuilder hindLeg = CubeListBuilder.create().texOffs(54, 0).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 3.0F, 3.0F);
        CubeListBuilder mirroredHindLeg = CubeListBuilder.create().texOffs(54, 0).mirror().addBox(-1.0F, 0.0F, -1.5F, 2.0F, 3.0F, 3.0F);
        body.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-1.5F, 2.0F, -2.6F));
        body.addOrReplaceChild("left_front_leg", mirroredFrontLeg, PartPose.offset(1.5F, 2.0F, -2.6F));
        body.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-1.8F, 1.0F, 1.8F));
        body.addOrReplaceChild("left_hind_leg", mirroredHindLeg, PartPose.offset(1.8F, 1.0F, 1.8F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ChipmunkEntity chipmunk, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;

        // Full cheeks stand out as wide as its shoulders.
        float puff = chipmunk.getPuff(partialTick);
        float swell = 0.75F + puff * 0.75F;
        for (ModelPart cheek : new ModelPart[] {rightCheek, leftCheek}) {
            cheek.xScale = swell;
            cheek.yScale = 0.75F + puff * 0.45F;
            cheek.zScale = 0.75F + puff * 0.45F;
        }
        rightCheek.x -= puff * 1.0F;
        leftCheek.x += puff * 1.0F;

        // A quick, scurrying run, the tail straight up behind.
        float moving = Math.min(1.0F, limbSwingAmount * 1.4F);
        float stride = limbSwing * 1.7F;
        float front = Mth.cos(stride) * 1.0F * moving;
        float hind = Mth.cos(stride + 2.4F) * 0.9F * moving;
        rightFrontLeg.xRot = front;
        leftFrontLeg.xRot = Mth.cos(stride + 0.7F) * moving;
        rightHindLeg.xRot = hind;
        leftHindLeg.xRot = Mth.cos(stride + 3.0F) * 0.9F * moving;
        body.xRot = Mth.sin(stride) * 0.08F * moving;
        tail.xRot = Mth.lerp(moving, tail.xRot, 1.45F) + Mth.sin(ageInTicks * 0.35F) * 0.07F;
        tail.yRot = Mth.sin(ageInTicks * 0.13F) * 0.12F * (1.0F - moving);

        float actionTicks = chipmunk.getActionTicks() + partialTick;
        if (chipmunk.getAction() == ChipmunkEntity.Action.STUFFING) {
            // Sat up on its rump, both hands cramming seeds into its mouth, the cheeks working.
            body.xRot = -0.9F;
            body.y += 0.2F;
            body.z += 0.8F;
            head.xRot = 0.75F + Mth.sin(actionTicks * 1.6F) * 0.08F;
            head.yRot *= 0.3F;
            float hands = Mth.sin(actionTicks * 1.1F) * 0.2F;
            rightFrontLeg.xRot = -1.3F + hands;
            leftFrontLeg.xRot = -1.3F - hands;
            rightFrontLeg.zRot = 0.35F;
            leftFrontLeg.zRot = -0.35F;
            for (ModelPart haunch : new ModelPart[] {rightHindLeg, leftHindLeg}) {
                haunch.xRot = 0.9F;
                haunch.y -= 0.35F;
                haunch.z -= 1.25F;
            }
            tail.xRot = 1.3F;
            rightCheek.xScale += Mth.sin(actionTicks * 1.6F) * 0.08F;
            leftCheek.xScale += Mth.sin(actionTicks * 1.6F) * 0.08F;
        } else if (chipmunk.getAction() == ChipmunkEntity.Action.DIGGING) {
            // Nose in the grass, paws going.
            body.xRot = 0.22F;
            head.xRot = 0.6F;
            head.yRot = Mth.sin(actionTicks * 0.6F) * 0.2F;
            rightFrontLeg.xRot = -0.4F + Mth.sin(actionTicks * 2.8F) * 0.9F;
            leftFrontLeg.xRot = -0.4F - Mth.sin(actionTicks * 2.8F) * 0.9F;
            tail.xRot = 1.2F;
        }

        if (young) {
            head.xScale = 1.3F;
            head.yScale = 1.3F;
            head.zScale = 1.3F;
        }
    }
}
