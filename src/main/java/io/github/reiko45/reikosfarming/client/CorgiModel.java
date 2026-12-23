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
import net.minecraft.util.Mth;

/**
 * A Corgi: a big dog on little legs, with a fox's face, ears nearly as tall as its head, a white collar of fur (where its own collar sits) and
 * chest, a stub of a tail lost in the fluff of its behind, and a bounce in its step. Told to stay, it sploots: flat on its belly, hind legs
 * out behind. Texture 128x128.
 */
public class CorgiModel extends CanineModel<FarmDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("corgi"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.72F;

    public CorgiModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // Long, and close to the ground.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-4.0F, -4.0F, -10.1F, 8.0F, 8.0F, 9.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F))
                        .texOffs(28, 20).addBox(-3.5F, -3.4F, -2.1F, 7.0F, 7.0F, 8.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(58, 20).addBox(-4.0F, -3.6F, 4.45F, 8.0F, 7.0F, 6.0F, new CubeDeformation(-0.15F, 0.05F, -0.4F))
                        .texOffs(0, 0).addBox(-3.0F, -4.1F, -9.6F, 6.0F, 1.0F, 19.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F))
                        .texOffs(84, 0).addBox(-3.75F, 2.4F, -6.6F, 0.0F, 2.6F, 13.6F, SIDE_FACE)
                        .texOffs(0, 20).addBox(3.75F, 2.4F, -6.6F, 0.0F, 2.6F, 13.6F, SIDE_FACE),
                PartPose.offset(0.0F, 17.74F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(86, 20).addBox(-3.0F, -5.8F, -3.0F, 6.0F, 8.0F, 5.0F, new CubeDeformation(-0.25F, -0.15F, 0.05F))
                        .texOffs(0, 37).addBox(-3.5F, -2.66F, -3.8F, 7.0F, 5.0F, 7.0F, new CubeDeformation(-0.4F, -0.14F, -0.4F))
                        .texOffs(28, 37).addBox(-4.0F, -2.7F, -3.7F, 8.0F, 6.0F, 6.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, -8.8F, 0.58F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(56, 37).addBox(-3.5F, -3.3F, -4.8F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(36, 49).addBox(-3.0F, -3.8F, -4.0F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(104, 37).addBox(-2.0F, -0.65F, -9.2F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.35F, -0.35F, -0.2F))
                        .texOffs(24, 56).addBox(-1.5F, -0.9F, -8.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.25F, -0.05F, -0.35F))
                        .texOffs(60, 56).addBox(-1.0F, -1.05F, -10.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.35F, -0.4F))
                        .texOffs(0, 49).addBox(-4.0F, -0.05F, -3.3F, 8.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -5.2F, -1.9F, -0.58F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Set wide, and nearly as tall as its head.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 56).addBox(-2.0F, -2.45F, -0.95F, 4.0F, 3.0F, 2.0F, new CubeDeformation(-0.3F, -0.05F, -0.45F))
                            .texOffs(62, 17).addBox(-1.5F, -4.1F, -0.45F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                            .texOffs(70, 17).addBox(-1.0F, -5.45F, -0.475F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.35F, -0.075F)),
                    PartPose.offsetAndRotation(2.3F * out, -3.2F, -1.4F, -0.05F, -0.22F * out, 0.3F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(112, 9).addBox(-1.5F, -0.45F, -4.4F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.15F, -0.45F, 0.0F))
                        .texOffs(58, 49).addBox(-1.0F, -0.55F, -5.0F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 1.7F, -4.2F, 0.12F, 0.0F, 0.0F));
        // The white of its chest, hanging straight down.
        neck.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(82, 37).addBox(-3.5F, -0.4F, -0.5F, 7.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                        .texOffs(50, 17).addBox(-3.0F, 4.3F, -0.3F, 6.0F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -2.6F, -3.4F, -0.5F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(-1.5F, -2.45F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.05F, -0.05F, -0.2F))
                            .texOffs(100, 49).addBox(-1.5F, 1.9F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.25F, 0.0F, -0.25F)),
                    PartPose.offset(2.65F * out, 0.36F, -7.6F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 49).addBox(-1.5F, -0.8F, -2.75F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.25F))
                            .texOffs(82, 17).addBox(left ? 0.555F : -1.555F, 0.175F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(86, 17).addBox(left ? -0.474F : -0.526F, 0.175F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(90, 17).addBox(left ? -1.503F : 0.503F, 0.175F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 4.9F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 20).addBox(-2.0F, -2.8F, -2.5F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, -0.2F))
                            .texOffs(24, 49).addBox(-2.0F, -2.3F, 1.35F, 4.0F, 5.0F, 2.0F, new CubeDeformation(-0.25F, -0.3F, -0.05F))
                            .texOffs(50, 56).addBox(-1.5F, 1.5F, 1.35F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.25F)),
                    PartPose.offsetAndRotation(2.45F * out, -0.66F, 7.36F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 3.0F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 56).addBox(-1.5F, -0.9555F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.45F, -0.3555F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, 1.6F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 49).addBox(-1.5F, -0.8F, -2.6625F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.09F, -0.2F, -0.3375F))
                            .texOffs(94, 17).addBox(left ? 0.465F : -1.465F, 0.175F, -2.975F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(98, 17).addBox(left ? -0.4758F : -0.5242F, 0.175F, -2.975F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(102, 17).addBox(left ? -1.4166F : 0.4166F, 0.175F, -2.975F, 1.0F, 1.0F, 1.0F,
                                    new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 1.589F, 0.0F));
        }
        // A tuft, no more.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(12, 56).addBox(-1.5F, -1.5F, -1.2F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.2F, 9.6F, 0.45F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(68, 56).addBox(-1.0F, -1.0F, -0.75F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.2F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(76, 17).addBox(-1.0F, -0.95F, -0.3F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.45F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.8F, 0.2F, 0.0F, 0.0F));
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
            sploot(1.0F);
        } else {
            // Short legs patter: quicker steps than a Farm Dog's, and a bounce in them.
            trot(limbSwing * 1.35F, limbSwingAmount);
            body.y -= Math.abs(Mth.sin(limbSwing * 1.28F)) * 0.8F * Math.min(1.0F, limbSwingAmount);
            if (dog.getAction() == FarmDogEntity.ACTION_SNIFFING) {
                lowerNose(1.0F);
                sniff(ageInTicks);
            }
        }
        if (dog.getMainHandItem().isEmpty()) {
            pant(ageInTicks, 0.06F);
        } else {
            jaw.xRot += 0.22F; // round what it's carrying
        }
        if (dog.isTame()) {
            // The stub wags, and its whole back end very nearly with it: faster on the job.
            float speed = working ? 1.1F : 0.5F;
            wag(ageInTicks, speed, working ? 0.5F : 0.3F);
            body.yRot += Mth.sin(ageInTicks * speed) * (working ? 0.05F : 0.025F);
        }
        bark(dog.getBarkAnimation(partialTick));
        float nip = dog.getNipAnimation(partialTick);
        if (nip > 0.0F) {
            // A dart down and forward at the heels, and back.
            float lunge = Mth.sin(nip * Mth.PI);
            neck.z -= 1.6F * lunge;
            move(neck, lunge, 1.2F, 0.0F, 0.5F);
            jaw.xRot += 0.5F * lunge;
        }
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 2.81F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.743F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, 0.61F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -0.8F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 0.789F);
        move(head, k, 0.0F, 0.0F, -0.709F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 1.176F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.9F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.84F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.558F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.871F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.547F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.174F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(neck, k, 0.0F, 0.0F, 0.813F);
        move(head, k, 0.0F, 0.0F, -0.263F);
    }

    /** Its nose to the sky. */
    @Override
    protected void raiseNose(float k) {
        move(neck, k, 0.0F, 0.0F, -0.3F);
        move(head, k, 0.0F, 0.0F, -0.75F);
        move(jaw, k, 0.0F, 0.0F, 0.28F);
        both(rightEar, leftEar, k, 0.0F, 0.0F, -0.45F);
    }

    /** Flat on its belly, its front legs out in front and its hind legs stretched out straight behind. */
    private void sploot(float k) {
        move(body, k, 2.81F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.743F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, 1.547F, 0.0F, 1.62F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, -0.58F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, 0.46F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.45F);
        move(tail, k, 0.0F, 0.0F, -0.8F);
    }
}
