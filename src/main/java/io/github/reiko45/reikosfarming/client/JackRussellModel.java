package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.dog.JackRussellEntity;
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
 * A Jack Russell Terrier: a small white dog with a painted face, ears folded over like the flaps of envelopes, a short tail that sticks up
 * and is hardly ever still, and front paws that dig. Texture 128x64.
 */
public class JackRussellModel extends CanineModel<FarmDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("jack_russell_terrier"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.5F;

    public JackRussellModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.5F, -6.8F, 6.0F, 7.0F, 7.0F, new CubeDeformation(-0.2F))
                        .texOffs(40, 14).addBox(-2.5F, -3.2F, -0.6F, 5.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(0, 14).addBox(-3.0F, -3.4F, 2.65F, 6.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.05F))
                        .texOffs(26, 0).addBox(-2.0F, -3.8F, -6.1F, 4.0F, 1.0F, 12.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 15.67F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(98, 0).addBox(-2.0F, -4.9F, -2.5F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.1F))
                        .texOffs(20, 14).addBox(-2.5F, -2.48F, -2.8F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.1F, -0.32F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, -5.4F, 0.45F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-3.0F, -3.2F, -4.9F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, -0.3F))
                        .texOffs(100, 14).addBox(-2.5F, -3.35F, -4.2F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.05F, -0.4F))
                        .texOffs(58, 14).addBox(-2.0F, -0.9F, -9.0F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.35F, -0.4F, -0.3F))
                        .texOffs(72, 24).addBox(-1.5F, -1.05F, -7.3F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.1F, -0.1F))
                        .texOffs(84, 24).addBox(-1.0F, -1.175F, -9.65F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.375F, -0.4F))
                        .texOffs(120, 9).addBox(-1.7F, 1.25F, -8.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F))
                        .texOffs(124, 9).addBox(0.7F, 1.25F, -8.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -4.3F, -0.9F, -0.45F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Button ears: up a little way, and folded over forward.
            PartDefinition ear = head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 24).addBox(-1.5F, -1.45F, -0.45F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.15F, -0.05F)),
                    PartPose.offsetAndRotation(2.3F * out, -2.6F, -1.5F, 0.1F, -0.35F * out, 0.5F * out));
            ear.addOrReplaceChild(side + "ear_flap", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 24).addBox(-1.5F, -2.55F, -0.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F, -0.25F, -0.15F))
                            .texOffs(114, 9).addBox(-1.0F, -3.1F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, -1.15F, 0.0F, 2.25F, 0.0F, 0.0F));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-1.5F, 0.0F, -4.4F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.05F, 0.05F, 0.05F))
                        .texOffs(16, 24).addBox(-1.0F, -0.55F, -4.2F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                PartPose.offset(0.0F, 1.4F, -4.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 0).addBox(-1.5F, -2.5F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                            .texOffs(76, 14).addBox(-1.5F, 2.4F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.45F, -0.4F, -0.45F)),
                    PartPose.offset(1.9F * out, 0.33F, -4.5F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 24).addBox(-1.5F, -0.8F, -1.85F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.35F, -0.2F, -0.15F))
                            .texOffs(58, 22).addBox(left ? 0.205F : -1.205F, 0.175F, -2.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(62, 22).addBox(left ? -0.481F : -0.519F, 0.175F, -2.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(66, 22).addBox(left ? -1.167F : 0.167F, 0.175F, -2.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 7.0F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 0).addBox(-1.5F, -2.8F, -2.5F, 3.0F, 8.0F, 5.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(1.65F * out, -0.948F, 4.62F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 14).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.15F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 4.0F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 14).addBox(-1.0F, -0.7165F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.1165F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 2.6F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 24).addBox(-1.5F, -0.8F, -1.7825F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.419F, -0.2F, -0.2175F))
                            .texOffs(70, 22).addBox(left ? 0.136F : -1.136F, 0.175F, -2.215F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(74, 22).addBox(left ? -0.4824F : -0.5176F, 0.175F, -2.215F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(78, 22).addBox(left ? -1.1008F : 0.1008F, 0.175F, -2.215F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 2.067F, 0.0F));
        }
        // A short tail, straight up.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(52, 24).addBox(-1.0F, -1.0F, -0.7F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F, -0.15F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 6.2F, 0.75F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(62, 24).addBox(-1.0F, -1.0F, -0.6F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.12F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(108, 24).addBox(-0.5F, -0.5F, -0.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.9F, 0.12F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(FarmDogEntity dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float partialTick = ageInTicks - dog.tickCount;
        begin(1.3F);
        look(netHeadYaw, headPitch);
        boolean busy = dog.isOnTheJob();
        if (dog.isInSittingPose()) {
            sit(1.0F);
        } else {
            trot(limbSwing, limbSwingAmount);
            if (dog.getAction() == FarmDogEntity.ACTION_SNIFFING) {
                lowerNose(1.0F);
                sniff(ageInTicks);
            }
            if (dog instanceof JackRussellEntity terrier) {
                float dig = terrier.getDig(partialTick);
                if (dig > 0.0F) {
                    // Nose down the hole, the earth flying out behind it.
                    lowerNose(dig);
                    rightFrontLeg.xRot += (-0.5F + Mth.sin(ageInTicks * 1.5F) * 0.7F) * dig;
                    leftFrontLeg.xRot += (-0.5F - Mth.sin(ageInTicks * 1.5F) * 0.7F) * dig;
                    body.zRot = Mth.sin(ageInTicks * 0.75F) * 0.05F * dig;
                }
            }
        }
        wag(ageInTicks, dog.isTame() ? busy ? 1.1F : 0.6F : 0.1F, dog.isTame() ? 0.4F : 0.1F);
        bark(dog.getBarkAnimation(partialTick));
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 5.18F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.325F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.325F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -1.1F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.129F);
        move(head, k, 0.0F, 0.0F, -1.049F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 1.68F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.825F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.765F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.626F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.99F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.622F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.198F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.21F, 0.0F, 0.046F);
        move(neck, k, 0.0F, 0.0F, 1.339F);
        move(head, k, 0.0F, 0.0F, -0.789F);
        both(rightFrontLeg, leftFrontLeg, k, 0.163F, 0.0F, -0.456F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.41F);
        both(rightHindLeg, leftHindLeg, k, 0.002F, 0.0F, -0.046F);
    }

    /** Its nose to the sky. */
    @Override
    protected void raiseNose(float k) {
        move(neck, k, 0.0F, 0.0F, -0.3F);
        move(head, k, 0.0F, 0.0F, -0.75F);
        move(jaw, k, 0.0F, 0.0F, 0.28F);
        both(rightEar, leftEar, k, 0.0F, 0.0F, -0.45F);
    }

    /** Up on its haunches. */
    @Override
    protected void sit(float k) {
        move(body, k, 2.321F, 0.0F, -0.53F);
        move(neck, k, 0.0F, 0.0F, 0.239F);
        move(head, k, 0.0F, 0.0F, 0.292F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, 0.53F);
        both(rightHindLeg, leftHindLeg, k, -0.536F, 0.0F, -0.5F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -0.32F);
    }
}
