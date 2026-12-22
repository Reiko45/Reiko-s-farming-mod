package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.dog.GreatPyreneesEntity;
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
 * A Great Pyrenees: a great white bear of a dog, deep in fur from its ruff to its breeches, with small ears that hang, dark eyes and a
 * plume of a tail with a hook at its end. Watching over a herd it lies among them with its head up; barking at something, it carries its
 * tail over its back. Texture 128x128.
 */
public class GreatPyreneesModel extends CanineModel<FarmDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("great_pyrenees"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.8F;

    public GreatPyreneesModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // Deep fur down to its elbows.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -5.0F, -9.4F, 9.0F, 10.0F, 10.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F))
                        .texOffs(86, 20).addBox(-4.0F, -4.6F, -0.8F, 8.0F, 9.0F, 6.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(0, 53).addBox(-4.5F, -4.8F, 4.05F, 9.0F, 9.0F, 5.0F, new CubeDeformation(-0.3F, -0.1F, -0.05F))
                        .texOffs(0, 20).addBox(-3.0F, -5.1F, -8.6F, 6.0F, 1.0F, 17.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(0, 67).addBox(-4.0F, 3.8F, -6.6F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(80, 67).addBox(-4.0F, 3.15F, 0.2F, 8.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.05F, -0.4F))
                        .texOffs(46, 20).addBox(-5.0F, -0.2F, -4.5F, 10.0F, 5.0F, 10.0F, new CubeDeformation(-0.45F, -0.4F, -0.3F))
                        .texOffs(38, 0).addBox(-4.6F, 2.0F, -5.6F, 0.0F, 6.4F, 11.4F, SIDE_FACE)
                        .texOffs(62, 0).addBox(4.6F, 2.0F, -5.6F, 0.0F, 6.4F, 11.4F, SIDE_FACE),
                PartPose.offset(0.0F, 11.14F, 0.0F));
        // A ruff like a lion's, almost.
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-3.5F, -6.8F, -3.5F, 7.0F, 9.0F, 6.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F))
                        .texOffs(28, 53).addBox(-3.5F, -3.385F, -3.8F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.0F, -0.415F, -0.1F))
                        .texOffs(46, 38).addBox(-5.0F, -3.4F, -4.6F, 10.0F, 7.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F))
                        .texOffs(38, 77).addBox(-4.0F, 2.3F, -4.2F, 8.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, -0.1F, -0.4F))
                        .texOffs(86, 0).addBox(-4.75F, -3.0F, -4.0F, 0.0F, 9.0F, 7.4F, SIDE_FACE)
                        .texOffs(102, 0).addBox(4.75F, -3.0F, -4.0F, 0.0F, 9.0F, 7.4F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, -2.6F, -7.8F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(80, 38).addBox(-4.0F, -3.9F, -5.5F, 8.0F, 7.0F, 7.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F))
                        .texOffs(32, 86).addBox(-3.5F, -4.85F, -4.2F, 7.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.45F, 0.0F))
                        .texOffs(66, 77).addBox(-2.5F, -0.75F, -9.65F, 5.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, -0.05F, -0.05F))
                        .texOffs(54, 94).addBox(-2.0F, -1.35F, -8.3F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, -0.05F, -0.3F))
                        .texOffs(118, 13).addBox(-1.5F, -1.4F, -10.6F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.2F, -0.4F))
                        .texOffs(0, 77).addBox(-4.5F, -0.3F, -3.8F, 9.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F))
                        .texOffs(100, 53).addBox(-4.35F, 0.4F, -2.6F, 0.0F, 5.2F, 4.4F, SIDE_FACE)
                        .texOffs(110, 53).addBox(4.35F, 0.4F, -2.6F, 0.0F, 5.2F, 4.4F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, -5.8F, -2.2F, -0.62F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its ears hang, small and soft, close to its cheeks.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 86).addBox(left ? -0.55F : -1.45F, -0.5F, -2.0F, 2.0F, 4.0F, 4.0F, new CubeDeformation(-0.35F, 0.0F, -0.2F))
                            .texOffs(118, 86).addBox(left ? -0.55F : -1.45F, 3.05F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.45F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(3.5F * out, -3.0F, -1.6F, 0.0F, -0.12F * out, -0.2F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(86, 77).addBox(-2.0F, -0.4F, -5.0F, 4.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F))
                        .texOffs(22, 94).addBox(-1.0F, -0.55F, -5.2F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.25F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 1.9F, -4.4F, 0.16F, 0.0F, 0.0F));
        neck.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(56, 53).addBox(-4.5F, -0.3F, -0.4F, 9.0F, 6.0F, 5.0F, new CubeDeformation(-0.15F, -0.25F, -0.25F))
                        .texOffs(0, 94).addBox(-3.5F, 4.65F, 0.05F, 7.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.35F, -0.3F))
                        .texOffs(36, 94).addBox(-4.2F, 4.0F, -0.2F, 8.4F, 4.2F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.1F, -4.3F, -0.44F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 38).addBox(-2.0F, -2.5F, -2.5F, 4.0F, 8.0F, 5.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F))
                            .texOffs(84, 53).addBox(-2.0F, 4.6F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                            .texOffs(12, 86).addBox(-1.5F, -0.7F, 1.1F, 3.0F, 6.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                            .texOffs(118, 0).addBox(left ? 0.0F : 0.0F, 0.0F, 1.6F, 0.0F, 9.0F, 3.4F, SIDE_FACE),
                    PartPose.offset(2.7F * out, 0.46F, -6.2F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 86).addBox(-2.0F, -0.8F, -3.65F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.05F, -0.2F, -0.35F))
                            .texOffs(86, 17).addBox(left ? 1.005F : -2.005F, 0.175F, -3.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(90, 17).addBox(left ? -0.465F : -0.535F, 0.175F, -3.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(94, 17).addBox(left ? -1.935F : 0.935F, 0.175F, -3.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 11.4F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 38).addBox(-2.0F, -2.4F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(0.05F, 0.05F, -0.15F))
                            .texOffs(110, 67).addBox(-2.0F, -2.1F, 1.7F, 4.0F, 7.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                            .texOffs(114, 20).addBox(left ? 0.0F : 0.0F, -0.8F, 2.4F, 0.0F, 8.0F, 3.6F, SIDE_FACE),
                    PartPose.offsetAndRotation(2.55F * out, -0.904F, 6.47F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 67).addBox(-2.0F, -1.1F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.45F, -0.3F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, 5.8F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 86).addBox(-1.5F, -0.665F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.1F, -0.065F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 86).addBox(-2.0F, -0.8F, -3.5425F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.167F, -0.2F, -0.4575F))
                            .texOffs(98, 17).addBox(left ? 0.888F : -1.888F, 0.175F, -3.735F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(102, 17).addBox(left ? -0.4673F : -0.5327F, 0.175F, -3.735F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(106, 17).addBox(left ? -1.8227F : 0.8227F, 0.175F, -3.735F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 3.17F, 0.0F));
        }
        // The plume it carries low, with a hook at the end, till there's something to bark at.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(106, 77).addBox(-1.5F, -1.5F, -0.8F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(28, 77).addBox(0.0F, 0.6F, 0.4F, 0.0F, 3.4F, 4.2F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.4F, 8.6F, -0.75F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(32, 67).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F))
                        .texOffs(68, 67).addBox(0.0F, 1.4F, -0.4F, 0.0F, 3.6F, 5.6F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.8F, 0.35F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(92, 86).addBox(-1.5F, -1.5F, -0.3F, 3.0F, 3.0F, 4.0F)
                        .texOffs(120, 53).addBox(-1.0F, -1.0F, 3.3F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F))
                        .texOffs(22, 86).addBox(0.0F, 1.0F, -0.2F, 0.0F, 2.8F, 5.0F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.8F, 0.8F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(FarmDogEntity dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float partialTick = ageInTicks - dog.tickCount;
        begin(1.3F);
        look(netHeadYaw, headPitch);
        boolean onGuard = dog.isOnTheJob();
        if (dog.isInSittingPose()) {
            sit(1.0F);
        } else if (dog instanceof GreatPyreneesEntity guardian && guardian.isLyingDown()) {
            lie(1.0F);
            body.yScale = 1.0F + Mth.sin(ageInTicks * 0.07F) * 0.012F;
        } else {
            trot(limbSwing, limbSwingAmount);
            if (onGuard) {
                // The wheel: up it goes over its back.
                tail.xRot += 0.9F;
                tailMiddle.xRot += 0.6F;
            }
        }
        wag(ageInTicks, dog.isTame() ? onGuard ? 0.5F : 0.22F : 0.05F, dog.isTame() ? 0.22F : 0.06F);
        pant(ageInTicks, 0.05F);
        bark(dog.getBarkAnimation(partialTick));
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 7.31F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 3.284F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.15F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.4F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.206F);
        move(head, k, 0.0F, 0.0F, -1.126F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.736F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.816F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.756F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.633F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.003F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.631F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.201F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 1.026F, 0.0F, 0.163F);
        move(neck, k, 0.0F, 0.0F, 1.335F);
        move(head, k, 0.0F, 0.0F, -0.785F);
        both(rightFrontLeg, leftFrontLeg, k, -0.46F, 0.0F, -0.693F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.53F);
        both(rightHindLeg, leftHindLeg, k, 0.01F, 0.0F, -0.163F);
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
        move(body, k, 3.691F, 0.0F, -0.621F);
        move(neck, k, 0.0F, 0.0F, 0.279F);
        move(head, k, 0.0F, 0.0F, 0.341F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, 0.621F);
        both(rightHindLeg, leftHindLeg, k, -1.417F, 0.0F, -0.409F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 1.271F);
    }
}
