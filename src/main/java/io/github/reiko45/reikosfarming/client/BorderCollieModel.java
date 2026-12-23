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

/**
 * A Border Collie: a sleek, leggy sheepdog, slimmer than the Farm Dog, with a long fine muzzle, ears that stand up and tip over, a white
 * collar of thicker fur (where its own collar sits), and a long tail carried low that sweeps up at the end. Driving a flock it creeps along
 * in a crouch, shoulders low and head level with its back, staring them down ("the eye"); told to stay it sits up on its haunches. A blue
 * merle has one eye of each colour. Texture 128x128.
 */
public class BorderCollieModel extends CanineModel<FarmDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("border_collie"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.68F;

    public BorderCollieModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // Sleek, and white underneath.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(44, 0).addBox(-3.5F, -4.0F, -9.0F, 7.0F, 8.0F, 9.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F))
                        .texOffs(38, 18).addBox(-3.0F, -3.8F, -0.9F, 6.0F, 7.0F, 6.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(90, 18).addBox(-3.5F, -3.9F, 4.05F, 7.0F, 7.0F, 5.0F, new CubeDeformation(-0.3F, -0.1F, -0.25F))
                        .texOffs(0, 0).addBox(-2.5F, -4.4F, -8.6F, 5.0F, 1.0F, 17.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F))
                        .texOffs(76, 0).addBox(-3.25F, 2.0F, -5.2F, 0.0F, 3.4F, 10.0F, SIDE_FACE)
                        .texOffs(96, 0).addBox(3.25F, 2.0F, -5.2F, 0.0F, 3.4F, 10.0F, SIDE_FACE),
                PartPose.offset(0.0F, 11.01F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-2.5F, -6.8F, -3.0F, 5.0F, 9.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(0, 32).addBox(-3.0F, -3.385F, -3.3F, 6.0F, 6.0F, 6.0F, new CubeDeformation(-0.3F, -0.415F, -0.2F))
                        .texOffs(62, 18).addBox(-4.0F, -3.0F, -3.8F, 8.0F, 6.0F, 6.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.5F, -7.6F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(24, 32).addBox(-3.0F, -3.3F, -5.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(0, 53).addBox(-2.5F, -3.8F, -4.2F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(74, 32).addBox(-1.5F, -0.85F, -10.6F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F, -0.35F, 0.0F))
                        .texOffs(20, 53).addBox(-1.5F, -1.1F, -9.4F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.35F, -0.05F, -0.15F))
                        .texOffs(116, 10).addBox(-1.0F, -1.25F, -11.6F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.35F, -0.4F))
                        .texOffs(84, 44).addBox(-3.5F, -0.15F, -3.2F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.15F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -6.2F, -1.4F, -0.62F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Most of the way up, the tips folded over forward.
            PartDefinition ear = head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 53).addBox(-1.5F, -2.5F, -0.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                            .texOffs(88, 14).addBox(-1.0F, -3.7F, -0.55F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(2.0F * out, -3.4F, -1.3F, -0.02F, -0.28F * out, 0.24F * out));
            ear.addOrReplaceChild(side + "ear_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 14).addBox(-1.0F, -0.35F, -0.65F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.15F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, -3.1F, -0.4F, 1.15F, 0.0F, 0.0F));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(12, 44).addBox(-1.5F, 0.0F, -6.2F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.2F, 0.05F, -0.25F))
                        .texOffs(106, 44).addBox(-1.0F, -0.55F, -6.0F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.25F, -0.2F, -0.35F)),
                PartPose.offset(0.0F, 1.6F, -4.5F));
        // The white of its chest, hanging straight down.
        neck.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(48, 32).addBox(-3.0F, -0.3F, -0.5F, 6.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(76, 14).addBox(-2.7F, 4.4F, -0.3F, 5.4F, 2.8F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -2.8F, -3.4F, -0.52F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 18).addBox(-1.5F, -2.6F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.05F, -0.15F, -0.15F))
                            .texOffs(116, 0).addBox(-1.5F, 4.6F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.35F, 0.0F, -0.35F))
                            .texOffs(122, 32).addBox(left ? 0.0F : 0.0F, 0.4F, 1.2F, 0.0F, 7.0F, 2.0F, SIDE_FACE),
                    PartPose.offset(2.2F * out, 0.39F, -6.4F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 53).addBox(-1.5F, -0.8F, -2.75F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, -0.25F))
                            .texOffs(124, 10).addBox(left ? 0.455F : -1.455F, 0.175F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 12).addBox(left ? -0.476F : -0.524F, 0.175F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(100, 14).addBox(left ? -1.407F : 0.407F, 0.175F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 11.6F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 18).addBox(-2.0F, -2.4F, -2.5F, 4.0F, 9.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.05F))
                            .texOffs(64, 44).addBox(-1.5F, -2.0F, 1.4F, 3.0F, 6.0F, 2.0F, new CubeDeformation(-0.05F, -0.2F, -0.3F))
                            .texOffs(68, 32).addBox(left ? 0.0F : 0.0F, -0.6F, 2.3F, 0.0F, 6.4F, 2.4F, SIDE_FACE),
                    PartPose.offsetAndRotation(1.95F * out, -1.044F, 6.49F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 32).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 5.8F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 53).addBox(-1.0F, -0.619F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, -0.019F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 4.6F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 53).addBox(-1.5F, -0.8F, -2.6625F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.134F, -0.15F, -0.2875F))
                            .texOffs(104, 14).addBox(left ? 0.371F : -1.371F, 0.175F, -2.975F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(108, 14).addBox(left ? -0.4777F : -0.5223F, 0.175F, -2.975F, 1.0F, 1.0F, 1.0F,
                                    new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(112, 14).addBox(left ? -1.3264F : 0.3264F, 0.175F, -2.975F, 1.0F, 1.0F, 1.0F,
                                    new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 3.262F, 0.0F));
        }
        // Low, with a swirl at the end.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(32, 44).addBox(-1.0F, -1.0F, -1.2F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.4F))
                        .texOffs(74, 44).addBox(0.0F, 0.7F, 0.4F, 0.0F, 2.4F, 4.4F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, -2.9F, 8.4F, -1.0F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(92, 32).addBox(-1.5F, -1.5F, -0.8F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F))
                        .texOffs(0, 44).addBox(0.0F, 1.0F, -0.2F, 0.0F, 2.8F, 5.2F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.35F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(48, 44).addBox(-1.5F, -1.5F, -0.7F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F))
                        .texOffs(80, 53).addBox(-1.0F, -1.0F, 3.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.4F, 0.75F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(FarmDogEntity dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float partialTick = ageInTicks - dog.tickCount;
        begin(1.3F);
        look(netHeadYaw, headPitch);
        boolean working = dog.isOnTheJob();
        boolean herding = dog.getAction() == FarmDogEntity.ACTION_HERDING;
        if (dog.isInSittingPose()) {
            sit(1.0F);
        } else {
            trot(limbSwing, herding ? limbSwingAmount * 0.6F : limbSwingAmount);
            if (herding) {
                // The eye: creeping after the flock, its head down level with its back, its tail low and still.
                crouch(1.0F);
            } else if (dog.getAction() == FarmDogEntity.ACTION_SNIFFING) {
                lowerNose(1.0F);
                sniff(ageInTicks);
            }
            if (working && !herding) {
                tail.xRot += 0.7F;
            }
        }
        if (dog.getMainHandItem().isEmpty()) {
            if (!herding) {
                pant(ageInTicks, 0.06F);
            }
        } else {
            jaw.xRot += 0.22F; // round what it's carrying
        }
        // A lazy wag when it's tame, a quick one on the job; held still while it eyes a flock.
        if (dog.isTame() && !herding) {
            wag(ageInTicks, working ? 0.9F : 0.35F, working ? 0.4F : 0.22F);
        }
        bark(dog.getBarkAnimation(partialTick));
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 9.24F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.539F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -1.534F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.65F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.012F);
        move(head, k, 0.0F, 0.0F, -0.932F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.784F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.817F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.757F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.632F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.001F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.629F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.2F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.696F, 0.0F, 0.108F);
        move(neck, k, 0.0F, 0.0F, 1.466F);
        move(head, k, 0.0F, 0.0F, -0.916F);
        both(rightFrontLeg, leftFrontLeg, k, -0.127F, 0.0F, -0.578F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.47F);
        both(rightHindLeg, leftHindLeg, k, -0.001F, 0.0F, -0.108F);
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
        move(body, k, 4.325F, 0.0F, -0.722F);
        move(neck, k, 0.0F, 0.0F, 0.325F);
        move(head, k, 0.0F, 0.0F, 0.397F);
        both(rightFrontLeg, leftFrontLeg, k, -0.0F, 0.0F, 0.722F);
        both(rightHindLeg, leftHindLeg, k, -2.153F, 0.0F, -0.308F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 1.622F);
    }
}
