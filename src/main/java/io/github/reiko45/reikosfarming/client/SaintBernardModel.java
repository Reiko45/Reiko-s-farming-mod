package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.petdog.PetDogEntity;
import io.github.reiko45.reikosfarming.petdog.SaintBernardEntity;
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
 * A Saint Bernard: a mountain of a dog in red and white, with a great square head, drooping eyes, jowls, and paws like plates. With a keg on,
 * it carries it under its chin on its way to whoever's in trouble. Texture 128x128.
 */
public class SaintBernardModel extends PetDogModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("saint_bernard"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.84F;

    private final ModelPart keg;

    public SaintBernardModel(ModelPart root) {
        super(root);
        this.keg = neck.getChild("keg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -5.0F, -9.7F, 10.0F, 10.0F, 10.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F))
                        .texOffs(22, 20).addBox(-4.5F, -4.6F, -0.6F, 9.0F, 9.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F))
                        .texOffs(90, 0).addBox(-4.5F, -5.3F, 4.05F, 9.0F, 10.0F, 6.0F, new CubeDeformation(0.05F, -0.25F, -0.4F))
                        .texOffs(40, 0).addBox(-3.5F, -5.5F, -9.1F, 7.0F, 1.0F, 18.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 11.1F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(82, 20).addBox(-3.5F, -6.8F, -3.5F, 7.0F, 9.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(0, 36).addBox(-4.0F, -3.385F, -4.3F, 8.0F, 6.0F, 8.0F, new CubeDeformation(-0.2F, -0.415F, -0.4F))
                        .texOffs(32, 36).addBox(-4.5F, -3.4F, -4.4F, 9.0F, 7.0F, 7.0F, new CubeDeformation(0.05F, -0.15F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -8.4F, 0.6F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(52, 20).addBox(-4.0F, -4.5F, -5.6F, 8.0F, 8.0F, 7.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(42, 60).addBox(-3.5F, -5.35F, -4.8F, 7.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.45F, -0.4F))
                        .texOffs(26, 50).addBox(-2.5F, -1.2F, -10.6F, 5.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, -0.4F))
                        .texOffs(82, 69).addBox(-2.0F, -1.55F, -8.9F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F, 0.0F, -0.05F))
                        .texOffs(108, 69).addBox(-1.5F, -1.45F, -11.2F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.15F, -0.4F))
                        .texOffs(110, 36).addBox(-3.4F, 0.25F, -10.2F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.4F, -0.05F, -0.4F))
                        .texOffs(68, 50).addBox(1.4F, 0.25F, -10.2F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.4F, -0.05F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -5.9F, -2.3F, -0.6F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Soft ears that hang.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 60).addBox(left ? -0.65F : -1.35F, -0.7F, -2.0F, 2.0F, 5.0F, 4.0F, new CubeDeformation(-0.35F, -0.1F, 0.0F))
                            .texOffs(98, 69).addBox(left ? -0.65F : -1.35F, 3.7F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.45F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(3.9F * out, -3.0F, -1.6F, 0.0F, -0.14F * out, -0.2F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(68, 60).addBox(-2.0F, -0.3F, -5.1F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, -0.1F))
                        .texOffs(66, 69).addBox(-1.5F, -0.55F, -5.0F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.4F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 2.2F, -4.8F, 0.1F, 0.0F, 0.0F));
        // The white of its chest.
        neck.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(64, 36).addBox(-5.0F, -0.42F, -0.55F, 10.0F, 6.0F, 5.0F, new CubeDeformation(-0.4F, -0.42F, -0.4F))
                        .texOffs(0, 50).addBox(-4.0F, 3.95F, -0.3F, 8.0F, 5.0F, 5.0F, new CubeDeformation(-0.15F, -0.3F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -3.4F, -4.2F, -0.6F, 0.0F, 0.0F));
        // A little barrel with brass hoops, on its collar.
        neck.addOrReplaceChild("keg", CubeListBuilder.create()
                        .texOffs(88, 60).addBox(-3.0F, 1.0F, -3.3F, 6.0F, 4.0F, 4.0F, new CubeDeformation(-0.4F))
                        .texOffs(108, 60).addBox(-2.0F, 1.0F, -3.3F, 4.0F, 4.0F, 4.0F)
                        .texOffs(100, 50).addBox(-2.05F, 0.5F, -3.8F, 1.0F, 5.0F, 5.0F, new CubeDeformation(-0.15F, -0.3F, -0.3F))
                        .texOffs(112, 50).addBox(1.05F, 0.5F, -3.8F, 1.0F, 5.0F, 5.0F, new CubeDeformation(-0.15F, -0.3F, -0.3F))
                        .texOffs(120, 8).addBox(-0.5F, 2.5F, -4.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F))
                        .texOffs(120, 4).addBox(-2.0F, -1.4F, -1.2F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F))
                        .texOffs(124, 4).addBox(1.0F, -1.4F, -1.2F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -4.0F, -0.6F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 20).addBox(-2.0F, -2.5F, -2.5F, 4.0F, 8.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.1F))
                            .texOffs(94, 36).addBox(-2.0F, 4.6F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                    PartPose.offset(2.9F * out, 0.5F, -6.6F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 69).addBox(-2.5F, -0.8F, -3.8F, 5.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F))
                            .texOffs(124, 8).addBox(left ? 1.155F : -2.155F, 0.175F, -4.25F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(120, 10).addBox(left ? -0.462F : -0.538F, 0.175F, -4.25F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 10).addBox(left ? -2.079F : 1.079F, 0.175F, -4.25F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 11.4F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 20).addBox(-2.5F, -2.8F, -3.0F, 5.0F, 10.0F, 6.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                            .texOffs(30, 60).addBox(-2.0F, -2.2F, 1.9F, 4.0F, 7.0F, 2.0F, new CubeDeformation(-0.05F, -0.35F, -0.15F)),
                    PartPose.offsetAndRotation(2.65F * out, -1.052F, 6.96F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 50).addBox(-2.0F, -1.1F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 6.0F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 69).addBox(-1.5F, -0.6705F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, -0.0705F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 69).addBox(-2.0F, -0.8F, -3.685F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.026F, -0.2F, -0.315F))
                            .texOffs(120, 12).addBox(left ? 1.029F : -2.029F, 0.175F, -4.02F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 12).addBox(left ? -0.4645F : -0.5355F, 0.175F, -4.02F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(120, 14).addBox(left ? -1.958F : 0.958F, 0.175F, -4.02F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 3.159F, 0.0F));
        }
        // A heavy, feathered tail.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 60).addBox(-1.5F, -1.5F, -1.1F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -3.8F, 9.2F, -0.8F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(48, 50).addBox(-2.0F, -2.0F, -0.7F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.2F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(0, 69).addBox(-1.5F, -1.5F, -0.7F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F))
                        .texOffs(120, 0).addBox(-1.0F, -1.0F, 3.3F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.6F, 0.45F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void act(PetDogEntity dog, float age, float limbSwing, float limbSwingAmount, float partialTick) {
        swingEars(limbSwing, limbSwingAmount);
        keg.visible = dog instanceof SaintBernardEntity rescuer && rescuer.hasKeg();
        // It hangs straight down, and swings.
        keg.xRot -= neck.xRot + body.xRot - neck.getInitialPose().xRot;
        keg.zRot = Mth.sin(limbSwing * 0.95F) * 0.16F * Math.min(1.0F, limbSwingAmount);
        pant(age, 0.08F);
    }

    @Override
    protected float muzzle() {
        return 5.0F;
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 8.05F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 2.544F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.874F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.45F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.014F);
        move(head, k, 0.0F, 0.0F, -0.934F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.736F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.819F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.759F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.622F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.983F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.618F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.197F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.684F, 0.0F, 0.101F);
        move(neck, k, 0.0F, 0.0F, 1.261F);
        move(head, k, 0.0F, 0.0F, -0.711F);
        both(rightFrontLeg, leftFrontLeg, k, -0.111F, 0.0F, -0.571F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.47F);
        both(rightHindLeg, leftHindLeg, k, 0.013F, 0.0F, -0.101F);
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
        move(body, k, 3.527F, 0.0F, -0.551F);
        move(neck, k, 0.0F, 0.0F, 0.248F);
        move(head, k, 0.0F, 0.0F, 0.303F);
        both(rightFrontLeg, leftFrontLeg, k, -0.0F, 0.0F, 0.551F);
        both(rightHindLeg, leftHindLeg, k, -1.113F, 0.0F, -0.479F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 1.251F);
    }
}
