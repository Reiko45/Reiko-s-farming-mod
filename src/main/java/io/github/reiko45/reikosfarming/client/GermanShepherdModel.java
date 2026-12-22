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
 * A German shepherd: tan with a black saddle and a black muzzle, big ears straight up, a back that slopes to its hips, and a bushy tail that
 * hangs like a sabre. Guarding, it stands with its ears pricked; facing something down, it shows its teeth. Texture 128x128.
 */
public class GermanShepherdModel extends PetDogModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("german_shepherd"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.72F;

    public GermanShepherdModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.5F, -9.5F, 8.0F, 9.0F, 10.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F))
                        .texOffs(28, 19).addBox(-3.5F, -3.9F, -0.7F, 7.0F, 7.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                        .texOffs(80, 19).addBox(-3.5F, -3.7F, 4.25F, 7.0F, 8.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.15F))
                        .texOffs(36, 0).addBox(-2.5F, -4.9F, -8.6F, 5.0F, 1.0F, 17.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 10.96F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(100, 0).addBox(-3.0F, -6.9F, -3.0F, 6.0F, 9.0F, 5.0F, new CubeDeformation(-0.4F, -0.1F, 0.0F))
                        .texOffs(54, 19).addBox(-3.0F, -3.43F, -3.8F, 6.0F, 6.0F, 7.0F, new CubeDeformation(0.0F, -0.37F, -0.4F))
                        .texOffs(0, 32).addBox(-4.0F, -3.0F, -3.7F, 8.0F, 6.0F, 6.0F, new CubeDeformation(-0.35F, -0.15F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, -7.9F, 0.6F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-3.5F, -3.3F, -5.5F, 7.0F, 6.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(86, 44).addBox(-3.0F, -3.9F, -4.2F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(86, 32).addBox(-2.0F, -0.8F, -10.7F, 4.0F, 3.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F))
                        .texOffs(108, 44).addBox(-1.5F, -1.2F, -9.3F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.3F))
                        .texOffs(118, 19).addBox(-1.5F, -1.3F, -11.6F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.45F, -0.3F, -0.4F))
                        .texOffs(122, 3).addBox(-1.9F, 1.65F, -10.25F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F))
                        .texOffs(122, 5).addBox(0.9F, 1.65F, -10.25F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -6.4F, -1.5F, -0.6F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Big ears, straight up.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 23).addBox(-2.0F, -2.2F, -0.5F, 4.0F, 3.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                            .texOffs(118, 27).addBox(-1.5F, -4.25F, -0.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.45F, -0.05F))
                            .texOffs(122, 0).addBox(-1.0F, -5.45F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.25F, -0.1F)),
                    PartPose.offsetAndRotation(2.4F * out, -3.5F, -1.8F, 0.04F, -0.2F * out, 0.08F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(64, 32).addBox(-2.0F, -0.4F, -5.95F, 4.0F, 2.0F, 7.0F, new CubeDeformation(-0.35F, -0.35F, -0.4F))
                        .texOffs(16, 53).addBox(-1.0F, -0.55F, -5.3F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.25F, -0.1F)),
                PartPose.offset(0.0F, 1.7F, -4.6F));
        // The tan of its chest.
        neck.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(40, 32).addBox(-4.0F, -0.4F, -0.45F, 8.0F, 5.0F, 4.0F, new CubeDeformation(-0.3F, -0.35F, -0.25F))
                        .texOffs(12, 44).addBox(-3.0F, 3.25F, -0.2F, 6.0F, 4.0F, 4.0F, new CubeDeformation(0.05F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, -3.5F, -0.6F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 19).addBox(-1.5F, -2.6F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                            .texOffs(28, 32).addBox(-1.5F, 4.6F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.25F, 0.0F, -0.25F)),
                    PartPose.offset(2.4F * out, 0.44F, -6.5F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 53).addBox(-2.0F, -0.8F, -2.9F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.45F, -0.2F, -0.1F))
                            .texOffs(122, 7).addBox(left ? 0.605F : -1.605F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(122, 9).addBox(left ? -0.473F : -0.527F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(122, 11).addBox(left ? -1.551F : 0.551F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 11.6F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 0).addBox(-2.0F, -2.4F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(-0.25F, 0.0F, -0.1F))
                            .texOffs(48, 44).addBox(-2.0F, -2.0F, 1.7F, 4.0F, 6.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(2.0F * out, -1.292F, 6.68F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 44).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.25F, -0.2F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 5.8F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 44).addBox(-1.5F, -0.97F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.45F, -0.37F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, 4.6F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 53).addBox(-1.5F, -0.8F, -2.805F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.043F, -0.2F, -0.195F))
                            .texOffs(80, 15).addBox(left ? 0.512F : -1.512F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(84, 15).addBox(left ? -0.4749F : -0.5251F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(88, 15).addBox(left ? -1.4617F : 0.4617F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 3.56F, 0.0F));
        }
        // A bushy tail, carried low.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(106, 32).addBox(-1.5F, -1.5F, -1.2F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.8F, 8.7F, -0.95F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(32, 44).addBox(-1.5F, -1.5F, -0.4F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.05F, -0.05F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.18F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(72, 44).addBox(-1.5F, -1.5F, -0.3F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(44, 53).addBox(-1.0F, -1.0F, 3.2F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.35F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void act(PetDogEntity dog, float age, float limbSwing, float limbSwingAmount, float partialTick) {
        if (dog.isAggressive()) {
            warn(1.0F);
            tail.xRot += 0.5F;
            jaw.xRot += Mth.sin(age * 0.9F) * 0.04F;
        } else if (dog.isOnTheJob()) {
            both(rightEar, leftEar, 1.0F, 0.0F, 0.0F, 0.12F);
            neck.xRot -= 0.1F;
        } else {
            pant(age, 0.05F);
        }
    }

    @Override
    protected float muzzle() {
        return 5.5F;
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 8.79F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.989F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.857F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.6F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.131F);
        move(head, k, 0.0F, 0.0F, -1.051F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.784F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.818F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.758F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.629F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.996F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.626F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.199F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.696F, 0.0F, 0.106F);
        move(neck, k, 0.0F, 0.0F, 1.508F);
        move(head, k, 0.0F, 0.0F, -0.958F);
        both(rightFrontLeg, leftFrontLeg, k, -0.122F, 0.0F, -0.576F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.47F);
        both(rightHindLeg, leftHindLeg, k, 0.003F, 0.0F, -0.106F);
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
        move(body, k, 3.879F, 0.0F, -0.624F);
        move(neck, k, 0.0F, 0.0F, 0.281F);
        move(head, k, 0.0F, 0.0F, 0.343F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, 0.624F);
        both(rightHindLeg, leftHindLeg, k, -1.075F, 0.0F, -0.406F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 1.474F);
    }
}
