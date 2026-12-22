package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wilddog.ManedWolfEntity;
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
 * A maned wolf: a red fox on black stilts, with a black muzzle and stockings, ears like sails, a white throat and tail tip, and a black mane
 * down its nape that stands on end when it's put out. It pounces on mice with all four feet at once. Texture 128x64.
 */
public class ManedWolfModel extends CanineModel<ManedWolfEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("maned_wolf"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.72F;

    private final ModelPart mane;
    private final ModelPart withers;

    public ManedWolfModel(ModelPart root) {
        super(root);
        this.mane = neck.getChild("mane");
        this.withers = body.getChild("withers");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -4.0F, -7.6F, 6.0F, 8.0F, 8.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                        .texOffs(46, 16).addBox(-2.5F, -3.6F, -0.6F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F))
                        .texOffs(66, 16).addBox(-3.0F, -4.1F, 3.45F, 6.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.15F))
                        .texOffs(28, 0).addBox(-2.0F, -4.4F, -7.1F, 4.0F, 1.0F, 14.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F)),
                PartPose.offset(0.0F, 3.21F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(64, 0).addBox(-2.0F, -8.6F, -2.5F, 4.0F, 11.0F, 4.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(24, 16).addBox(-2.5F, -3.745F, -3.3F, 5.0F, 6.0F, 6.0F, new CubeDeformation(-0.2F, -0.055F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.1F, -6.1F, 0.5F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-3.0F, -3.2F, -4.6F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(0, 37).addBox(-2.5F, -3.45F, -3.4F, 5.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.05F, 0.0F))
                        .texOffs(96, 16).addBox(-1.5F, -0.95F, -10.8F, 3.0F, 3.0F, 7.0F, new CubeDeformation(-0.1F, -0.45F, -0.4F))
                        .texOffs(18, 37).addBox(-1.5F, -1.15F, -8.2F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.35F, 0.0F, 0.05F))
                        .texOffs(56, 37).addBox(-1.0F, -1.25F, -11.3F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.35F, -0.4F))
                        .texOffs(118, 12).addBox(-1.5F, 1.35F, -10.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F))
                        .texOffs(122, 12).addBox(0.5F, 1.35F, -10.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -7.8F, -1.0F, -0.5F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears like sails.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 28).addBox(-2.0F, -4.2F, -0.95F, 4.0F, 5.0F, 2.0F, new CubeDeformation(-0.1F, -0.4F, -0.45F))
                            .texOffs(64, 37).addBox(-1.5F, -6.25F, -0.45F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.05F, -0.35F, -0.05F))
                            .texOffs(80, 37).addBox(-1.0F, -7.4F, -0.45F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.15F)),
                    PartPose.offsetAndRotation(2.0F * out, -2.6F, -1.0F, 0.05F, -0.3F * out, 0.3F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(18, 28).addBox(-1.5F, -0.05F, -6.3F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.25F, 0.0F, -0.05F))
                        .texOffs(100, 28).addBox(-1.0F, -0.55F, -5.6F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 1.4F, -3.8F));
        // The mane down its nape, that stands up when it's put out.
        neck.addOrReplaceChild("mane", CubeListBuilder.create()
                        .texOffs(116, 16).addBox(-1.0F, -2.9F, -0.75F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.25F))
                        .texOffs(54, 28).addBox(-0.5F, -1.8F, 0.25F, 1.0F, 6.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.45F)),
                PartPose.offset(0.0F, -5.0F, 1.9F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 0).addBox(-1.5F, -2.5F, -2.0F, 3.0F, 10.0F, 4.0F, new CubeDeformation(-0.3F, -0.1F, -0.4F))
                            .texOffs(96, 0).addBox(-1.0F, 6.6F, -1.0F, 2.0F, 13.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F)),
                    PartPose.offset(1.9F * out, 0.39F, -5.1F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 37).addBox(-1.5F, -0.8F, -1.95F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.05F))
                            .texOffs(124, 16).addBox(left ? 0.155F : -1.155F, 0.175F, -2.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 18).addBox(left ? -0.482F : -0.518F, 0.175F, -2.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 20).addBox(left ? -1.119F : 0.119F, 0.175F, -2.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 19.4F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 0).addBox(-1.5F, -2.5F, -2.5F, 3.0F, 10.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(1.65F * out, -1.212F, 5.43F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 16).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 8.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 6.6F, 0.6F, 0.5F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 0).addBox(-1.0F, -1.07F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(-0.15F, -0.47F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 6.6F, 0.3F, -0.38F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 37).addBox(-1.5F, -0.8F, -1.8775F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.466F, -0.2F, -0.1225F))
                            .texOffs(124, 22).addBox(left ? 0.089F : -1.089F, 0.175F, -2.405F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 24).addBox(left ? -0.4833F : -0.5167F, 0.175F, -2.405F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 28).addBox(left ? -1.0556F : 0.0556F, 0.175F, -2.405F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 8.36F, 0.0F));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(60, 28).addBox(-1.5F, -1.5F, -0.8F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.7F, 6.9F, -1.05F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(0, 28).addBox(-2.0F, -2.0F, -0.7F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.8F, 0.1F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(74, 28).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(72, 37).addBox(-1.0F, -1.0F, 2.75F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.6F, 0.12F, 0.0F, 0.0F));
        // And the rest of it, over its shoulders.
        body.addOrReplaceChild("withers", CubeListBuilder.create()
                        .texOffs(38, 28).addBox(-1.0F, -1.5F, -0.8F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(114, 28).addBox(-0.5F, -2.65F, 0.1F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.05F, -0.4F, -0.05F)),
                PartPose.offset(0.0F, -4.0F, -5.6F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(ManedWolfEntity wolf, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float partialTick = ageInTicks - wolf.tickCount;
        begin(1.25F);
        if (wolf.isAsleep()) {
            sleep(1.0F, ageInTicks);
            return;
        }
        look(netHeadYaw, headPitch);
        // It ambles: both legs of a side together.
        amble(limbSwing, limbSwingAmount);
        wag(ageInTicks, 0.06F, 0.08F);
        crouch(wolf.isStalking() ? 0.6F : 0.0F);
        lowerNose(wolf.getHeadDown(partialTick));
        float raised = wolf.getHackles(partialTick);
        if (raised > 0.0F) {
            // Side on, its back up, looking as big as it can.
            mane.zScale = 1.0F + 1.5F * raised;
            mane.xScale = 1.0F + 0.5F * raised;
            withers.yScale = 1.0F + 1.3F * raised;
            withers.xScale = 1.0F + 0.5F * raised;
            neck.xRot -= 0.12F * raised;
            flatten(0.3F * raised);
        }
        float roar = wolf.getRoar(partialTick);
        head.xRot -= 0.35F * roar;
        jaw.xRot += 0.45F * roar;
        if (!wolf.onGround() && wolf.isPouncing()) {
            // Up and over, and down nose first.
            float fall = Mth.clamp((float) -wolf.getDeltaMovement().y * 2.0F, -1.0F, 1.0F);
            body.xRot += 0.6F * fall;
            both(rightFrontLeg, leftFrontLeg, 1.0F, 0.0F, 0.0F, -0.7F);
            both(rightHindLeg, leftHindLeg, 1.0F, 0.0F, 0.0F, 0.6F);
        }
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 17.04F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 0.988F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -3.175F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.65F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -2.07F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.7F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.162F);
        move(head, k, 0.0F, 0.0F, -1.082F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 4.656F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.791F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.731F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.724F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.262F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.831F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.232F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 2.328F, 0.0F, 0.458F);
        move(neck, k, 0.0F, 0.0F, 1.53F);
        move(head, k, 0.0F, 0.0F, -0.98F);
        both(rightFrontLeg, leftFrontLeg, k, -1.263F, 0.0F, -1.048F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.59F);
        both(rightHindLeg, leftHindLeg, k, 0.25F, 0.0F, -0.458F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.1F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.1F);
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
