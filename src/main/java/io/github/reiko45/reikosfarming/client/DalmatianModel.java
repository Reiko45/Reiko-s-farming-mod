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
 * A Dalmatian: a lean, long-legged white dog, spotted all over, with soft ears that hang and a tail like a whip. It stamps on fires with its
 * front paws, one after the other. Texture 128x128.
 */
public class DalmatianModel extends PetDogModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("dalmatian"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.68F;

    public DalmatianModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -4.5F, -8.7F, 7.0F, 9.0F, 9.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(0, 18).addBox(-3.0F, -4.3F, -0.9F, 6.0F, 7.0F, 6.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F))
                        .texOffs(24, 18).addBox(-3.5F, -4.3F, 3.75F, 7.0F, 7.0F, 5.0F, new CubeDeformation(-0.4F, -0.1F, -0.35F))
                        .texOffs(32, 0).addBox(-2.5F, -4.8F, -8.1F, 5.0F, 1.0F, 16.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 10.37F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-2.5F, -7.6F, -3.0F, 5.0F, 10.0F, 5.0F, new CubeDeformation(-0.25F, -0.35F, -0.25F))
                        .texOffs(48, 18).addBox(-3.0F, -3.52F, -3.3F, 6.0F, 6.0F, 6.0F, new CubeDeformation(-0.4F, -0.28F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.9F, -7.2F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(72, 18).addBox(-3.0F, -3.3F, -5.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(0, 40).addBox(-2.5F, -3.7F, -4.2F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(108, 18).addBox(-2.0F, -0.8F, -10.3F, 4.0F, 3.0F, 6.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                        .texOffs(48, 40).addBox(-1.5F, -1.3F, -8.6F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.05F, 0.05F))
                        .texOffs(80, 40).addBox(-1.0F, -1.3F, -11.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -6.9F, -1.2F, -0.55F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Soft, spotted ears, close to its cheeks.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 31).addBox(left ? -0.2F : -0.8F, -0.7F, -2.0F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                            .texOffs(72, 40).addBox(left ? -0.2F : -0.8F, 2.75F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.25F, -0.3F)),
                    PartPose.offsetAndRotation(2.9F * out, -2.6F, -1.3F, 0.0F, -0.1F * out, -0.16F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(12, 31).addBox(-1.5F, -0.45F, -5.2F, 3.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.45F, -0.2F))
                        .texOffs(110, 31).addBox(-1.0F, -0.55F, -5.1F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.25F, -0.4F)),
                PartPose.offset(0.0F, 1.8F, -4.6F));
        // The front of its neck, hanging straight down.
        neck.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(30, 31).addBox(-2.5F, -0.28F, -0.15F, 5.0F, 5.0F, 3.0F, new CubeDeformation(-0.05F, -0.28F, 0.0F))
                        .texOffs(80, 31).addBox(-2.5F, 3.55F, 0.1F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, 0.05F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, -2.9F, -0.55F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(-1.5F, -2.6F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.15F, -0.2F, -0.15F))
                            .texOffs(96, 18).addBox(-1.5F, 4.4F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F)),
                    PartPose.offset(2.25F * out, 0.43F, -5.95F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 40).addBox(-1.5F, -0.8F, -2.7F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.15F, -0.2F, -0.3F))
                            .texOffs(112, 12).addBox(left ? 0.405F : -1.405F, 0.175F, -3.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(116, 12).addBox(left ? -0.477F : -0.523F, 0.175F, -3.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(120, 12).addBox(left ? -1.359F : 0.359F, 0.175F, -3.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 12.2F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 0).addBox(-2.0F, -2.4F, -2.5F, 4.0F, 9.0F, 5.0F, new CubeDeformation(-0.45F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(1.9F * out, -1.444F, 6.2F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 31).addBox(-1.5F, -1.1F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 5.8F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 31).addBox(-1.0F, -1.01F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.05F, -0.41F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 40).addBox(-1.5F, -0.8F, -2.615F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.231F, -0.2F, -0.385F))
                            .texOffs(124, 12).addBox(left ? 0.324F : -1.324F, 0.175F, -2.88F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(74, 15).addBox(left ? -0.4786F : -0.5214F, 0.175F, -2.88F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(78, 15).addBox(left ? -1.2812F : 0.2812F, 0.175F, -2.88F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 4.48F, 0.0F));
        }
        // A tail like a whip.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(46, 31).addBox(-1.0F, -1.0F, -1.2F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -3.3F, 8.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(96, 31).addBox(-1.0F, -1.0F, -0.4F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.22F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(62, 40).addBox(-0.5F, -0.5F, -0.3F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.3F, 0.25F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void act(PetDogEntity dog, float age, float limbSwing, float limbSwingAmount, float partialTick) {
        swingEars(limbSwing, limbSwingAmount);
        float stamp = dog.getDoing(PetDogEntity.Doing.STAMPING, partialTick);
        if (stamp > 0.0F) {
            float beat = Mth.sin(age * 1.1F);
            rightFrontLeg.xRot -= Math.max(0.0F, beat) * 0.85F * stamp;
            leftFrontLeg.xRot -= Math.max(0.0F, -beat) * 0.85F * stamp;
            neck.xRot += 0.35F * stamp;
            body.xRot -= Math.abs(beat) * 0.05F * stamp;
        }
        if (limbSwingAmount > 0.7F) {
            pant(age, 0.1F);
        }
    }

    @Override
    protected float muzzle() {
        return 5.0F;
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 9.48F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.857F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.699F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -0.45F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.19F);
        move(head, k, 0.0F, 0.0F, -1.11F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.928F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.811F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.751F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.662F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.053F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.662F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.211F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 1.098F, 0.0F, 0.182F);
        move(neck, k, 0.0F, 0.0F, 1.375F);
        move(head, k, 0.0F, 0.0F, -0.825F);
        both(rightFrontLeg, leftFrontLeg, k, -0.493F, 0.0F, -0.712F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.53F);
        both(rightHindLeg, leftHindLeg, k, -0.002F, 0.0F, -0.182F);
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
        move(body, k, 4.829F, 0.0F, -0.901F);
        move(neck, k, 0.0F, 0.0F, 0.406F);
        move(head, k, 0.0F, 0.0F, 0.496F);
        both(rightFrontLeg, leftFrontLeg, k, -0.0F, 0.0F, 0.901F);
        both(rightHindLeg, leftHindLeg, k, -2.414F, 0.0F, -0.129F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.701F);
    }
}
