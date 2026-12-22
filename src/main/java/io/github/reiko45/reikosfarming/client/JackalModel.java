package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wilddog.JackalEntity;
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
 * A jackal: a slight, fox-faced dog with big pointed ears. Black-backed ones wear a saddle of black and silver, golden ones are sandy all
 * over, and side-striped ones have a pale stripe along each flank and a white tip to their tail. A pair howls together. Texture 128x64.
 */
public class JackalModel extends CanineModel<JackalEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("jackal"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.52F;

    public JackalModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-3.0F, -3.5F, -7.8F, 6.0F, 7.0F, 8.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(22, 15).addBox(-2.5F, -3.4F, -0.7F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(56, 15).addBox(-3.0F, -3.5F, 3.55F, 6.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F, -0.1F, -0.05F))
                        .texOffs(0, 0).addBox(-2.0F, -4.0F, -7.1F, 4.0F, 1.0F, 14.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 11.65F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(104, 0).addBox(-2.0F, -5.8F, -2.5F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(0, 15).addBox(-2.5F, -2.66F, -3.3F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.14F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.1F, -6.3F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(80, 0).addBox(-3.0F, -3.2F, -4.7F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                        .texOffs(76, 26).addBox(-2.5F, -3.45F, -3.5F, 5.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.05F, -0.1F))
                        .texOffs(96, 15).addBox(-1.5F, -0.5F, -10.0F, 3.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(94, 26).addBox(-1.5F, -1.1F, -8.1F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.35F, -0.05F, -0.05F))
                        .texOffs(120, 26).addBox(-1.0F, -1.2F, -10.7F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, -0.4F, -0.4F))
                        .texOffs(120, 10).addBox(-1.5F, 1.25F, -9.65F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F))
                        .texOffs(124, 10).addBox(0.5F, 1.25F, -9.65F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -5.2F, -1.0F, -0.62F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Big pointed ears.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 26).addBox(-2.0F, -3.15F, -0.95F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.45F, -0.45F))
                            .texOffs(20, 34).addBox(-1.5F, -4.5F, -0.45F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.35F, 0.0F, -0.05F))
                            .texOffs(28, 34).addBox(-1.0F, -5.9F, -0.45F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, -0.15F)),
                    PartPose.offsetAndRotation(1.9F * out, -2.7F, -1.2F, 0.0F, -0.25F * out, 0.2F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(76, 15).addBox(-1.5F, -0.05F, -6.0F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.25F, 0.0F, -0.35F))
                        .texOffs(38, 26).addBox(-1.0F, -0.55F, -5.3F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, -0.0F)),
                PartPose.offset(0.0F, 1.3F, -3.8F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 15).addBox(-1.5F, -2.6F, -2.0F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F))
                            .texOffs(120, 0).addBox(-1.0F, 3.3F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.05F)),
                    PartPose.offset(2.0F * out, 0.35F, -5.3F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 26).addBox(-1.5F, -0.8F, -1.9F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                            .texOffs(64, 13).addBox(left ? 0.155F : -1.155F, 0.175F, -2.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(68, 13).addBox(left ? -0.482F : -0.518F, 0.175F, -2.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(72, 13).addBox(left ? -1.119F : 0.119F, 0.175F, -2.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 11.0F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 0).addBox(-1.5F, -2.4F, -2.5F, 3.0F, 8.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(1.75F * out, -1.064F, 5.52F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 15).addBox(-1.0F, -0.9F, -1.5F, 2.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 4.8F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 26).addBox(-1.0F, -1.0775F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.15F, -0.4775F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 3.8F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 34).addBox(-1.5F, -0.8F, -1.83F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.466F, -0.2F, -0.17F))
                            .texOffs(76, 13).addBox(left ? 0.089F : -1.089F, 0.175F, -2.31F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(80, 13).addBox(left ? -0.4833F : -0.5167F, 0.175F, -2.31F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(84, 13).addBox(left ? -1.0556F : 0.0556F, 0.175F, -2.31F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 4.345F, 0.0F));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(64, 26).addBox(-1.0F, -1.0F, -0.8F, 2.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -2.3F, 7.1F, -1.0F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-1.5F, -1.5F, -0.4F, 3.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.8F, 0.12F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(24, 26).addBox(-1.5F, -1.5F, -0.6F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.25F, -0.25F, -0.3F))
                        .texOffs(12, 34).addBox(-1.0F, -1.0F, 2.55F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.15F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(JackalEntity jackal, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float partialTick = ageInTicks - jackal.tickCount;
        begin(1.25F);
        if (jackal.isAsleep()) {
            sleep(1.0F, ageInTicks);
            return;
        }
        look(netHeadYaw, headPitch);
        trot(limbSwing, limbSwingAmount);
        wag(ageInTicks, 0.07F, 0.08F);
        crouch(jackal.isStalking() ? 1.0F : 0.0F);
        lowerNose(jackal.getHeadDown(partialTick));
        float howl = jackal.getHowl(partialTick);
        head.yRot *= 1.0F - howl;
        raiseNose(howl);
        head.xRot += Mth.sin(ageInTicks * 1.3F) * 0.03F * howl;
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 9.0F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.222F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -1.158F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.65F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.039F);
        move(head, k, 0.0F, 0.0F, -0.959F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.64F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.811F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.751F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.693F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.107F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.696F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.221F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.66F, 0.0F, 0.122F);
        move(neck, k, 0.0F, 0.0F, 1.535F);
        move(head, k, 0.0F, 0.0F, -0.985F);
        both(rightFrontLeg, leftFrontLeg, k, -0.111F, 0.0F, -0.592F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.47F);
        both(rightHindLeg, leftHindLeg, k, 0.005F, 0.0F, -0.122F);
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
