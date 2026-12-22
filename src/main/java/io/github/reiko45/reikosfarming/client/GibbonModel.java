package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ape.PrimateEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity.Action;
import io.github.reiko45.reikosfarming.asianforest.GibbonEntity;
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
 * A gibbon: a slip of a body without a tail, and arms longer than all of it. It goes hand over hand under the branches with its legs tucked up,
 * walks along on its hind legs with its arms held up out of the way, sits to eat and to groom, and sings with its head thrown back.
 * Texture 128x64.
 */
public class GibbonModel extends PartsModel<GibbonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("gibbon"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.62F;
    /** How much bigger a siamang is than the rest. */
    static final float SIAMANG = 1.15F;
    /** How far over its feet its hand is as it hangs, in the model's own pixels. */
    private static final float HAND = 41.8F;


    private final Posture down;
    private final Posture sit;
    private final Posture eat;
    private final Posture groom;
    private final Posture sing;
    private final Posture sleep;
    private final Posture climb;
    private final Posture ride;
    private final Posture hang;
    private final Posture rightGrip;
    private final Posture leftGrip;
    private final Posture rightDangle;
    private final Posture leftDangle;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart sac;
    private final ModelPart rightArm;
    private final ModelPart rightForearm;
    private final ModelPart rightHand;
    private final ModelPart leftArm;
    private final ModelPart leftForearm;
    private final ModelPart leftHand;
    private final ModelPart rightLeg;
    private final ModelPart rightShin;
    private final ModelPart leftLeg;
    private final ModelPart leftShin;

    public GibbonModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.sac = head.getChild("sac");
        this.rightArm = body.getChild("right_arm");
        this.rightForearm = rightArm.getChild("right_forearm");
        this.rightHand = rightForearm.getChild("right_hand");
        this.leftArm = body.getChild("left_arm");
        this.leftForearm = leftArm.getChild("left_forearm");
        this.leftHand = leftForearm.getChild("left_hand");
        this.rightLeg = root.getChild("right_leg");
        this.rightShin = rightLeg.getChild("right_shin");
        this.leftLeg = root.getChild("left_leg");
        this.leftShin = leftLeg.getChild("left_shin");
        this.down = new Posture(this).turn("arm", 0.65F, 0.0F, -2.0F).turn("forearm", -1.4F, 0.0F, -0.75F).turn("hand", 1.2F, 0.0F, 0.0F);
        this.sit = new Posture(this).move("body", 0.0F, 7.6F, 0.0F, 0.1F, 0.0F, 0.0F).move("leg", 0.0F, 7.5F, 0.0F, -1.85F, -0.3F, 0.0F)
                .turn("shin", 1.55F, 0.0F, 0.0F).turn("foot", 0.3F, 0.0F, 0.0F).turn("arm", 1.15F, 0.0F, -1.75F)
                .turn("forearm", -2.25F, 0.0F, -0.75F).turn("hand", 1.75F, 0.0F, 0.0F);
        this.eat = new Posture(this).turn("right_arm", -1.6F, 0.0F, 0.0F).turn("right_forearm", -0.3F, 0.0F, 0.4F)
                .turn("right_hand", -0.7F, 0.0F, 0.0F).turn("head", 0.1F, 0.0F, 0.0F);
        this.groom = new Posture(this).turn("arm", -1.75F, 0.0F, 0.1F).turn("forearm", 0.75F, 0.0F, 0.35F).turn("hand", -0.5F, 0.0F, 0.0F)
                .turn("head", 0.3F, 0.0F, 0.0F);
        this.sing = new Posture(this).turn("head", -0.55F, 0.0F, 0.0F).turn("body", -0.14F, 0.0F, 0.0F).turn("jaw", 0.5F, 0.0F, 0.0F);
        this.sleep = new Posture(this).move("body", 0.0F, 7.8F, 0.0F, 0.45F, 0.0F, 0.0F).move("leg", 0.0F, 7.5F, 0.0F, -1.85F, -0.2F, 0.0F)
                .turn("shin", 1.55F, 0.0F, 0.0F).turn("foot", 0.3F, 0.0F, 0.0F).turn("head", 0.75F, 0.0F, 0.0F)
                .turn("arm", -0.55F, 0.0F, -1.9F).turn("forearm", -1.45F, 0.0F, -1.4F).turn("hand", 0.9F, 0.0F, 0.0F);
        this.climb = new Posture(this).turn("body", 0.12F, 0.0F, 0.0F).turn("arm", -0.55F, 0.0F, 0.55F).turn("forearm", 0.35F, 0.0F, -0.3F)
                .turn("leg", -0.85F, -0.2F, 0.0F).turn("shin", 0.7F, 0.0F, 0.0F).turn("foot", -0.3F, 0.0F, 0.0F)
                .turn("head", -0.3F, 0.0F, 0.0F);
        this.ride = new Posture(this).move("body", 0.0F, 6.0F, 0.0F, 0.35F, 0.0F, 0.0F).move("leg", 0.0F, 5.6F, 0.0F, -0.9F, 0.0F, 0.75F)
                .turn("shin", 0.9F, 0.0F, 0.0F).turn("arm", -0.7F, 0.0F, -1.9F).turn("forearm", -0.7F, 0.0F, -1.2F)
                .turn("head", -0.2F, 0.0F, 0.0F);
        this.hang = new Posture(this).turn("body", -0.06F, 0.0F, 0.0F).turn("leg", -1.0F, -0.1F, 0.0F).turn("shin", 0.95F, 0.0F, 0.0F)
                .turn("foot", 0.6F, 0.0F, 0.0F);
        this.rightGrip = new Posture(this).turn("right_arm", 0.15F, 0.0F, 0.82F).turn("right_forearm", 0.0F, 0.0F, -0.72F)
                .turn("right_hand", 1.0F, 0.0F, 0.0F).turn("right_fingers", -0.9F, 0.0F, 0.0F);
        this.leftGrip = new Posture(this).turn("left_arm", 0.15F, 0.0F, -0.82F).turn("left_forearm", 0.0F, 0.0F, 0.72F)
                .turn("left_hand", 1.0F, 0.0F, 0.0F).turn("left_fingers", -0.9F, 0.0F, 0.0F);
        this.rightDangle = new Posture(this).turn("right_arm", 0.0F, 0.0F, -1.95F).turn("right_forearm", -0.7F, 0.0F, -0.7F)
                .turn("right_hand", 0.8F, 0.0F, 0.0F);
        this.leftDangle = new Posture(this).turn("left_arm", 0.0F, 0.0F, 1.95F).turn("left_forearm", -0.7F, 0.0F, 0.7F)
                .turn("left_hand", 0.8F, 0.0F, 0.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -11.4F, -3.0F, 8.0F, 7.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(54, 0).addBox(-3.5F, -5.3F, -2.5F, 7.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(36, 13).addBox(-5.0F, -11.2F, -1.95F, 10.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, -0.4F, -0.05F))
                        .texOffs(0, 23).addBox(-3.0F, -8.6F, -3.2F, 6.0F, 6.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(64, 13).addBox(-3.0F, -0.6F, -2.4F, 6.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 14.0F, 0.4F, 0.06F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 0).addBox(-3.5F, -6.0F, -2.8F, 7.0F, 6.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F))
                        .texOffs(86, 13).addBox(-3.0F, -7.1F, -2.3F, 6.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                        .texOffs(38, 23).addBox(-3.0F, -5.3F, 2.65F, 6.0F, 5.0F, 1.0F, new CubeDeformation(-0.3F, -0.3F, -0.05F))
                        .texOffs(52, 23).addBox(-2.5F, -4.9F, -3.2F, 5.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(34, 30).addBox(-2.5F, -5.05F, -3.6F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F))
                        .texOffs(76, 23).addBox(-1.5F, -3.0F, -4.2F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.2F)),
                PartPose.offset(0.0F, -11.0F, -0.5F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 17).addBox(left ? -0.25F : -0.75F, -1.05F, -0.4F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, 0.0F)),
                    PartPose.offsetAndRotation(3.2F * out, -3.2F, 0.2F, 0.0F, -0.4F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Golden tufts, on a yellow-cheeked gibbon's father.
            head.addOrReplaceChild(side + "cheek", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 23).addBox(left ? -1.1F : -2.9F, -2.6F, -1.0F, 4.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F)),
                    PartPose.offsetAndRotation(2.5F * out, -1.9F, -1.4F, 0.0F, -0.35F * out, -0.1F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(20, 30).addBox(-1.5F, -0.2F, -1.55F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.065F, 0.035F, -0.015F)),
                PartPose.offset(0.0F, -0.8F, -2.6F));
        // A siamang's throat, that blows up like a balloon when it sings.
        head.addOrReplaceChild("sac", CubeListBuilder.create()
                        .texOffs(26, 23).addBox(-1.5F, -1.0F, -1.8F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, -0.3F))
                        .texOffs(64, 23).addBox(-2.0F, -0.5F, -1.3F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(0, 30).addBox(-1.5F, -0.5F, -2.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.365F, -0.365F, -0.065F)),
                PartPose.offset(0.0F, 0.6F, -1.9F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = body.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 0).addBox(-2.0F, -1.8F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.3F))
                            .texOffs(110, 0).addBox(-1.5F, 4.3F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.15F, -0.3F, -0.05F)),
                    PartPose.offsetAndRotation(3.9F * out, -9.4F, 0.2F, -0.15F, 0.0F, -2.25F * out));
            PartDefinition forearm = arm.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 13).addBox(-1.5F, -0.9F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F))
                            .texOffs(12, 13).addBox(-1.5F, 5.4F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.45F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 10.4F, 0.0F, 0.0F, 0.0F, -0.75F * out));
            PartDefinition hand = forearm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 23).addBox(-1.5F, -0.4F, -1.05F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.25F, 0.0F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 11.2F, 0.0F, -1.0F, 0.0F, 0.0F));
            // Four long fingers bent into a hook, and a thumb out of the way.
            hand.addOrReplaceChild(side + "fingers", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 13).addBox(left ? 0.465F : -1.465F, -0.05F, -0.6F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.155F, 0.02F, -0.03F))
                            .texOffs(122, 0).addBox(left ? -0.155F : -0.845F, -0.3F, -0.6F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.225F, -0.3F, -0.1F))
                            .texOffs(122, 5).addBox(left ? -0.775F : -0.225F, -0.3F, -0.6F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.225F, -0.3F, -0.1F))
                            .texOffs(16, 30).addBox(left ? -1.395F : 0.395F, -0.05F, -0.6F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.225F, -0.05F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 2.4F, 0.1F, -0.5F, 0.0F, 0.0F));
            hand.addOrReplaceChild(side + "thumb", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 30).addBox(left ? -0.55F : -0.45F, -0.05F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.05F, -0.1F)),
                    PartPose.offsetAndRotation(-1.1F * out, 0.6F, -0.2F, 0.0F, 0.0F, 0.6F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 0).addBox(left ? -1.95F : -2.05F, -1.4F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(2.2F * out, 13.8F, 0.4F, -0.45F, -0.12F * out, 0.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 13).addBox(-1.5F, -0.4F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 5.0F, -0.8F, 0.75F, 0.0F, 0.0F));
            PartDefinition foot = shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 13).addBox(-1.5F, -0.35F, -2.8F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.35F, -0.2F))
                            .texOffs(96, 23).addBox(left ? 0.475F : -1.475F, -0.25F, -4.8F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.225F, -0.45F, -0.4F))
                            .texOffs(104, 23).addBox(left ? -0.175F : -0.825F, -0.25F, -4.8F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.225F, -0.45F, -0.4F))
                            .texOffs(112, 23).addBox(left ? -0.825F : -0.175F, -0.25F, -4.8F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.225F, -0.45F, -0.4F))
                            .texOffs(120, 23).addBox(left ? -1.475F : 0.475F, -0.25F, -4.8F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.225F, -0.45F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 5.2F, 0.2F, -0.3F, -0.18F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 30).addBox(left ? -0.6F : -0.4F, -0.25F, -2.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.05F, -0.2F)),
                    PartPose.offsetAndRotation(-1.1F * out, 0.5F, -1.0F, 0.0F, 0.75F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(GibbonEntity gibbon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        float age = ageInTicks + gibbon.getId() * 23.0F;
        float hang = gibbon.getHanging(partialTick);
        float sleeping = gibbon.getSleeping(partialTick) * (1.0F - hang);
        float riding = gibbon.getVehicle() instanceof PrimateEntity ? 1.0F - sleeping : 0.0F;
        float climbing = gibbon.getClimbing(partialTick) * (1.0F - sleeping) * (1.0F - hang);
        float sitting = gibbon.getSitting(partialTick) * (1.0F - sleeping) * (1.0F - climbing) * (1.0F - hang);
        float upright = Math.max(0.0F, 1.0F - sleeping - riding - climbing - sitting - hang);
        float moving = Math.min(1.0F, limbSwingAmount * 1.6F) * upright;
        // Walking, its arms go up for balance; standing, they hang down.
        down.apply(upright - moving);
        float stride = limbSwing * 0.85F;
        rightLeg.xRot += Mth.cos(stride) * 0.8F * moving;
        leftLeg.xRot -= Mth.cos(stride) * 0.8F * moving;
        rightShin.xRot += Math.max(0.0F, Mth.sin(stride)) * 0.7F * moving;
        leftShin.xRot += Math.max(0.0F, -Mth.sin(stride)) * 0.7F * moving;
        body.zRot += Mth.cos(stride) * 0.12F * moving;
        body.y -= Math.abs(Mth.sin(stride)) * 0.7F * moving;
        rightArm.zRot += Mth.sin(stride + 0.6F) * 0.2F * moving;
        leftArm.zRot += Mth.sin(stride + 0.6F) * 0.2F * moving;
        rightHand.xRot += Mth.sin(stride * 2.0F) * 0.25F * moving;
        leftHand.xRot += Mth.sin(stride * 2.0F + 1.4F) * 0.25F * moving;
        sit.apply(sitting);
        sleep.apply(sleeping);
        ride.apply(riding);
        climb.apply(climbing);
        float pull = climbing(gibbon) * climbing;
        rightArm.xRot += Mth.sin(age * 0.5F) * 0.35F * pull;
        leftArm.xRot -= Mth.sin(age * 0.5F) * 0.35F * pull;
        rightLeg.xRot -= Mth.sin(age * 0.5F) * 0.3F * pull;
        leftLeg.xRot += Mth.sin(age * 0.5F) * 0.3F * pull;
        float awake = (1.0F - sleeping) * (1.0F - climbing);
        eat(gibbon.getPose(Action.EAT, partialTick) * awake * (1.0F - hang), age);
        float grooming = gibbon.getPose(Action.GROOM, partialTick) * awake * (1.0F - hang);
        groom.apply(grooming);
        rightForearm.xRot += Mth.sin(age * 0.35F) * 0.14F * grooming;
        leftForearm.xRot += Mth.sin(age * 0.35F + 2.1F) * 0.14F * grooming;
        sing(gibbon, gibbon.getPose(Action.SING, partialTick) * awake, age);
        if (hang > 0.0F) {
            swing(gibbon, hang, age);
        }
        look(head, netHeadYaw * (1.0F - sleeping), headPitch * 0.7F * (1.0F - sleeping));
        body.yScale = 1.0F + Mth.sin(age * (sleeping > 0.5F ? 0.05F : 0.09F)) * 0.008F;
    }

    /** To its mouth and down again. */
    private void eat(float eating, float age) {
        eat.apply(eating);
        float lowered = Mth.clamp(Mth.sin(age * 0.16F) * 1.5F, 0.0F, 1.0F) * eating;
        rightArm.xRot += 0.4F * lowered;
        rightForearm.xRot += 0.5F * lowered;
        jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.7F)) * 0.2F * eating;
    }

    /** Whoops that swell and fall, its throat blown up if it's a siamang. */
    private void sing(GibbonEntity gibbon, float singing, float age) {
        float whoop = 0.5F + 0.5F * Mth.sin(age * 0.33F);
        sing.apply(singing * (0.6F + 0.4F * whoop));
        jaw.xRot += 0.25F * whoop * singing;
        float throat = gibbon.isSiamang() ? 0.6F + (0.5F + 1.1F * (1.0F - whoop)) * singing : 1.0F;
        sac.xScale = throat;
        sac.yScale = throat;
        sac.zScale = throat;
        sac.y += (throat - 1.0F) * 1.2F;
        sac.z -= (throat - 1.0F) * 0.8F;
    }

    /**
     * Under the branch: one hand has hold of it, the other lets go of the last one behind it and swings down, and its legs trail after. Which
     * hand is whose turn goes by how many holds it has taken.
     */
    private void swing(GibbonEntity gibbon, float hang, float age) {
        float since = gibbon.sinceSwing(partialTick);
        boolean left = (gibbon.hold() & 1) == 1;
        float reached = ModelPoses.ease(since, 4.0F);
        float letGo = ModelPoses.ease(since - 3.0F, 5.0F);
        float over = ModelPoses.ease(since, 9.0F);
        this.hang.apply(hang);
        // Off its feet and up: from the ground both hands reach.
        float holding = 1.0F - letGo;
        (left ? leftGrip : rightGrip).apply(hang * reached);
        (left ? leftDangle : rightDangle).apply(hang * (1.0F - reached));
        (left ? rightGrip : leftGrip).apply(hang * holding);
        (left ? rightDangle : leftDangle).apply(hang * letGo);
        ModelPart to = left ? leftArm : rightArm;
        ModelPart from = left ? rightArm : leftArm;
        to.xRot += (-1.15F * (1.0F - over) * reached) * hang;
        from.xRot += (1.0F * Mth.clamp(since / 8.0F, 0.0F, 1.0F) * holding - Mth.sin(since * 0.25F) * 0.25F * letGo) * hang;
        float sway = Mth.cos(Math.max(0.0F, since - 6.0F) * 0.24F) * (float) Math.exp(-Math.max(0.0F, since - 6.0F) * 0.05F);
        float trail = (over < 1.0F ? Mth.sin(over * Mth.PI) * -0.55F : 0.0F) + 0.3F * sway * over;
        body.xRot += trail * 0.55F * hang;
        rightLeg.xRot += (trail * 0.9F + Mth.sin(age * 0.08F) * 0.06F) * hang;
        leftLeg.xRot += (trail * 0.7F - Mth.sin(age * 0.08F) * 0.06F) * hang;
        body.zRot += (left ? 0.1F : -0.1F) * over * hang;
        // A siamang's arms are longer, and it hangs lower for it: every hand comes to the same height.
        if (gibbon.isSiamang()) {
            root.y += HAND * (1.0F - 1.0F / SIAMANG) * hang;
        }
    }

    /** Moves {@code pose} to the hollow of its right hand. */
    void translateToHand(PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        rightArm.translateAndRotate(pose);
        rightForearm.translateAndRotate(pose);
        rightHand.translateAndRotate(pose);
        pose.translate(0.0F, 2.6F / 16.0F, -1.9F / 16.0F);
    }
}
