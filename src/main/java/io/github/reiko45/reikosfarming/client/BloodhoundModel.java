package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.BloodhoundEntity;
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
 * A Bloodhound: a big, sad-eyed hound with a wrinkled brow, lips that hang past its jaw, and ears that hang past those and sweep the scent
 * up off the ground. On a trail it runs nose down with its tail up; when it's on to something it throws up its head and bays. Texture 128x128.
 */
public class BloodhoundModel extends CanineModel<FarmDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("bloodhound"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.68F;

    private final ModelPart dewlap;

    public BloodhoundModel(ModelPart root) {
        super(root);
        this.dewlap = neck.getChild("dewlap");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-4.0F, -4.5F, -8.9F, 8.0F, 9.0F, 9.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(0, 18).addBox(-3.5F, -4.5F, -0.8F, 7.0F, 8.0F, 6.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F))
                        .texOffs(48, 18).addBox(-4.0F, -4.5F, 4.05F, 8.0F, 8.0F, 5.0F, new CubeDeformation(-0.3F, -0.1F, -0.15F))
                        .texOffs(0, 0).addBox(-3.0F, -5.0F, -8.6F, 6.0F, 1.0F, 17.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 11.15F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(26, 18).addBox(-3.0F, -6.6F, -3.0F, 6.0F, 9.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                        .texOffs(92, 18).addBox(-3.5F, -2.795F, -3.8F, 7.0F, 5.0F, 7.0F, new CubeDeformation(-0.4F, -0.005F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.1F, -7.7F, 0.7F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(100, 0).addBox(-3.5F, -3.8F, -5.7F, 7.0F, 7.0F, 7.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(50, 43).addBox(-2.0F, -4.3F, -3.0F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F))
                        .texOffs(100, 14).addBox(-3.0F, -2.55F, -6.05F, 6.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.1F))
                        .texOffs(32, 32).addBox(-2.5F, -0.9F, -11.9F, 5.0F, 3.0F, 7.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(68, 43).addBox(-2.0F, -1.55F, -10.2F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F, 0.0F, 0.05F))
                        .texOffs(118, 43).addBox(-1.5F, -1.45F, -12.6F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.15F, -0.4F))
                        .texOffs(0, 32).addBox(-3.1F, -0.3F, -11.2F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.35F, -0.05F, 0.05F))
                        .texOffs(16, 32).addBox(1.1F, -0.3F, -11.2F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.35F, -0.05F, 0.05F)),
                PartPose.offsetAndRotation(0.0F, -5.6F, -1.5F, -0.7F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears long enough to drag in its dinner.
            PartDefinition ear = head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 43).addBox(left ? -0.1F : -0.9F, -0.6F, -2.0F, 1.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(3.2F * out, -1.6F, -1.3F, 0.0F, -0.15F * out, -0.16F * out));
            ear.addOrReplaceChild(side + "ear_flap", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 32).addBox(left ? -0.6F : -1.4F, -0.3F, -2.5F, 2.0F, 5.0F, 5.0F, new CubeDeformation(-0.45F, -0.1F, -0.4F))
                            .texOffs(120, 25).addBox(left ? -0.1F : -0.9F, 3.95F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.45F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.0F, 0.0F, 0.0F, -0.06F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(94, 32).addBox(-1.5F, -0.35F, -6.3F, 3.0F, 2.0F, 7.0F, new CubeDeformation(0.0F, -0.35F, -0.3F))
                        .texOffs(0, 52).addBox(-1.0F, -0.55F, -5.6F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 2.0F, -5.0F));
        // The loose skin under its throat.
        neck.addOrReplaceChild("dewlap", CubeListBuilder.create()
                        .texOffs(70, 32).addBox(-1.5F, -0.3F, -1.8F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.15F, -0.25F, -0.15F))
                        .texOffs(120, 18).addBox(-1.0F, 0.7F, -3.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                PartPose.offset(0.0F, -4.4F, -3.4F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 18).addBox(-2.0F, -2.7F, -2.5F, 4.0F, 8.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F))
                            .texOffs(82, 32).addBox(-1.5F, 4.4F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.05F, 0.0F, -0.05F)),
                    PartPose.offset(2.5F * out, 0.45F, -6.2F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 43).addBox(-2.0F, -0.8F, -2.9F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                            .texOffs(114, 14).addBox(left ? 0.655F : -1.655F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(118, 14).addBox(left ? -0.472F : -0.528F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(122, 14).addBox(left ? -1.599F : 0.599F, 0.175F, -3.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 11.4F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 0).addBox(-2.0F, -2.8F, -3.0F, 4.0F, 10.0F, 6.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F)),
                    PartPose.offsetAndRotation(2.25F * out, -1.224F, 6.48F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 32).addBox(-1.5F, -1.1F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 6.0F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 43).addBox(-1.5F, -0.6095F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.3F, -0.0095F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 43).addBox(-2.0F, -0.8F, -2.805F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.496F, -0.2F, -0.195F))
                            .texOffs(80, 16).addBox(left ? 0.559F : -1.559F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(84, 16).addBox(left ? -0.4739F : -0.5261F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(88, 16).addBox(left ? -1.5068F : 0.5068F, 0.175F, -3.26F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 3.281F, 0.0F));
        }
        // A long tail it carries like a sabre.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(10, 43).addBox(-1.0F, -1.0F, -0.8F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 8.5F, 0.25F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(24, 43).addBox(-1.0F, -1.0F, -0.4F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.9F, 0.25F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(14, 52).addBox(-1.0F, -1.0F, -0.3F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.45F, -0.45F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.25F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(FarmDogEntity dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float partialTick = ageInTicks - dog.tickCount;
        begin(1.3F);
        look(netHeadYaw, headPitch);
        boolean onTrail = dog instanceof BloodhoundEntity hound && hound.isOnTrail();
        if (dog.isInSittingPose()) {
            sit(1.0F);
        } else {
            trot(limbSwing, limbSwingAmount);
            if (onTrail || dog.getAction() == FarmDogEntity.ACTION_SNIFFING) {
                lowerNose(1.0F);
                sniff(ageInTicks);
                hang(neck.xRot + head.xRot);
            }
        }
        // Its ears and its throat swing as it goes.
        float swing = Mth.sin(limbSwing * 0.95F) * 0.22F * Math.min(1.0F, limbSwingAmount);
        rightEar.zRot += Math.max(0.0F, swing) + 0.02F;
        leftEar.zRot -= Math.max(0.0F, -swing) + 0.02F;
        dewlap.zRot = swing * 0.5F;
        wag(ageInTicks, dog.isTame() ? onTrail ? 0.7F : 0.25F : 0.06F, dog.isTame() ? 0.3F : 0.08F);
        bark(dog.getBarkAnimation(partialTick));
        if (dog instanceof BloodhoundEntity hound) {
            float bay = hound.getBay(partialTick);
            if (bay > 0.0F) {
                head.yRot *= 1.0F - bay;
                raiseNose(bay);
                jaw.xRot += Mth.sin(ageInTicks * 0.8F) * 0.08F * bay;
            }
        }
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 8.5F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 2.094F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -0.911F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -0.6F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.004F);
        move(head, k, 0.0F, 0.0F, -0.924F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.736F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.816F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.756F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.626F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 0.99F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.622F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.198F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 0.342F, 0.0F, 0.054F);
        move(neck, k, 0.0F, 0.0F, 1.257F);
        move(head, k, 0.0F, 0.0F, -0.707F);
        both(rightFrontLeg, leftFrontLeg, k, 0.269F, 0.0F, -0.464F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.41F);
        both(rightHindLeg, leftHindLeg, k, 0.006F, 0.0F, -0.054F);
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
        move(body, k, 4.004F, 0.0F, -0.681F);
        move(neck, k, 0.0F, 0.0F, 0.307F);
        move(head, k, 0.0F, 0.0F, 0.375F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, 0.681F);
        both(rightHindLeg, leftHindLeg, k, -1.734F, 0.0F, -0.349F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, 0.331F);
    }
}
