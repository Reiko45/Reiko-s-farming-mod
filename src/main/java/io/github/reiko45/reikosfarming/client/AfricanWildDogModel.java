package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wilddog.AfricanWildDogEntity;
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
 * An African wild dog: long-legged and lean, blotched all over in black, white and tan, no two the same, with a black muzzle, a white brush
 * to its tail and great round ears like dishes. A pack sneezes to vote on whether to go hunting. Texture 128x64.
 */
public class AfricanWildDogModel extends CanineModel<AfricanWildDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("african_wild_dog"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.62F;

    public AfricanWildDogModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -4.5F, -7.7F, 7.0F, 9.0F, 8.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F))
                        .texOffs(52, 17).addBox(-3.0F, -3.8F, -0.4F, 6.0F, 6.0F, 5.0F, new CubeDeformation(-0.3F, -0.1F, -0.1F))
                        .texOffs(74, 17).addBox(-3.0F, -4.3F, 3.75F, 6.0F, 7.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.05F))
                        .texOffs(30, 0).addBox(-2.5F, -4.6F, -7.1F, 5.0F, 1.0F, 14.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 9.99F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(68, 0).addBox(-2.5F, -6.8F, -3.0F, 5.0F, 9.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(104, 0).addBox(-3.0F, -3.385F, -3.3F, 6.0F, 6.0F, 6.0F, new CubeDeformation(-0.3F, -0.415F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.7F, -6.5F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-3.5F, -3.2F, -5.0F, 7.0F, 6.0F, 6.0F)
                        .texOffs(78, 29).addBox(-3.0F, -3.8F, -4.1F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(28, 29).addBox(-2.0F, -0.95F, -9.6F, 4.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.25F, 0.0F))
                        .texOffs(14, 38).addBox(-2.0F, -1.3F, -8.4F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.35F, -0.05F, -0.15F))
                        .texOffs(54, 38).addBox(-1.5F, -1.4F, -10.6F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(104, 12).addBox(-2.05F, 1.55F, -9.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F))
                        .texOffs(108, 12).addBox(1.05F, 1.55F, -9.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -6.2F, -1.2F, -0.62F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Great round ears, like dishes.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 38).addBox(-3.0F, -4.7F, -0.5F, 6.0F, 4.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                            .texOffs(64, 38).addBox(-2.0F, -5.8F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, -0.1F))
                            .texOffs(74, 38).addBox(-2.0F, -1.35F, -0.45F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.05F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(3.0F * out, -2.9F, -1.2F, 0.05F, -0.25F * out, 0.42F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(8, 29).addBox(-2.0F, -0.4F, -5.2F, 4.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F))
                        .texOffs(100, 29).addBox(-1.0F, -0.55F, -5.0F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F)),
                PartPose.offset(0.0F, 1.6F, -4.2F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 17).addBox(-1.5F, -2.7F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.15F, -0.3F, -0.2F))
                            .texOffs(40, 17).addBox(-1.5F, 4.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(-0.45F, -0.4F, -0.45F)),
                    PartPose.offset(2.25F * out, 0.41F, -5.3F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 29).addBox(-1.5F, -0.8F, -2.6F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.4F))
                            .texOffs(112, 12).addBox(left ? 0.305F : -1.305F, 0.175F, -2.85F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(116, 12).addBox(left ? -0.479F : -0.521F, 0.175F, -2.85F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(120, 12).addBox(left ? -1.263F : 0.263F, 0.175F, -2.85F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 12.6F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 0).addBox(-1.5F, -2.6F, -2.5F, 3.0F, 9.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.1F)),
                    PartPose.offsetAndRotation(1.85F * out, -1.412F, 5.72F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 17).addBox(-1.5F, -1.2F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 5.4F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 29).addBox(-1.0F, -1.049F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.05F, -0.449F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 38).addBox(-1.5F, -0.8F, -2.52F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.325F, -0.2F, -0.48F))
                            .texOffs(124, 12).addBox(left ? 0.23F : -1.23F, 0.175F, -2.69F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(30, 15).addBox(left ? -0.4805F : -0.5195F, 0.175F, -2.69F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(34, 15).addBox(left ? -1.191F : 0.191F, 0.175F, -2.69F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 5.402F, 0.0F));
        }
        // A white tip to follow through the grass.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(46, 29).addBox(-1.5F, -1.5F, -1.1F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.9F, 7.3F, -0.95F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(62, 29).addBox(-1.5F, -1.5F, -0.8F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.2F, 0.1F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(94, 17).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F))
                        .texOffs(44, 38).addBox(-1.5F, -1.5F, 3.95F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.4F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.4F, 0.15F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(AfricanWildDogEntity dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float partialTick = ageInTicks - dog.tickCount;
        begin(1.25F);
        float lying = dog.getLying(partialTick);
        if (lying < 1.0F) {
            look(netHeadYaw * (1.0F - lying), headPitch * (1.0F - lying));
            trot(limbSwing, limbSwingAmount * (1.0F - lying));
        }
        sleep(lying, ageInTicks);
        lowerNose(dog.getHeadDown(partialTick) * (1.0F - lying));
        warn(dog.getWarning(partialTick));
        raiseNose(dog.getCall(partialTick) * 0.45F);
        wag(ageInTicks, dog.isExcited() ? 0.9F : 0.08F, dog.isExcited() ? 0.35F : 0.08F);
        if (dog.isExcited()) {
            tail.xRot += 0.9F;
        }
        float sneeze = dog.getSneeze(partialTick);
        if (sneeze > 0.0F) {
            // Up, and down with a jerk.
            head.xRot += Mth.sin(sneeze * Mth.TWO_PI) * -0.55F;
            jaw.xRot += 0.2F * sneeze;
            flatten(0.5F * sneeze);
        }
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 10.06F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.649F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.735F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.6F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.094F);
        move(head, k, 0.0F, 0.0F, -1.014F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 3.024F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.805F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.745F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.703F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.125F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.707F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.225F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 1.134F, 0.0F, 0.207F);
        move(neck, k, 0.0F, 0.0F, 1.424F);
        move(head, k, 0.0F, 0.0F, -0.874F);
        both(rightFrontLeg, leftFrontLeg, k, -0.487F, 0.0F, -0.737F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.53F);
        both(rightHindLeg, leftHindLeg, k, 0.013F, 0.0F, -0.207F);
    }

    /** Its nose to the sky. */
    @Override
    protected void raiseNose(float k) {
        move(neck, k, 0.0F, 0.0F, -0.3F);
        move(head, k, 0.0F, 0.0F, -0.75F);
        move(jaw, k, 0.0F, 0.0F, 0.28F);
        both(rightEar, leftEar, k, 0.0F, 0.0F, -0.45F);
    }
}
