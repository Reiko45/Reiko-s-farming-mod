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
 * A pug: small, square and solid, with a flat black face full of folds, great round eyes, velvet button ears and a tail curled up tight as a
 * cinnamon roll. It snuffles; it cocks its head at you; it falls asleep where it stands. Texture 128x64.
 */
public class PugModel extends PetDogModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pug"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.5F;

    public PugModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -6.7F, 8.0F, 8.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                        .texOffs(74, 15).addBox(-3.5F, -3.5F, -0.5F, 7.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F))
                        .texOffs(28, 15).addBox(-3.5F, -3.7F, 2.15F, 7.0F, 7.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.45F))
                        .texOffs(60, 0).addBox(-2.5F, -4.1F, -6.1F, 5.0F, 1.0F, 12.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 16.04F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(52, 15).addBox(-3.0F, -4.7F, -3.0F, 6.0F, 7.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(0, 15).addBox(-3.5F, -2.39F, -3.8F, 7.0F, 5.0F, 7.0F, new CubeDeformation(-0.2F, -0.41F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -5.1F, 0.5F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-4.0F, -4.6F, -5.0F, 8.0F, 8.0F, 7.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F))
                        .texOffs(0, 27).addBox(-3.5F, -5.05F, -3.9F, 7.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.05F, -0.1F))
                        .texOffs(50, 27).addBox(-2.5F, -0.15F, -6.0F, 5.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F))
                        .texOffs(112, 10).addBox(-2.0F, -0.9F, -5.7F, 4.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(120, 15).addBox(-1.0F, -0.9F, -6.9F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -3.4F, -2.1F, -0.5F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Button ears, soft as velvet.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 27).addBox(-1.5F, -0.45F, -1.6F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.05F, 0.0F))
                            .texOffs(106, 22).addBox(-1.5F, -0.25F, -2.1F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.1F)),
                    PartPose.offsetAndRotation(3.9F * out, -3.6F, -1.9F, 0.15F, -0.3F * out, 0.35F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(64, 27).addBox(-2.0F, -0.45F, -2.1F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.45F, -0.2F))
                        .texOffs(96, 22).addBox(-1.0F, -0.45F, -2.9F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.25F, -0.3F)),
                PartPose.offset(0.0F, 2.2F, -3.6F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(-1.5F, -2.4F, -2.0F, 3.0F, 6.0F, 4.0F, new CubeDeformation(-0.05F, 0.0F, -0.3F))
                            .texOffs(96, 15).addBox(-1.5F, 2.8F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                    PartPose.offset(2.45F * out, 0.36F, -4.4F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 27).addBox(-1.5F, -0.8F, -2.55F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, -0.45F))
                            .texOffs(124, 10).addBox(left ? 0.455F : -1.455F, 0.175F, -2.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(60, 13).addBox(left ? -0.476F : -0.524F, 0.175F, -2.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(64, 13).addBox(left ? -1.407F : 0.407F, 0.175F, -2.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 6.6F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 0).addBox(-2.0F, -2.8F, -2.5F, 4.0F, 8.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                    PartPose.offsetAndRotation(2.15F * out, -0.828F, 4.61F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 15).addBox(-1.5F, -1.1F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 4.0F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 27).addBox(-1.5F, -0.8725F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.45F, -0.2725F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, 2.4F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 27).addBox(-1.5F, -0.8F, -1.9725F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.184F, -0.2F, -0.0275F))
                            .texOffs(68, 13).addBox(left ? 0.371F : -1.371F, 0.175F, -2.595F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(72, 13).addBox(left ? -0.4777F : -0.5223F, 0.175F, -2.595F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(76, 13).addBox(left ? -1.3264F : 0.3264F, 0.175F, -2.595F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 1.755F, 0.0F));
        }
        // A tail like a cinnamon roll.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(90, 27).addBox(-1.0F, -1.0F, -0.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, 6.3F, 1.35F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(100, 27).addBox(-1.0F, -1.0F, -0.75F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F, -0.15F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.7F, 1.25F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(114, 22).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.3F, 0.0F, 1.7F, 1.35F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void act(PetDogEntity dog, float age, float limbSwing, float limbSwingAmount, float partialTick) {
        float nap = dog.getDoing(PetDogEntity.Doing.NAPPING, partialTick);
        if (nap > 0.0F) {
            head.yRot *= 1.0F - nap;
            neck.yRot *= 1.0F - nap;
            snore(nap, age);
        } else {
            // Its head on one side, now and then, as if it hadn't quite caught that.
            head.zRot += Mth.clamp(Mth.sin(age * 0.045F) * 6.0F - 4.8F, 0.0F, 1.0F) * 0.38F;
            pant(age, 0.06F);
        }
    }

    @Override
    protected float muzzle() {
        return 1.9F;
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 4.51F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.623F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.061F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -1.7F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 0.686F);
        move(head, k, 0.0F, 0.0F, -0.606F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 1.584F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.827F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.767F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.616F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.974F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.612F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.195F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(neck, k, 0.0F, 0.0F, 1.442F);
        move(head, k, 0.0F, 0.0F, -0.892F);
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
        move(body, k, 1.813F, 0.0F, -0.417F);
        move(neck, k, 0.0F, 0.0F, 0.188F);
        move(head, k, 0.0F, 0.0F, 0.229F);
        both(rightFrontLeg, leftFrontLeg, k, -0.0F, 0.0F, 0.417F);
        both(rightHindLeg, leftHindLeg, k, 0.068F, 0.0F, -0.613F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -1.033F);
    }
}
