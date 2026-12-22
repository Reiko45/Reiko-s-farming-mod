package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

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

/**
 * A golden retriever: a big gold dog with a soft, broad head, hanging ears, and long feathering down its chest, its legs, its belly and its
 * tail, which never stops. Whatever it's fetching it carries in its mouth. Texture 128x128.
 */
public class GoldenRetrieverModel extends PetDogModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("golden_retriever"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.7F;

    public GoldenRetrieverModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.5F, -8.7F, 8.0F, 9.0F, 9.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F))
                        .texOffs(48, 18).addBox(-3.5F, -4.3F, -0.9F, 7.0F, 8.0F, 6.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                        .texOffs(0, 33).addBox(-4.0F, -4.4F, 3.75F, 8.0F, 8.0F, 5.0F, new CubeDeformation(-0.3F, -0.1F, -0.25F))
                        .texOffs(34, 0).addBox(-3.0F, -4.9F, -8.1F, 6.0F, 1.0F, 16.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                        .texOffs(68, 33).addBox(-3.5F, 3.65F, -5.9F, 7.0F, 2.0F, 9.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F))
                        .texOffs(78, 0).addBox(-3.75F, 2.4F, -5.4F, 0.0F, 4.4F, 10.4F, SIDE_FACE)
                        .texOffs(100, 0).addBox(3.75F, 2.4F, -5.4F, 0.0F, 4.4F, 10.4F, SIDE_FACE),
                PartPose.offset(0.0F, 11.76F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(74, 18).addBox(-3.0F, -6.7F, -3.0F, 6.0F, 9.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(96, 18).addBox(-3.5F, -3.34F, -3.8F, 7.0F, 6.0F, 7.0F, new CubeDeformation(-0.4F, -0.46F, -0.4F))
                        .texOffs(26, 33).addBox(-3.5F, -2.9F, -3.8F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.05F, -0.25F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, -7.3F, 0.6F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(20, 18).addBox(-3.5F, -4.0F, -5.5F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                        .texOffs(36, 56).addBox(-3.0F, -4.3F, -4.1F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F))
                        .texOffs(24, 46).addBox(-2.5F, -0.8F, -10.3F, 5.0F, 3.0F, 6.0F, new CubeDeformation(-0.45F, -0.1F, -0.4F))
                        .texOffs(0, 64).addBox(-2.0F, -1.35F, -8.5F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.45F, -0.1F, -0.1F))
                        .texOffs(16, 64).addBox(-1.5F, -1.35F, -10.9F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -5.9F, -1.5F, -0.6F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Soft ears, hanging level with its eyes.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 46).addBox(left ? -0.7F : -1.3F, -0.9F, -2.0F, 2.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, -0.1F))
                            .texOffs(116, 56).addBox(left ? -0.2F : -0.8F, 3.4F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(3.4F * out, -2.7F, -1.6F, 0.0F, -0.12F * out, -0.14F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(70, 46).addBox(-2.0F, -0.4F, -5.15F, 4.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, -0.4F, -0.25F))
                        .texOffs(90, 56).addBox(-1.0F, -0.55F, -5.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.25F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 1.8F, -4.6F, 0.22F, 0.0F, 0.0F));
        // The long pale fur down its chest.
        neck.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(100, 33).addBox(-3.0F, -0.2F, -0.4F, 6.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(26, 64).addBox(-2.9F, 4.4F, -0.3F, 5.8F, 3.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -2.6F, -3.5F, -0.42F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 33).addBox(-2.0F, -2.7F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                            .texOffs(0, 46).addBox(-1.5F, 4.1F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F))
                            .texOffs(122, 0).addBox(left ? 0.0F : 0.0F, 0.4F, 1.4F, 0.0F, 7.4F, 2.6F, SIDE_FACE),
                    PartPose.offset(2.5F * out, 0.44F, -5.9F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 56).addBox(-2.0F, -0.8F, -2.9F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                            .texOffs(122, 11).addBox(left ? 0.655F : -1.655F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(122, 13).addBox(left ? -0.472F : -0.528F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 18).addBox(left ? -1.599F : 0.599F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 10.8F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 18).addBox(-2.0F, -2.5F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                            .texOffs(106, 46).addBox(-2.0F, -2.0F, 1.6F, 4.0F, 6.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.3F))
                            .texOffs(120, 33).addBox(left ? 0.0F : 0.0F, -0.6F, 2.4F, 0.0F, 6.8F, 3.0F, SIDE_FACE),
                    PartPose.offsetAndRotation(2.25F * out, -1.124F, 6.19F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 46).addBox(-1.5F, -1.2F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.15F, -0.4F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 5.6F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 56).addBox(-1.5F, -0.677F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.35F, -0.077F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 56).addBox(-2.0F, -0.8F, -2.805F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.496F, -0.2F, -0.195F))
                            .texOffs(124, 20).addBox(left ? 0.559F : -1.559F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 22).addBox(left ? -0.4739F : -0.5261F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 24).addBox(left ? -1.5068F : 0.5068F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 3.146F, 0.0F));
        }
        // A flag of a tail, fringed underneath.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(90, 46).addBox(-1.5F, -1.5F, -0.8F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                        .texOffs(118, 46).addBox(0.0F, 0.8F, 0.2F, 0.0F, 3.0F, 4.4F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.5F, 8.1F, 0.05F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(10, 56).addBox(-1.0F, -1.0F, -0.3F, 2.0F, 2.0F, 5.0F)
                        .texOffs(12, 46).addBox(0.0F, 0.8F, -0.2F, 0.0F, 4.0F, 5.2F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.12F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(104, 56).addBox(-1.0F, -1.0F, -0.2F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(0, 56).addBox(0.0F, 0.6F, -0.1F, 0.0F, 3.0F, 4.6F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.5F, 0.15F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void act(PetDogEntity dog, float age, float limbSwing, float limbSwingAmount, float partialTick) {
        swingEars(limbSwing, limbSwingAmount);
        if (dog.getMainHandItem().isEmpty()) {
            pant(age, 0.1F);
        } else {
            // Proud of it.
            neck.xRot -= 0.12F;
            tail.xRot += 0.35F;
        }
    }

    @Override
    protected float muzzle() {
        return 4.9F;
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 7.09F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 2.946F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, 0.11F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -0.4F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.117F);
        move(head, k, 0.0F, 0.0F, -1.037F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.592F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.816F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.756F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.629F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.995F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.626F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.199F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.648F, 0.0F, 0.107F);
        move(neck, k, 0.0F, 0.0F, 1.519F);
        move(head, k, 0.0F, 0.0F, -0.969F);
        both(rightFrontLeg, leftFrontLeg, k, -0.107F, 0.0F, -0.577F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.47F);
        both(rightHindLeg, leftHindLeg, k, 0.009F, 0.0F, -0.107F);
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
        move(body, k, 3.686F, 0.0F, -0.655F);
        move(neck, k, 0.0F, 0.0F, 0.295F);
        move(head, k, 0.0F, 0.0F, 0.36F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, 0.655F);
        both(rightHindLeg, leftHindLeg, k, -1.406F, 0.0F, -0.375F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.505F);
    }
}
