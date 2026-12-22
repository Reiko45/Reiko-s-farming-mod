package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.island.GiantTortoiseEntity;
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
 * A giant tortoise: a boulder of a shell with worn plates and moss in the seams, on four legs like tree stumps, with a long wrinkled neck and a
 * small wise head. It plods; bends its neck to the ground to graze; stands up on its toes with its neck stretched to the sky to be scratched, or
 * to win an argument; lies down with its neck laid out in front of it; and shuts itself up with its elbows across the door. Texture 256x256.
 */
public class GiantTortoiseModel extends PartsModel<GiantTortoiseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("giant_tortoise"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.8F;

    private final Posture graze;
    private final Posture tall;
    private final Posture tuck;
    private final Posture rest;

    private final ModelPart body;
    private final ModelPart dome;
    private final ModelPart saddle;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontFoot;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontFoot;
    private final ModelPart rightHindLeg;
    private final ModelPart rightHindFoot;
    private final ModelPart leftHindLeg;
    private final ModelPart leftHindFoot;

    public GiantTortoiseModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.dome = body.getChild("dome");
        this.saddle = body.getChild("saddle");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("upper_neck").getChild("head");
        this.jaw = head.getChild("jaw");
        this.tail = body.getChild("tail");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.rightFrontFoot = rightFrontLeg.getChild("right_front_foot");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.leftFrontFoot = leftFrontLeg.getChild("left_front_foot");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.rightHindFoot = rightHindLeg.getChild("right_hind_foot");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.leftHindFoot = leftHindLeg.getChild("left_hind_foot");
        this.graze = new Posture(this).turn("neck", 0.72F, 0.0F, 0.0F).turn("upper_neck", 0.42F, 0.0F, 0.0F).turn("head", -0.42F, 0.0F, 0.0F);
        this.tall = new Posture(this).move("body", 0.0F, -1.7F, 0.0F, 0.0F, 0.0F, 0.0F).move("front_leg", 0.0F, -1.7F, 0.0F, 0.0F, 0.0F, 0.0F)
                .move("hind_leg", 0.0F, -1.7F, 0.0F, 0.0F, 0.0F, 0.0F).move("front_foot", 0.0F, 1.7F, 0.0F, 0.0F, 0.0F, 0.0F)
                .move("hind_foot", 0.0F, 1.7F, 0.0F, 0.0F, 0.0F, 0.0F).move("neck", 0.0F, -0.6F, -1.0F, -0.82F, 0.0F, 0.0F)
                .move("upper_neck", 0.0F, -1.7F, 0.0F, 0.02F, 0.0F, 0.0F).move("head", 0.0F, -1.2F, 0.0F, 0.5F, 0.0F, 0.0F)
                .turn("tail", -0.2F, 0.0F, 0.0F);
        this.tuck = new Posture(this).move("body", 0.0F, 4.8F, 0.0F, 0.0F, 0.0F, 0.0F).move("neck", 0.0F, 0.6F, 5.0F, 0.55F, 0.0F, 0.0F)
                .move("upper_neck", 0.0F, 4.8F, 0.0F, 0.22F, 0.0F, 0.0F).move("head", 0.0F, 5.0F, 0.0F, -0.8F, 0.0F, 0.0F)
                .move("front_leg", 1.8F, 0.8F, 1.6F, -0.5F, -0.95F, 0.2F).move("front_foot", 0.0F, -1.6F, 0.0F, 0.0F, 0.0F, 0.0F)
                .move("hind_leg", 0.4F, 1.1F, -1.8F, 0.5F, 0.2F, 0.1F).move("hind_foot", 0.0F, -2.2F, 0.0F, 0.0F, 0.0F, 0.0F)
                .turn("tail", -0.6F, 0.6F, 0.0F);
        this.rest = new Posture(this).move("body", 0.0F, 4.6F, 0.0F, 0.0F, 0.0F, 0.0F).move("neck", 0.0F, 1.0F, 0.0F, 0.42F, 0.0F, 0.0F)
                .turn("upper_neck", 0.36F, 0.0F, 0.0F).turn("head", -0.5F, 0.0F, 0.0F)
                .move("front_leg", -1.0F, 2.2F, -0.4F, -1.1F, 0.5F, 0.0F).move("hind_leg", -1.2F, 2.1F, 0.4F, 1.15F, -0.5F, 0.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 37).addBox(-9.0F, 0.3F, -13.8F, 18.0F, 3.0F, 28.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                        .texOffs(56, 152).addBox(-6.5F, -5.6F, -13.0F, 13.0F, 7.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 13.4F, 0.0F));
        // The high round shell of the ones that graze.
        body.addOrReplaceChild("dome", CubeListBuilder.create()
                        .texOffs(92, 37).addBox(-13.0F, -1.6F, -13.5F, 26.0F, 3.0F, 27.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F))
                        .texOffs(0, 0).addBox(-10.0F, -1.7F, -17.0F, 20.0F, 3.0F, 34.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F))
                        .texOffs(84, 68).addBox(-12.0F, -5.2F, -12.5F, 24.0F, 4.0F, 25.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F))
                        .texOffs(108, 0).addBox(-9.5F, -5.0F, -15.5F, 19.0F, 4.0F, 31.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(0, 126).addBox(-10.5F, -8.5F, -11.0F, 21.0F, 4.0F, 22.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(0, 68).addBox(-8.0F, -8.3F, -13.0F, 16.0F, 4.0F, 26.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(164, 126).addBox(-8.5F, -10.5F, -9.0F, 17.0F, 3.0F, 18.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(182, 68).addBox(-6.0F, -11.4F, -10.0F, 12.0F, 2.0F, 20.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // A saddleback's shell, low behind and arched up in front.
        PartDefinition saddle = body.addOrReplaceChild("saddle", CubeListBuilder.create()
                        .texOffs(0, 98).addBox(-12.0F, -1.8F, -10.7F, 24.0F, 3.0F, 25.0F, new CubeDeformation(-0.165F, 0.035F, -0.065F))
                        .texOffs(92, 152).addBox(-9.5F, -1.9F, 8.9F, 19.0F, 3.0F, 8.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F))
                        .texOffs(98, 98).addBox(-11.0F, -5.1F, -10.2F, 22.0F, 4.0F, 24.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(146, 152).addBox(-9.0F, -4.8F, 8.7F, 18.0F, 4.0F, 7.0F, new CubeDeformation(-0.365F, -0.165F, -0.265F))
                        .texOffs(86, 126).addBox(-9.5F, -8.1F, -9.6F, 19.0F, 4.0F, 20.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(190, 98).addBox(-6.5F, -9.9F, -9.6F, 13.0F, 3.0F, 17.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F)),
                PartPose.offset(0.0F, 0.4F, 0.8F));
        // The arch over its neck, so that it can reach straight up.
        saddle.addOrReplaceChild("collar", CubeListBuilder.create()
                        .texOffs(196, 152).addBox(-8.0F, -5.7F, -6.0F, 16.0F, 2.0F, 9.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                        .texOffs(222, 37).addBox(-10.1F, -4.3F, -5.2F, 3.0F, 7.0F, 8.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(198, 52).addBox(7.1F, -4.3F, -5.2F, 3.0F, 7.0F, 8.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -4.6F, -8.4F, -0.42F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(198, 37).addBox(-3.0F, -6.8F, -3.0F, 6.0F, 9.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -11.4F, 1.02F, 0.0F, 0.0F));
        PartDefinition upperNeck = neck.addOrReplaceChild("upper_neck", CubeListBuilder.create()
                        .texOffs(236, 16).addBox(-2.5F, -7.2F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, -0.22F, 0.0F, 0.0F));
        PartDefinition head = upperNeck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(220, 52).addBox(-3.0F, -2.9F, -4.8F, 6.0F, 5.0F, 8.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(238, 8).addBox(-2.5F, -1.95F, -7.1F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, -0.35F, -0.1F))
                        .texOffs(202, 90).addBox(-2.5F, 0.15F, -8.1F, 5.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.05F, -0.4F))
                        .texOffs(182, 90).addBox(-2.5F, -3.2F, -2.7F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -6.6F, -0.4F, -0.72F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 165).addBox(-2.5F, -0.3F, -6.1F, 5.0F, 2.0F, 7.0F, new CubeDeformation(-0.165F, -0.265F, -0.165F)),
                PartPose.offset(0.0F, 1.7F, -1.4F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(238, 0).addBox(-1.5F, -0.3F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(208, 31).addBox(-1.0F, 4.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 1.2F, 14.6F, 0.9F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(208, 16).addBox(left ? -3.4F : -3.6F, -3.2F, -3.6F, 7.0F, 8.0F, 7.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                    PartPose.offset(8.4F * out, 15.0F, -8.6F));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 152).addBox(-3.5F, -0.8F, -3.6F, 7.0F, 6.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                            .texOffs(250, 0).addBox(left ? 1.8F : -2.8F, 3.25F, -4.15F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.07F, -0.18F, -0.23F))
                            .texOffs(250, 4).addBox(left ? 0.65F : -1.65F, 3.25F, -4.15F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.07F, -0.18F, -0.23F))
                            .texOffs(216, 31).addBox(-0.5F, 3.25F, -4.15F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.07F, -0.18F, -0.23F))
                            .texOffs(222, 31).addBox(left ? -1.65F : 0.65F, 3.25F, -4.15F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.07F, -0.18F, -0.23F))
                            .texOffs(228, 31).addBox(left ? -2.8F : 1.8F, 3.25F, -4.15F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.07F, -0.18F, -0.23F)),
                    PartPose.offset(0.2F * out, 4.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(208, 0).addBox(left ? -3.4F : -3.6F, -3.2F, -4.0F, 7.0F, 8.0F, 8.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                    PartPose.offset(7.8F * out, 15.0F, 9.4F));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 152).addBox(-3.5F, -0.8F, -3.5F, 7.0F, 6.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                            .texOffs(234, 31).addBox(left ? 1.7F : -2.7F, 3.25F, -4.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.07F, -0.18F, -0.23F))
                            .texOffs(240, 31).addBox(left ? 0.2333F : -1.2333F, 3.25F, -4.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.07F, -0.18F, -0.23F))
                            .texOffs(246, 31).addBox(left ? -1.2333F : 0.2333F, 3.25F, -4.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.07F, -0.18F, -0.23F))
                            .texOffs(244, 37).addBox(left ? -2.7F : 1.7F, 3.25F, -4.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.07F, -0.18F, -0.23F)),
                    PartPose.offset(0.1F * out, 4.0F, 0.2F));
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(GiantTortoiseEntity tortoise, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        boolean arched = tortoise.getCoat().equals(GiantTortoiseEntity.SADDLEBACK);
        saddle.visible = arched;
        dome.visible = !arched;
        float age = ageInTicks + tortoise.getId() * 31.0F;
        float shut = tortoise.getTucked(partialTick);
        float lying = Math.max(tortoise.getAsleep(partialTick), tortoise.getWallow(partialTick)) * (1.0F - shut);
        float stretched = tortoise.getTall(partialTick) * (1.0F - shut) * (1.0F - lying);
        float up = (1.0F - shut) * (1.0F - lying);
        // One stump after the other, its shell rocking over them.
        float moving = Math.min(1.0F, limbSwingAmount * 3.0F) * up;
        float step = limbSwing * 1.5F;
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, step, moving, 1.0F, 0.42F);
        rightFrontFoot.xRot -= rightFrontLeg.xRot * 0.8F;
        leftFrontFoot.xRot -= leftFrontLeg.xRot * 0.8F;
        rightHindFoot.xRot -= rightHindLeg.xRot * 0.8F;
        leftHindFoot.xRot -= leftHindLeg.xRot * 0.8F;
        body.zRot += Mth.sin(step) * 0.035F * moving;
        body.y -= Math.abs(Mth.cos(step)) * 0.4F * moving;
        neck.xRot += Mth.cos(step * 2.0F) * 0.05F * moving;
        float grazing = tortoise.getHeadDown(partialTick) * up * (1.0F - stretched);
        graze.apply(grazing);
        // It bites, and pulls its head back to tear it off.
        float bite = Math.max(0.0F, Mth.sin(age * 0.3F)) * grazing;
        jaw.xRot += bite * 0.35F;
        neck.xRot -= Math.max(0.0F, Mth.sin(age * 0.3F + 1.9F)) * 0.12F * grazing;
        tall.apply(stretched);
        head.xRot += Mth.sin(age * 0.06F) * 0.08F * stretched;
        head.zRot += Mth.sin(age * 0.045F) * 0.12F * stretched;
        tuck.apply(shut);
        rest.apply(lying);
        float roll = Mth.sin(age * 0.11F) * 0.07F * tortoise.getWallow(partialTick) * (1.0F - shut);
        body.zRot += roll;
        float still = up * (1.0F - grazing);
        neck.yRot += Mth.clamp(netHeadYaw, -60.0F, 60.0F) * 0.4F * Mth.DEG_TO_RAD * still;
        look(head, netHeadYaw * 0.5F * still, headPitch * 0.6F * still * (1.0F - stretched));
        // It breathes slowly, its neck going in and out a little.
        neck.y += Mth.sin(age * 0.05F) * 0.25F * (1.0F - shut);
        tail.yRot += Mth.sin(step) * 0.2F * moving;
    }
}
