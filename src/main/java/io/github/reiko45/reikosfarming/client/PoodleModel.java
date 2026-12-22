package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.petdog.PetDogEntity;
import io.github.reiko45.reikosfarming.petdog.PoodleEntity;
import java.util.List;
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
 * A standard poodle: a tall, proud dog in curls from its topknot to its toes, or clipped out of most of them: for the show ring, with a mane,
 * pompons at its ankles and one on its tail; or short all over for sport. It dances on its hind legs. Texture 128x128.
 */
public class PoodleModel extends PetDogModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("poodle"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.64F;

    private final ModelPart mane;
    private final ModelPart neckCurls;
    /** What's there only when it's in all its curls, and only when it's clipped for the show ring. */
    private final List<ModelPart> curls;
    private final List<ModelPart> pompons;

    public PoodleModel(ModelPart root) {
        super(root);
        this.mane = body.getChild("mane");
        this.neckCurls = neck.getChild("neck_curls");
        this.curls = List.of(body.getChild("loin"), rightFrontLeg.getChild("right_front_curls"), leftFrontLeg.getChild("left_front_curls"),
                rightHindLeg.getChild("right_hind_curls"), leftHindLeg.getChild("left_hind_curls"),
                rightHindShin.getChild("right_shin_curls"), leftHindShin.getChild("left_shin_curls"));
        this.pompons = List.of(body.getChild("right_rosette"), body.getChild("left_rosette"), rightFrontLeg.getChild("right_front_pompon"),
                leftFrontLeg.getChild("left_front_pompon"), rightHock.getChild("right_hind_pompon"), leftHock.getChild("left_hind_pompon"));
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-3.0F, -4.0F, -7.9F, 6.0F, 8.0F, 8.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(100, 36).addBox(-2.5F, -3.5F, -0.7F, 5.0F, 6.0F, 5.0F)
                        .texOffs(56, 36).addBox(-3.0F, -4.1F, 3.15F, 6.0F, 7.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, -0.45F))
                        .texOffs(28, 20).addBox(-2.0F, -4.4F, -7.1F, 4.0F, 1.0F, 14.0F, new CubeDeformation(-0.1F, 0.0F, -0.0F)),
                PartPose.offset(0.0F, 11.01F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 36).addBox(-2.0F, -7.7F, -2.5F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(78, 36).addBox(-2.5F, -3.565F, -3.3F, 5.0F, 6.0F, 6.0F, new CubeDeformation(-0.1F, -0.235F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.5F, -6.5F, 0.42F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 36).addBox(-3.0F, -3.3F, -5.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(-0.3F, -0.4F, -0.2F))
                        .texOffs(74, 50).addBox(-1.5F, -1.0F, -10.45F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.15F, -0.4F, -0.05F))
                        .texOffs(66, 69).addBox(-1.5F, -1.2F, -9.0F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.45F, -0.15F, -0.2F))
                        .texOffs(22, 76).addBox(-1.0F, -1.325F, -11.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, -0.375F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -7.0F, -1.0F, -0.42F, 0.0F, 0.0F));
        // Done up on top of its head.
        head.addOrReplaceChild("topknot", CubeListBuilder.create()
                        .texOffs(0, 50).addBox(-3.5F, -3.1F, -3.1F, 7.0F, 4.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, -0.1F))
                        .texOffs(108, 60).addBox(-2.5F, -4.2F, -2.6F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.4F, -0.2F)),
                PartPose.offset(0.0F, -2.7F, -1.6F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Long ears, longer for the curls on them.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 50).addBox(left ? -0.35F : -1.65F, -0.9F, -2.0F, 2.0F, 6.0F, 4.0F, new CubeDeformation(-0.15F, -0.4F, -0.1F))
                            .texOffs(12, 76).addBox(left ? -0.4F : -1.6F, 4.05F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.35F, 0.0F)),
                    PartPose.offsetAndRotation(2.8F * out, -1.7F, -1.1F, 0.0F, -0.08F * out, -0.1F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(22, 60).addBox(-1.5F, -0.05F, -6.1F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.3F, 0.0F, -0.35F))
                        .texOffs(82, 69).addBox(-1.0F, -0.55F, -5.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, 0.05F)),
                PartPose.offset(0.0F, 1.4F, -4.4F));
        neck.addOrReplaceChild("neck_curls", CubeListBuilder.create()
                        .texOffs(64, 20).addBox(-3.5F, -5.4F, -3.8F, 7.0F, 7.0F, 7.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 20).addBox(-1.5F, -2.7F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(-0.25F, -0.25F, 0.05F))
                            .texOffs(120, 36).addBox(-1.0F, 4.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F)),
                    PartPose.offset(2.0F * out, 0.39F, -5.6F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 69).addBox(-1.5F, -0.8F, -2.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                            .texOffs(124, 0).addBox(left ? 0.255F : -1.255F, 0.175F, -2.65F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 2).addBox(left ? -0.48F : -0.52F, 0.175F, -2.65F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 4).addBox(left ? -1.215F : 0.215F, 0.175F, -2.65F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 11.6F, 0.0F));
            frontLeg.addOrReplaceChild(side + "front_curls", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 0).addBox(-2.0F, -2.0F, -2.5F, 4.0F, 12.0F, 5.0F, new CubeDeformation(0.05F, -0.15F, -0.35F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            frontLeg.addOrReplaceChild(side + "front_pompon", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 60).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.488F, -0.005F, -0.488F))
                            .texOffs(0, 69).addBox(-2.5F, -1.5F, -2.0F, 5.0F, 3.0F, 4.0F, new CubeDeformation(-0.35F, -0.0136F, -0.438F))
                            .texOffs(42, 60).addBox(-2.0F, -1.5F, -2.5F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.388F, 0.0364F, -0.3F)),
                    PartPose.offset(0.0F, 8.8F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 36).addBox(-1.5F, -2.6F, -2.5F, 3.0F, 9.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(1.75F * out, -1.212F, 5.61F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 60).addBox(-1.0F, -1.2F, -1.5F, 2.0F, 6.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 5.4F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 69).addBox(-1.0F, -0.659F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.15F, -0.059F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 76).addBox(-1.5F, -0.8F, -1.925F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.372F, -0.2F, -0.075F))
                            .texOffs(124, 6).addBox(left ? 0.183F : -1.183F, 0.175F, -2.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 8).addBox(left ? -0.4814F : -0.5186F, 0.175F, -2.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 10).addBox(left ? -1.1459F : 0.1459F, 0.175F, -2.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 4.182F, 0.0F));
            hock.addOrReplaceChild(side + "hind_pompon", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 69).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.06F, -0.1F, -0.06F))
                            .texOffs(96, 69).addBox(-2.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.05F, -0.082F, -0.01F))
                            .texOffs(18, 69).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.04F, -0.032F, 0.1F)),
                    PartPose.offset(0.0F, 1.5F, 0.0F));
            hindShin.addOrReplaceChild(side + "shin_curls", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 50).addBox(-2.0F, -0.7F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            hindLeg.addOrReplaceChild(side + "hind_curls", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 20).addBox(-2.5F, -2.0F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
        }
        // A tail with a pompon at its end.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(32, 69).addBox(-1.0F, -1.0F, -1.1F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.25F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, 7.3F, 0.95F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(30, 76).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.4F, 0.1F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(110, 50).addBox(-2.0F, -2.5F, -1.6F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.488F, -0.4F, -0.488F))
                        .texOffs(60, 60).addBox(-2.5F, -2.0F, -1.6F, 5.0F, 4.0F, 4.0F, new CubeDeformation(-0.35F, -0.438F, -0.438F))
                        .texOffs(92, 50).addBox(-2.0F, -2.0F, -2.1F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.388F, -0.388F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 2.2F));
        // Left on for the show ring, the rest of it clipped away from behind.
        body.addOrReplaceChild("mane", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -5.5F, -9.1F, 10.0F, 11.0F, 9.0F, new CubeDeformation(0.1F, 0.0F, -0.1F))
                        .texOffs(38, 0).addBox(-4.5F, -6.0F, -8.1F, 9.0F, 12.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F))
                        .texOffs(26, 50).addBox(-4.5F, -4.6F, -9.6F, 9.0F, 9.0F, 1.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // Its curls, all over.
        body.addOrReplaceChild("loin", CubeListBuilder.create()
                        .texOffs(70, 0).addBox(-4.0F, -4.4F, -1.0F, 8.0F, 8.0F, 10.0F, new CubeDeformation(-0.05F, 0.05F, -0.15F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A tuft on each hip.
            body.addOrReplaceChild(side + "rosette", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 60).addBox(left ? -1.2F : -1.8F, -2.0F, -2.0F, 3.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, 0.1F, 0.1F))
                            .texOffs(0, 60).addBox(left ? -1.4F : -1.6F, -3.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.25F, -0.25F, 0.05F)),
                    PartPose.offset(2.4F * out, -2.4F, 5.4F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void act(PetDogEntity dog, float age, float limbSwing, float limbSwingAmount, float partialTick) {
        PoodleEntity.Clip clip = dog instanceof PoodleEntity poodle && !dog.isBaby() ? poodle.getClip() : PoodleEntity.Clip.CURLY;
        boolean curly = clip == PoodleEntity.Clip.CURLY;
        boolean show = clip == PoodleEntity.Clip.SHOW;
        for (ModelPart part : curls) {
            part.visible = curly;
        }
        for (ModelPart part : pompons) {
            part.visible = show;
        }
        mane.visible = curly || show;
        neckCurls.visible = curly || show;
        swingEars(limbSwing, limbSwingAmount);
        float dance = dog.getDoing(PetDogEntity.Doing.DANCING, partialTick);
        if (dance > 0.0F) {
            standUp(dance);
            float step = Mth.sin(age * 0.55F);
            body.y -= Math.abs(step) * 0.8F * dance;
            body.zRot += step * 0.08F * dance;
            rightHindLeg.xRot += step * 0.22F * dance;
            leftHindLeg.xRot -= step * 0.22F * dance;
            rightFrontLeg.xRot += Mth.cos(age * 0.55F) * 0.35F * dance;
            leftFrontLeg.xRot -= Mth.cos(age * 0.55F) * 0.35F * dance;
        }
    }

    @Override
    protected float muzzle() {
        return 5.7F;
    }

    // --- Its poses, worked out so that its feet or its belly are on the ground

    /** Down on its belly, its front legs out ahead of it. */
    @Override
    protected void lie(float k) {
        move(body, k, 9.24F, 0.0F, 0.0F);
        both(rightFrontLeg, leftFrontLeg, k, 1.539F, 0.8F, -1.5F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 1.5F);
        both(rightHindLeg, leftHindLeg, k, -1.049F, 0.0F, -1.08F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.55F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.97F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -1.3F);
    }

    /** Lying down, its chin on the ground. */
    @Override
    protected void restChin(float k) {
        move(neck, k, 0.0F, 0.0F, 1.31F);
        move(head, k, 0.0F, 0.0F, -1.23F);
    }

    /** Low to the ground, to creep up on something. */
    @Override
    protected void crouch(float k) {
        move(body, k, 2.784F, 0.0F, 0.06F);
        move(neck, k, 0.0F, 0.0F, 0.62F);
        move(head, k, 0.0F, 0.0F, -0.56F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.811F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.751F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, -0.67F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.068F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.671F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 0.214F);
        move(tail, k, 0.0F, 0.0F, 0.25F);
    }

    /** Its nose to the ground. */
    @Override
    protected void lowerNose(float k) {
        move(body, k, 1.044F, 0.0F, 0.187F);
        move(neck, k, 0.0F, 0.0F, 1.378F);
        move(head, k, 0.0F, 0.0F, -0.828F);
        both(rightFrontLeg, leftFrontLeg, k, -0.489F, 0.0F, -0.717F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 0.53F);
        both(rightHindLeg, leftHindLeg, k, -0.02F, 0.0F, -0.187F);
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
        move(body, k, 4.656F, 0.0F, -0.933F);
        move(neck, k, 0.0F, 0.0F, 0.42F);
        move(head, k, 0.0F, 0.0F, 0.513F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, 0.933F);
        both(rightHindLeg, leftHindLeg, k, -2.369F, 0.0F, -0.097F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, 1.3F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -1.77F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, 1.5F);
        move(tail, k, 0.0F, 0.0F, -0.117F);
    }

    /** Up on its hind legs, its front paws hanging. */
    private void standUp(float k) {
        move(body, k, -5.523F, 0.0F, -1.12F);
        move(neck, k, 0.0F, 0.0F, 0.56F);
        move(head, k, 0.0F, 0.0F, 0.41F);
        both(rightFrontLeg, leftFrontLeg, k, 0.0F, 0.0F, -0.13F);
        both(rightFrontPaw, leftFrontPaw, k, 0.0F, 0.0F, 2.0F);
        both(rightHindLeg, leftHindLeg, k, 0.0F, 0.0F, 1.26F);
        both(rightHindShin, leftHindShin, k, 0.0F, 0.0F, -0.07F);
        both(rightHock, leftHock, k, 0.0F, 0.0F, -0.05F);
        both(rightHindPaw, leftHindPaw, k, 0.0F, 0.0F, -0.02F);
        move(tail, k, 0.0F, 0.0F, 0.616F);
    }
}
