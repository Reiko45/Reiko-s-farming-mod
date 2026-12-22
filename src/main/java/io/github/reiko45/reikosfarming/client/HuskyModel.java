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

/**
 * A Siberian husky: a wolf's coat with a white mask and white legs, thick prick ears, pale blue eyes, and a brush of a tail curled over its
 * back. It throws up its head and howls at night, and digs its way through snow. Texture 128x128.
 */
public class HuskyModel extends PetDogModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("husky"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.68F;

    public HuskyModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A double coat, for sleeping out in the snow.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.5F, -8.4F, 8.0F, 9.0F, 9.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                        .texOffs(54, 18).addBox(-3.5F, -4.2F, -0.5F, 7.0F, 8.0F, 5.0F, new CubeDeformation(0.0F, -0.4F, -0.1F))
                        .texOffs(28, 18).addBox(-4.0F, -4.3F, 3.35F, 8.0F, 8.0F, 5.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(34, 0).addBox(-3.0F, -4.7F, -7.6F, 6.0F, 1.0F, 15.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 12.18F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(76, 0).addBox(-3.0F, -6.6F, -3.5F, 6.0F, 9.0F, 6.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(78, 18).addBox(-3.5F, -2.795F, -3.8F, 7.0F, 5.0F, 7.0F, new CubeDeformation(-0.2F, -0.005F, -0.3F))
                        .texOffs(0, 31).addBox(-4.0F, -3.1F, -3.9F, 8.0F, 6.0F, 6.0F, new CubeDeformation(0.05F, -0.05F, 0.05F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, -6.8F, 0.6F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-4.0F, -3.8F, -5.0F, 8.0F, 7.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(84, 43).addBox(-3.5F, -4.75F, -4.1F, 7.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.45F, -0.1F))
                        .texOffs(22, 43).addBox(-2.0F, -0.8F, -9.4F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(44, 51).addBox(-1.5F, -1.25F, -8.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F, -0.1F, -0.4F))
                        .texOffs(120, 0).addBox(-1.0F, -1.3F, -10.2F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.4F))
                        .texOffs(96, 31).addBox(-4.5F, -0.4F, -3.5F, 9.0F, 4.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -5.8F, -1.8F, -0.6F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Thick, furry ears, always up.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 51).addBox(-2.0F, -1.6F, -0.95F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.1F, -0.45F))
                            .texOffs(120, 8).addBox(-1.5F, -3.15F, -0.45F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.25F, 0.0F))
                            .texOffs(120, 11).addBox(-1.0F, -4.45F, -0.475F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.35F, -0.075F)),
                    PartPose.offsetAndRotation(2.6F * out, -3.9F, -1.7F, 0.02F, -0.18F * out, 0.1F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(108, 43).addBox(-2.0F, -0.4F, -4.4F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.35F, -0.35F, 0.05F))
                        .texOffs(58, 51).addBox(-1.0F, -0.55F, -4.3F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, -0.05F)),
                PartPose.offset(0.0F, 1.8F, -4.4F));
        // The white of its chest, hanging straight down.
        neck.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(40, 31).addBox(-4.5F, -0.22F, -0.35F, 9.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, -0.22F, -0.2F))
                        .texOffs(0, 43).addBox(-3.5F, 3.7F, -0.1F, 7.0F, 4.0F, 4.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, -3.4F, -3.8F, -0.6F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 18).addBox(-2.0F, -2.8F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.45F, -0.4F, 0.0F))
                            .texOffs(28, 31).addBox(-1.5F, 3.8F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F)),
                    PartPose.offset(2.65F * out, 0.42F, -5.4F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 51).addBox(-2.0F, -0.8F, -2.9F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                            .texOffs(34, 16).addBox(left ? 0.655F : -1.655F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(38, 16).addBox(left ? -0.472F : -0.528F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(42, 16).addBox(left ? -1.599F : 0.599F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 10.4F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 0).addBox(-2.0F, -2.6F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                            .texOffs(72, 43).addBox(-2.0F, -1.8F, 1.7F, 4.0F, 6.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(2.35F * out, -0.924F, 5.8F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 31).addBox(-1.5F, -1.2F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 5.4F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 51).addBox(-1.5F, -0.888F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.35F, -0.288F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 51).addBox(-2.0F, -0.8F, -2.805F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.496F, -0.2F, -0.195F))
                            .texOffs(46, 16).addBox(left ? 0.559F : -1.559F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(50, 16).addBox(left ? -0.4739F : -0.5261F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(54, 16).addBox(left ? -1.5068F : 0.5068F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 2.724F, 0.0F));
        }
        // Curled up over its back.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(40, 43).addBox(-1.5F, -1.5F, -1.1F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, 7.6F, 1.15F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(66, 31).addBox(-2.0F, -2.0F, -0.7F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.4F, 0.85F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(56, 43).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.45F, -0.45F, 0.0F))
                        .texOffs(120, 4).addBox(-1.0F, -1.0F, 3.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.8F, 0.95F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void act(PetDogEntity dog, float age, float limbSwing, float limbSwingAmount, float partialTick) {
        howl(dog.getDoing(PetDogEntity.Doing.HOWLING, partialTick), age);
        dig(dog.getDoing(PetDogEntity.Doing.DIGGING, partialTick), age);
        if (dog.isHitched()) {
            // Leaning into its harness, its tongue out.
            neck.xRot += 0.22F * Math.min(1.0F, limbSwingAmount);
            head.xRot -= 0.18F * Math.min(1.0F, limbSwingAmount);
            pant(age, 0.14F);
        }
    }

    @Override
    protected float muzzle() {
        return 4.4F;
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 7.77F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.894F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -1.088F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -1.5F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.059F);
        move(head, k, 0.0F, 0.0F, -0.979F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.496F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.814F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.754F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.625F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.989F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.622F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.198F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.624F, 0.0F, 0.112F);
        move(neck, k, 0.0F, 0.0F, 1.496F);
        move(head, k, 0.0F, 0.0F, -0.946F);
        both(rightFrontLeg, leftFrontLeg, k, -0.095F, 0.0F, -0.582F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.47F);
        both(rightHindLeg, leftHindLeg, k, 0.017F, 0.0F, -0.112F);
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
        move(body, k, 3.437F, 0.0F, -0.668F);
        move(neck, k, 0.0F, 0.0F, 0.301F);
        move(head, k, 0.0F, 0.0F, 0.368F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, 0.668F);
        both(rightHindLeg, leftHindLeg, k, -1.455F, 0.0F, -0.362F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -0.582F);
    }
}
