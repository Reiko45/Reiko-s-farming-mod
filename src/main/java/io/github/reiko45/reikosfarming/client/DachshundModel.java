package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.petdog.PetDogEntity;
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
 * A dachshund: twice as long as any dog its height, on legs that hardly reach the ground, with a long nose, long soft ears, and paws like
 * spades. It goes to ground after badgers with its tail in the air. Texture 128x128.
 */
public class DachshundModel extends PetDogModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("dachshund"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.5F;

    public DachshundModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // Long, and close to the ground.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(54, 0).addBox(-3.0F, -3.5F, -11.5F, 6.0F, 7.0F, 10.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(86, 0).addBox(-3.0F, -3.1F, -2.6F, 6.0F, 6.0F, 10.0F, new CubeDeformation(-0.4F, -0.2F, -0.3F))
                        .texOffs(44, 23).addBox(-3.0F, -3.2F, 6.35F, 6.0F, 6.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.05F))
                        .texOffs(0, 0).addBox(-2.5F, -3.8F, -11.1F, 5.0F, 1.0F, 22.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F)),
                PartPose.offset(0.0F, 18.37F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 23).addBox(-2.5F, -5.8F, -3.0F, 5.0F, 8.0F, 5.0F, new CubeDeformation(-0.35F, -0.15F, -0.35F))
                        .texOffs(66, 23).addBox(-2.5F, -2.66F, -3.3F, 5.0F, 5.0F, 6.0F, new CubeDeformation(0.0F, -0.14F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, -10.1F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(20, 23).addBox(-3.0F, -2.7F, -5.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(54, 17).addBox(-2.5F, -3.25F, -4.2F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.05F, -0.4F))
                        .texOffs(104, 23).addBox(-1.5F, -0.95F, -11.0F, 3.0F, 3.0F, 7.0F, new CubeDeformation(-0.05F, -0.35F, -0.4F))
                        .texOffs(74, 17).addBox(-1.5F, -1.2F, -9.1F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.4F, -0.15F, -0.1F))
                        .texOffs(108, 36).addBox(-1.0F, -1.3F, -11.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, -0.4F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -5.1F, -1.1F, -0.62F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Long, soft ears.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 0).addBox(left ? -0.2F : -0.8F, -0.6F, -2.0F, 1.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.3F))
                            .texOffs(118, 17).addBox(left ? -0.2F : -0.8F, 3.75F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.35F, -0.3F)),
                    PartPose.offsetAndRotation(2.7F * out, -2.1F, -0.7F, 0.0F, -0.1F * out, -0.18F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(14, 36).addBox(-1.5F, 0.0F, -6.15F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.25F, 0.0F, -0.35F))
                        .texOffs(90, 17).addBox(-1.0F, -0.55F, -5.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.25F, 0.0F)),
                PartPose.offset(0.0F, 1.4F, -4.4F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 36).addBox(-1.5F, -2.5F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                            .texOffs(76, 36).addBox(-1.5F, 1.55F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.25F, -0.3F)),
                    PartPose.offset(1.9F * out, 0.33F, -9.0F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 17).addBox(-1.5F, -0.8F, -2.7F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.05F, -0.2F, -0.3F))
                            .texOffs(118, 14).addBox(left ? 0.505F : -1.505F, 0.175F, -3.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(122, 14).addBox(left ? -0.475F : -0.525F, 0.175F, -3.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 23).addBox(left ? -1.455F : 0.455F, 0.175F, -3.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 4.3F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 23).addBox(-1.5F, -2.4F, -2.5F, 3.0F, 6.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(1.65F * out, -0.78F, 8.77F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 36).addBox(-1.5F, -1.2F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 2.8F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 36).addBox(-1.0F, -0.934F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.334F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 1.2F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 36).addBox(-1.5F, -0.8F, -2.615F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.087F, -0.15F, -0.335F))
                            .texOffs(124, 25).addBox(left ? 0.418F : -1.418F, 0.175F, -2.88F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 27).addBox(left ? -0.4767F : -0.5233F, 0.175F, -2.88F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 29).addBox(left ? -1.3715F : 0.3715F, 0.175F, -2.88F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 1.632F, 0.0F));
        }
        // The part of it that stays out of the hole.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(34, 36).addBox(-1.0F, -1.0F, -0.9F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, 10.9F, 0.12F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(48, 36).addBox(-1.0F, -1.0F, -0.7F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.8F, 0.08F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(118, 9).addBox(-0.5F, -0.5F, -0.6F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F, -0.05F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.7F, 0.08F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void act(PetDogEntity dog, float age, float limbSwing, float limbSwingAmount, float partialTick) {
        swingEars(limbSwing, limbSwingAmount);
        // Its long back gives a little as it goes.
        body.zRot += Mth.sin(limbSwing * 0.95F) * 0.05F * Math.min(1.0F, limbSwingAmount);
        float dig = dog.getDoing(PetDogEntity.Doing.DIGGING, partialTick);
        dig(dig, age);
        tail.xRot += 0.8F * dig;
    }

    @Override
    protected float muzzle() {
        return 5.8F;
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 2.48F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.516F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, 0.782F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -0.47F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 0.891F);
        move(head, k, 0.0F, 0.0F, -0.811F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 1.032F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.943F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.883F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.506F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.781F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.491F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.156F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(neck, k, 0.0F, 0.0F, 0.592F);
        move(head, k, 0.0F, 0.0F, -0.042F);
    }

    /** Its nose to the sky. */
    @Override
    protected void raiseNose(float k) {
        move(neck, k, 0.0F, 0.0F, -0.3F);
        move(head, k, 0.0F, 0.0F, -0.75F);
        move(jaw, k, 0.0F, 0.0F, 0.28F);
        both(rightEar, leftEar, k, 0.0F, 0.0F, 0.9F);
    }

    /** Up on its haunches. */
    @Override
    protected void sit(float k) {
        move(body, k, -0.984F, 0.0F, -0.3F);
        move(neck, k, 0.0F, 0.0F, 0.135F);
        move(head, k, 0.0F, 0.0F, 0.165F);
        both(rightFrontLeg, leftFrontLeg, k, 3.659F, 0.0F, 0.3F);
        both(rightHindLeg, leftHindLeg, k, 1.234F, 0.0F, -0.73F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.08F);
    }
}
