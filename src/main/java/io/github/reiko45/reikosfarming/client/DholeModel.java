package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wilddog.DholeEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A dhole, the whistling dog of the jungles: fox-red, with a white bib, round ears full of white fur, amber eyes and a great dark brush of
 * a tail. A pack of them will drive a tiger off its dinner. Texture 128x64.
 */
public class DholeModel extends CanineModel<DholeEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("dhole"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.6F;

    public DholeModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-3.5F, -4.0F, -7.9F, 7.0F, 8.0F, 8.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(74, 16).addBox(-3.0F, -3.5F, -0.5F, 6.0F, 6.0F, 5.0F)
                        .texOffs(26, 16).addBox(-3.5F, -4.0F, 3.35F, 7.0F, 7.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.45F))
                        .texOffs(0, 0).addBox(-2.5F, -4.4F, -7.6F, 5.0F, 1.0F, 15.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 12.81F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-2.5F, -5.8F, -3.0F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(50, 16).addBox(-3.0F, -2.66F, -3.3F, 6.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.14F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.5F, -6.7F, 0.66F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-3.5F, -3.2F, -4.8F, 7.0F, 6.0F, 6.0F)
                        .texOffs(90, 28).addBox(-3.0F, -3.8F, -4.0F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F))
                        .texOffs(20, 28).addBox(-2.0F, -1.1F, -9.2F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(14, 36).addBox(-1.5F, -1.55F, -8.1F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.05F, 0.0F, -0.25F))
                        .texOffs(52, 36).addBox(-1.0F, -1.6F, -10.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.4F))
                        .texOffs(122, 0).addBox(-1.95F, 1.45F, -8.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F))
                        .texOffs(122, 2).addBox(0.95F, 1.45F, -8.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -5.1F, -1.3F, -0.66F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Round ears, full of white fur.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 36).addBox(-2.0F, -2.6F, -0.95F, 4.0F, 3.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.35F))
                            .texOffs(68, 36).addBox(-1.5F, -4.1F, -0.45F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(2.3F * out, -3.0F, -1.2F, 0.0F, -0.25F * out, 0.22F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 28).addBox(-2.0F, -0.45F, -5.0F, 4.0F, 2.0F, 6.0F, new CubeDeformation(-0.4F, -0.45F, -0.3F))
                        .texOffs(40, 36).addBox(-1.0F, -0.55F, -4.3F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 1.6F, -4.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 0).addBox(-1.5F, -2.6F, -2.0F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.05F, -0.2F, -0.1F))
                            .texOffs(116, 16).addBox(-1.5F, 3.2F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F)),
                    PartPose.offset(2.35F * out, 0.39F, -5.4F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 28).addBox(-1.5F, -0.8F, -2.6F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F))
                            .texOffs(122, 4).addBox(left ? 0.355F : -1.355F, 0.175F, -2.85F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(122, 6).addBox(left ? -0.478F : -0.522F, 0.175F, -2.85F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(122, 8).addBox(left ? -1.311F : 0.311F, 0.175F, -2.85F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 9.8F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 0).addBox(-2.0F, -2.8F, -2.5F, 4.0F, 9.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(2.05F * out, -1.128F, 5.81F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 28).addBox(-1.5F, -1.1F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 5.0F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 28).addBox(-1.0F, -1.0475F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F, -0.4475F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 3.4F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 36).addBox(-1.5F, -0.8F, -2.52F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.228F, -0.15F, -0.43F))
                            .texOffs(108, 11).addBox(left ? 0.277F : -1.277F, 0.175F, -2.69F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(112, 11).addBox(left ? -0.4796F : -0.5204F, 0.175F, -2.69F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(116, 11).addBox(left ? -1.2361F : 0.2361F, 0.175F, -2.69F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 3.405F, 0.0F));
        }
        // A dark brush, thicker than a fox's.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(38, 28).addBox(-1.5F, -1.5F, -1.1F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.7F, 7.5F, -1.0F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(96, 16).addBox(-2.0F, -2.0F, -0.7F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.2F, 0.12F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(54, 28).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                        .texOffs(60, 36).addBox(-1.0F, -1.0F, 2.85F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.6F, 0.15F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(DholeEntity dhole, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float partialTick = ageInTicks - dhole.tickCount;
        begin(1.25F);
        float lying = dhole.getLying(partialTick);
        if (lying < 1.0F) {
            look(netHeadYaw * (1.0F - lying), headPitch * (1.0F - lying));
            trot(limbSwing, limbSwingAmount * (1.0F - lying));
        }
        if (dhole.isInWater()) {
            // Up to its chest in a pool, its head out of it.
            lie(lying);
        } else {
            sleep(lying, ageInTicks);
        }
        lowerNose(dhole.getHeadDown(partialTick) * (1.0F - lying));
        warn(dhole.getWarning(partialTick));
        raiseNose(dhole.getCall(partialTick) * 0.6F);
        wag(ageInTicks, 0.08F, 0.08F);
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 7.44F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.667F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.472F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.65F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.013F);
        move(head, k, 0.0F, 0.0F, -0.933F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.352F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.817F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.757F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.653F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.038F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.653F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.208F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.588F, 0.0F, 0.105F);
        move(neck, k, 0.0F, 0.0F, 1.422F);
        move(head, k, 0.0F, 0.0F, -0.872F);
        both(rightFrontLeg, leftFrontLeg, k, -0.09F, 0.0F, -0.575F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.47F);
        both(rightHindLeg, leftHindLeg, k, 0.015F, 0.0F, -0.105F);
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
