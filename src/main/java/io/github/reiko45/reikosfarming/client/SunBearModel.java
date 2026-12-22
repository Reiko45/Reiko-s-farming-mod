package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.asianforest.SunBearEntity;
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
 * A sun bear: small, sleek and black, with a short pale muzzle and the sun rising on its chest. It rolls along pigeon-toed, stands up at a bees' nest
 * with its long tongue going in and out, rakes at a trunk with its claws, sits up like a person, climbs, and sleeps flat out along a
 * branch. Texture 128x128.
 */
public class SunBearModel extends PartsModel<SunBearEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sun_bear"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.78F;

    private final Posture stand;
    private final Posture claw;
    private final Posture sit;
    private final Posture climb;
    private final Posture sleep;

    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart jaw;
    private final ModelPart tongue;
    private final ModelPart tongueTip;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontPaw;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontPaw;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public SunBearModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.jaw = head.getChild("jaw");
        this.tongue = jaw.getChild("tongue");
        this.tongueTip = tongue.getChild("tongue_tip");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.rightFrontPaw = rightFrontLeg.getChild("right_front_paw");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.leftFrontPaw = leftFrontLeg.getChild("left_front_paw");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.stand = new Posture(this).move("body", 0.0F, -3.466F, 6.396F, -1.25F, 0.0F, 0.0F)
                .move("front_leg", 0.0F, -12.891F, 9.733F, -0.9F, 0.0F, 0.0F).turn("neck", 0.7F, 0.0F, 0.0F).turn("head", 0.35F, 0.0F, 0.0F);
        this.claw = new Posture(this).turn("front_leg", -0.75F, 0.0F, 0.0F).turn("head", 0.15F, 0.0F, 0.0F);
        this.sit = new Posture(this).move("body", 0.0F, 0.574F, 4.539F, -0.95F, 0.0F, 0.0F)
                .move("front_leg", 0.0F, -7.1F, 6.017F, -0.4F, 0.0F, 0.0F).turn("neck", 0.55F, 0.0F, 0.0F).turn("head", 0.35F, 0.0F, 0.0F)
                .move("hind_leg", 0.0F, 6.6F, -1.2F, -1.45F, -0.42F, 0.0F);
        this.climb = new Posture(this).move("body", 0.0F, -3.242F, 7.428F, -1.42F, 0.0F, 0.0F)
                .move("front_leg", 0.0F, -13.388F, 12.023F, -1.77F, 0.0F, 0.2F).turn("neck", 0.45F, 0.0F, 0.0F)
                .turn("head", 0.25F, 0.0F, 0.0F).move("hind_leg", 0.0F, -1.0F, 0.0F, -0.95F, 0.0F, 0.3F);
        this.sleep = new Posture(this).move("body", 0.0F, 6.2F, 0.0F, 0.0F, 0.0F, 0.0F).turn("neck", 0.3F, 0.0F, 0.0F)
                .turn("head", 0.05F, 0.0F, 0.18F).move("front_leg", -1.4F, 3.6F, 0.0F, -0.2F, 0.0F, 1.0F)
                .move("hind_leg", -1.4F, 3.2F, 0.0F, 0.3F, 0.0F, 1.05F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.5F, -5.8F, -3.0F, 13.0F, 12.0F, 11.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(0, 38).addBox(-5.5F, -6.8F, -2.0F, 11.0F, 2.0F, 9.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(70, 23).addBox(-5.0F, -4.7F, 7.2F, 10.0F, 10.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 11.2F, 1.4F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-6.0F, -6.0F, -5.2F, 12.0F, 12.0F, 9.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(40, 38).addBox(-5.0F, -6.8F, -3.6F, 10.0F, 2.0F, 7.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, -0.2F, -5.6F));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(22, 23).addBox(-4.5F, -4.1F, -4.4F, 9.0F, 9.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, -1.6F, -3.6F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-4.5F, -4.2F, -5.2F, 9.0F, 8.0F, 8.0F, new CubeDeformation(0.0F, 0.0F, -0.4F))
                        .texOffs(18, 49).addBox(-3.5F, -5.2F, -3.8F, 7.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(44, 49).addBox(-2.5F, -1.45F, -8.0F, 5.0F, 4.0F, 4.0F, new CubeDeformation(-0.3F, -0.25F, 0.0F))
                        .texOffs(118, 28).addBox(-1.5F, -1.75F, -8.75F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.15F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -0.8F, -3.8F, 0.06F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 16).addBox(left ? -1.05F : -1.95F, -1.8F, -0.95F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, -0.1F, -0.45F)),
                    PartPose.offsetAndRotation(4.3F * out, -3.0F, -0.6F, 0.0F, -0.2F * out, 0.5F * out));
        }
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(62, 49).addBox(-2.0F, -0.5F, -3.2F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 2.2F, -4.2F));
        // Its tongue, as long as its head: tucked away in its mouth till there is honey.
        PartDefinition tongue = jaw.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(90, 16).addBox(-1.0F, -0.3F, -3.8F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, -2.6F));
        tongue.addOrReplaceChild("tongue_tip", CubeListBuilder.create()
                        .texOffs(102, 16).addBox(-1.0F, -0.325F, -3.8F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.4F, -0.325F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, -3.4F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(118, 23).addBox(-1.5F, -0.6F, -0.7F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, 9.0F, 0.4F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 23).addBox(left ? -2.45F : -2.55F, -2.9F, -2.45F, 5.0F, 9.0F, 5.0F, new CubeDeformation(-0.18F, -0.23F, 0.02F))
                            .texOffs(0, 49).addBox(-2.0F, 4.95F, -2.45F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, -0.05F, -0.45F)),
                    PartPose.offsetAndRotation(4.0F * out, 13.6F, -6.8F, 0.0F, 0.0F, -0.1F * out));
            // Turned-in paws, and claws like sickles.
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 38).addBox(-2.5F, -0.65F, -3.6F, 5.0F, 3.0F, 6.0F, new CubeDeformation(-0.2F, -0.45F, -0.1F))
                            .texOffs(116, 38).addBox(left ? 1.1F : -2.1F, 0.85F, -5.8F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.05F, -0.1F))
                            .texOffs(116, 42).addBox(left ? 0.1F : -1.1F, 0.85F, -5.8F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.05F, -0.1F))
                            .texOffs(78, 49).addBox(left ? -0.9F : -0.1F, 0.85F, -5.8F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.05F, -0.1F))
                            .texOffs(86, 49).addBox(left ? -1.9F : 0.9F, 0.85F, -5.8F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.05F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 8.5F, 0.0F, 0.0F, 0.32F * out, 0.1F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 23).addBox(left ? -2.45F : -2.55F, -3.6F, -3.0F, 5.0F, 9.0F, 6.0F, new CubeDeformation(-0.05F, -0.4F, 0.0F))
                            .texOffs(96, 38).addBox(left ? -2.45F : -2.55F, 4.5F, -2.4F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.45F, -0.1F, -0.4F)),
                    PartPose.offset(3.9F * out, 13.9F, 7.0F));
            hindLeg.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 23).addBox(-2.5F, -0.65F, -4.1F, 5.0F, 3.0F, 7.0F, new CubeDeformation(-0.2F, -0.45F, -0.4F))
                            .texOffs(94, 49).addBox(left ? 1.1F : -2.1F, 0.8F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.2F))
                            .texOffs(100, 49).addBox(left ? 0.1F : -1.1F, 0.8F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.2F))
                            .texOffs(106, 49).addBox(left ? -0.9F : -0.1F, 0.8F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.2F))
                            .texOffs(112, 49).addBox(left ? -1.9F : 0.9F, 0.8F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 8.2F, 0.0F, 0.0F, 0.12F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(SunBearEntity bear, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        float age = ageInTicks + bear.getId() * 29.0F;
        rightEar.zRot += Math.max(0.0F, Mth.sin(age * 0.05F) - 0.9F) * 3.0F;
        leftEar.zRot -= Math.max(0.0F, Mth.sin(age * 0.043F + 1.0F) - 0.9F) * 3.0F;
        boolean climbs = bear.isClimbing();
        float out = bear.getTongue(partialTick);
        boolean licking = bear.getAction() == SunBearEntity.Action.LICKING;
        tongue(out, licking, age);
        if (climbs) {
            climb.apply(1.0F);
            float reach = Mth.sin(age * 0.35F) * climbing(bear);
            rightFrontLeg.xRot -= reach * 0.45F;
            leftFrontLeg.xRot += reach * 0.45F;
            rightHindLeg.xRot += reach * 0.4F;
            leftHindLeg.xRot -= reach * 0.4F;
            return;
        }
        if (bear.isAsleep()) {
            sleep.apply(1.0F);
            chest.yScale = 1.0F + Mth.sin(age * 0.05F) * 0.02F;
            return;
        }
        float moving = Math.min(1.0F, limbSwingAmount * 1.3F);
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, moving, 0.7F, 0.75F);
        // It rolls from side to side, its toes turned in.
        body.zRot = Mth.sin(limbSwing * 0.7F) * 0.06F * moving;
        chest.yRot = Mth.sin(limbSwing * 0.7F) * 0.06F * moving;
        rightFrontPaw.xRot = Math.max(0.0F, Mth.sin(limbSwing * 0.7F + Mth.PI)) * 0.7F * moving;
        leftFrontPaw.xRot = Math.max(0.0F, Mth.sin(limbSwing * 0.7F)) * 0.7F * moving;
        neck.xRot += 0.12F + Mth.sin(limbSwing * 1.4F) * 0.05F * moving;
        chest.yScale = 1.0F + Mth.sin(age * 0.07F) * 0.008F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.35F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        float up = bear.getUp(partialTick) * (1.0F - bear.getSat(partialTick));
        stand.apply(up);
        if (bear.getAction() == SunBearEntity.Action.CLAWING) {
            // One paw after the other, down the bark.
            float rake = Mth.sin(age * 0.55F);
            claw.apply(up);
            rightFrontLeg.xRot += rake * 0.4F * up;
            leftFrontLeg.xRot -= rake * 0.4F * up;
            rightFrontPaw.xRot -= Math.max(0.0F, rake) * 0.5F * up;
            leftFrontPaw.xRot -= Math.max(0.0F, -rake) * 0.5F * up;
            body.zRot += rake * 0.05F * up;
        } else if (licking) {
            // Hugging the nest, its nose in the hole.
            rightFrontLeg.xRot -= 0.35F * up;
            leftFrontLeg.xRot -= 0.35F * up;
            head.xRot += Mth.sin(age * 0.4F) * 0.08F * up;
        }
        sit.apply(bear.getSat(partialTick));
    }

    /** {@code out} (0 to 1) of its mouth: in and out for honey, or just hanging there. */
    private void tongue(float out, boolean licking, float age) {
        tongue.visible = out > 0.02F;
        tongueTip.visible = out > 0.35F;
        tongue.z += 3.2F * (1.0F - out);
        jaw.xRot += 0.3F * out;
        if (licking) {
            float lick = 0.5F + 0.5F * Mth.sin(age * 0.8F);
            tongue.z += 1.6F * lick * out;
            tongue.xRot = -0.35F * lick * out;
            tongueTip.xRot = (-0.5F + 0.7F * lick) * out;
        } else {
            tongue.xRot = 0.75F * out + Mth.sin(age * 0.1F) * 0.06F * out;
            tongueTip.xRot = 0.55F * out;
        }
    }
}
