package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A Farm Dog: a long-coated sheepdog with a thick white ruff round its neck and chest (where its collar sits), a blaze down its face, ears
 * that stand up and tip forward, white socks, and a low, bushy tail that it carries high when it's working. Told to stay, it sits back on
 * its haunches. Texture 128x128.
 */
public class FarmDogModel extends CanineModel<FarmDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("farm_dog"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.74F;

    public FarmDogModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A long coat, white underneath.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.5F, -8.7F, 8.0F, 9.0F, 9.0F, new CubeDeformation(-0.3F))
                        .texOffs(0, 18).addBox(-3.5F, -4.2F, -1.0F, 7.0F, 8.0F, 6.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F))
                        .texOffs(88, 18).addBox(-4.0F, -4.3F, 3.65F, 8.0F, 8.0F, 5.0F, new CubeDeformation(-0.4F, -0.2F, -0.25F))
                        .texOffs(34, 0).addBox(-2.5F, -4.7F, -8.1F, 5.0F, 1.0F, 16.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(48, 18).addBox(-3.65F, 2.2F, -5.0F, 0.0F, 3.8F, 9.8F, SIDE_FACE)
                        .texOffs(68, 18).addBox(3.65F, 2.2F, -5.0F, 0.0F, 3.8F, 9.8F, SIDE_FACE),
                PartPose.offset(0.0F, 11.98F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(26, 18).addBox(-3.0F, -6.7F, -3.0F, 6.0F, 9.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, -0.1F))
                        .texOffs(28, 32).addBox(-3.0F, -3.34F, -3.3F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.46F, 0.0F))
                        .texOffs(0, 32).addBox(-4.0F, -3.0F, -3.9F, 8.0F, 6.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -1.8F, -7.2F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-3.5F, -3.9F, -5.4F, 7.0F, 7.0F, 7.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                        .texOffs(12, 53).addBox(-3.0F, -4.2F, -4.1F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(98, 32).addBox(-2.0F, -0.8F, -10.4F, 4.0F, 3.0F, 6.0F, new CubeDeformation(-0.25F, -0.2F, -0.2F))
                        .texOffs(34, 53).addBox(-1.5F, -1.25F, -9.0F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                        .texOffs(102, 53).addBox(-1.0F, -1.35F, -11.2F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.4F))
                        .texOffs(30, 44).addBox(-4.0F, -0.4F, -3.2F, 8.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -6.0F, -1.5F, -0.62F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Up halfway, the tips folded over forward.
            PartDefinition ear = head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 53).addBox(-1.5F, -2.5F, -0.95F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.45F))
                            .texOffs(110, 53).addBox(-1.0F, -3.8F, -1.05F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.45F)),
                    PartPose.offsetAndRotation(2.2F * out, -3.7F, -1.5F, 0.02F, -0.24F * out, 0.16F * out));
            ear.addOrReplaceChild(side + "ear_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 60).addBox(-1.5F, -0.25F, -0.65F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.45F, -0.05F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, -3.2F, -0.4F, 0.95F, 0.0F, 0.0F));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(54, 44).addBox(-1.5F, -0.4F, -5.35F, 3.0F, 2.0F, 6.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F))
                        .texOffs(50, 53).addBox(-1.0F, -0.55F, -5.2F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.15F)),
                PartPose.offset(0.0F, 1.8F, -4.5F));
        // The white of its chest, hanging straight down.
        neck.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(52, 32).addBox(-3.5F, -0.1F, -0.4F, 7.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(0, 60).addBox(-3.1F, 4.8F, -0.3F, 6.2F, 3.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.0F, -3.7F, -0.5F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 18).addBox(-1.5F, -2.8F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(0.05F, -0.35F, -0.0F))
                            .texOffs(74, 32).addBox(-1.5F, 3.9F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.25F))
                            .texOffs(86, 32).addBox(left ? 0.0F : 0.0F, 0.4F, 1.3F, 0.0F, 6.8F, 2.2F, SIDE_FACE),
                    PartPose.offset(2.5F * out, 0.42F, -5.85F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 53).addBox(-1.5F, -0.8F, -2.85F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.15F))
                            .texOffs(124, 0).addBox(left ? 0.555F : -1.555F, 0.175F, -3.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 2).addBox(left ? -0.474F : -0.526F, 0.175F, -3.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 4).addBox(left ? -1.503F : 0.503F, 0.175F, -3.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 10.6F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 0).addBox(-2.0F, -2.6F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(-0.25F, -0.2F, -0.4F))
                            .texOffs(88, 44).addBox(-2.0F, -2.0F, 1.65F, 4.0F, 6.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.25F))
                            .texOffs(92, 32).addBox(left ? 0.0F : 0.0F, -0.6F, 2.6F, 0.0F, 6.4F, 2.6F, SIDE_FACE),
                    PartPose.offsetAndRotation(2.2F * out, -1.008F, 6.09F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 44).addBox(-1.5F, -1.2F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 5.4F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 53).addBox(-1.5F, -0.746F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.146F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 53).addBox(-1.5F, -0.8F, -2.7575F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.09F, -0.2F, -0.2425F))
                            .texOffs(124, 6).addBox(left ? 0.465F : -1.465F, 0.175F, -3.165F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 8).addBox(left ? -0.4758F : -0.5242F, 0.175F, -3.165F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 10).addBox(left ? -1.4166F : 0.4166F, 0.175F, -3.165F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 3.008F, 0.0F));
        }
        // Bushy, with a white tip.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(72, 44).addBox(-1.5F, -1.5F, -0.8F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(118, 32).addBox(0.0F, 0.9F, 0.4F, 0.0F, 2.6F, 4.2F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 8.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(0, 44).addBox(-2.0F, -2.0F, -0.4F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                        .texOffs(100, 44).addBox(0.0F, 1.2F, -0.2F, 0.0F, 2.6F, 5.0F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.8F, 0.28F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(110, 44).addBox(-1.5F, -1.5F, -0.3F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                        .texOffs(118, 53).addBox(-1.0F, -1.0F, 3.25F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.35F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(FarmDogEntity dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float partialTick = ageInTicks - dog.tickCount;
        begin(1.3F);
        look(netHeadYaw, headPitch);
        boolean working = dog.isOnTheJob();
        if (dog.isInSittingPose()) {
            sit(1.0F);
        } else {
            trot(limbSwing, limbSwingAmount);
            if (dog.getAction() == FarmDogEntity.ACTION_SNIFFING) {
                lowerNose(1.0F);
                sniff(ageInTicks);
            }
            if (working) {
                tail.xRot += 0.8F;
            }
        }
        if (dog.getMainHandItem().isEmpty()) {
            pant(ageInTicks, 0.06F);
        } else {
            jaw.xRot += 0.22F; // round what it's carrying
        }
        // A lazy wag when it's tame, a quick one on the job.
        if (dog.isTame()) {
            wag(ageInTicks, working ? 0.9F : 0.35F, working ? 0.4F : 0.25F);
        }
        bark(dog.getBarkAnimation(partialTick));
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 7.97F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.88F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.974F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.4F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.04F);
        move(head, k, 0.0F, 0.0F, -0.96F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.544F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.817F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.757F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.63F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.997F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.626F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.199F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.636F, 0.0F, 0.107F);
        move(neck, k, 0.0F, 0.0F, 1.367F);
        move(head, k, 0.0F, 0.0F, -0.817F);
        both(rightFrontLeg, leftFrontLeg, k, -0.107F, 0.0F, -0.577F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.47F);
        both(rightHindLeg, leftHindLeg, k, 0.007F, 0.0F, -0.107F);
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
        move(body, k, 3.587F, 0.0F, -0.642F);
        move(neck, k, 0.0F, 0.0F, 0.289F);
        move(head, k, 0.0F, 0.0F, 0.353F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, 0.642F);
        both(rightHindLeg, leftHindLeg, k, -1.346F, 0.0F, -0.388F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 1.292F);
    }
}
