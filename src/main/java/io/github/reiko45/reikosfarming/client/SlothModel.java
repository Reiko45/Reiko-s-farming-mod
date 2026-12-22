package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.jungle.SlothEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * A sloth, in a shaggy coat of overlapping locks, hanging upside down by its claws with its face the right way up. It's built the right
 * way up, too, and turned over to hang; it climbs hugging the trunk, holds on to somebody's back the same way, and on the ground it can
 * only drag itself along. A two-toed sloth has two claws to a hand, and three to a foot. Its renderer draws it at {@value #SCALE}.
 * Texture 128x64.
 */
public class SlothModel extends PartsModel<SlothEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sloth"), "main");
    /** How big it's drawn. */
    public static final float SCALE = 0.6F;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart[] hanging;
    private final ModelPart[] arms;
    private final ModelPart[] forearms;
    private final ModelPart[] legs;
    private final ModelPart[] shins;
    private final ModelPart[] outerClaws;
    private final ModelPart[] middleClaws;
    private final ModelPart[] innerClaws;

    public SlothModel(ModelPart root) {
        super(root);
        body = find("body");
        neck = find("neck");
        head = find("head");
        tail = find("tail");
        hanging = pair("hanging");
        arms = pair("arm");
        forearms = pair("forearm");
        legs = pair("leg");
        shins = pair("shin");
        outerClaws = pair("arm_claw1");
        middleClaws = pair("arm_claw2");
        innerClaws = pair("arm_claw3");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The trunk, and the shaggy coat that hangs off it: two layers of locks a side and a ruff at the rump.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-4.5F, -4.5F, -8.0F, 9.0F, 9.0F, 8.0F)
                        .texOffs(0, 0).addBox(-5.0F, -5.0F, -0.5F, 10.0F, 10.0F, 8.0F)
                        .texOffs(0, 18).addBox(-3.0F, -5.8F, -6.5F, 6.0F, 1.0F, 13.0F),
                PartPose.offset(0.0F, 11.0F, 0.0F));
        body.addOrReplaceChild("right_coat", CubeListBuilder.create()
                        .texOffs(85, 0).addBox(-0.5F, 0.0F, -7.5F, 1.0F, 9.0F, 15.0F),
                PartPose.offsetAndRotation(-4.6F, -3.2F, 0.0F, 0.0F, 0.0F, 0.16F));
        body.addOrReplaceChild("right_over_coat", CubeListBuilder.create()
                        .texOffs(56, 15).addBox(-0.5F, 0.0F, -6.5F, 1.0F, 6.0F, 14.0F),
                PartPose.offsetAndRotation(-3.4F, -5.2F, 0.0F, 0.0F, 0.0F, 0.42F));
        // The locks that hang off its back while it hangs from a branch.
        body.addOrReplaceChild("right_hanging", CubeListBuilder.create()
                        .texOffs(24, 18).addBox(-0.5F, -4.0F, -6.5F, 1.0F, 5.0F, 14.0F),
                PartPose.offsetAndRotation(-4.0F, -4.4F, 0.0F, 0.0F, 0.0F, -0.12F));
        body.addOrReplaceChild("left_coat", CubeListBuilder.create()
                        .texOffs(85, 0).mirror().addBox(-0.5F, 0.0F, -7.5F, 1.0F, 9.0F, 15.0F),
                PartPose.offsetAndRotation(4.6F, -3.2F, 0.0F, 0.0F, 0.0F, -0.16F));
        body.addOrReplaceChild("left_over_coat", CubeListBuilder.create()
                        .texOffs(56, 15).mirror().addBox(-0.5F, 0.0F, -6.5F, 1.0F, 6.0F, 14.0F),
                PartPose.offsetAndRotation(3.4F, -5.2F, 0.0F, 0.0F, 0.0F, -0.42F));
        body.addOrReplaceChild("left_hanging", CubeListBuilder.create()
                        .texOffs(24, 18).mirror().addBox(-0.5F, -4.0F, -6.5F, 1.0F, 5.0F, 14.0F),
                PartPose.offsetAndRotation(4.0F, -4.4F, 0.0F, 0.0F, 0.0F, 0.12F));
        body.addOrReplaceChild("rump_coat", CubeListBuilder.create()
                        .texOffs(40, 17).addBox(-4.0F, 0.0F, -0.5F, 8.0F, 9.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -3.8F, 7.3F, 0.2F, 0.0F, 0.0F));
        // A sloth can turn its head most of the way round.
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(102, 24).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 4.0F),
                PartPose.offset(0.0F, 9.0F, -7.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(70, 0).addBox(-4.0F, -4.5F, -6.0F, 8.0F, 8.0F, 7.0F)
                        .texOffs(28, 0).addBox(-3.5F, -3.7F, -6.7F, 7.0F, 7.0F, 1.0F)
                        .texOffs(62, 0).addBox(-1.5F, -0.7F, -7.9F, 3.0F, 2.0F, 2.0F)
                        .texOffs(48, 35).addBox(-3.5F, -5.3F, -5.2F, 7.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, 0.0F, -2.5F));
        head.addOrReplaceChild("right_cheek", CubeListBuilder.create()
                        .texOffs(72, 15).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 8.0F, 5.0F),
                PartPose.offsetAndRotation(-3.8F, -3.6F, -4.6F, 0.0F, 0.0F, 0.1F));
        head.addOrReplaceChild("left_cheek", CubeListBuilder.create()
                        .texOffs(72, 15).mirror().addBox(-0.5F, 0.0F, 0.0F, 1.0F, 8.0F, 5.0F),
                PartPose.offsetAndRotation(3.8F, -3.6F, -4.6F, 0.0F, 0.0F, -0.1F));
        // Long arms and shorter legs, all ending in hooks of claws.
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(86, 24).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offsetAndRotation(-3.8F, 9.5F, -5.5F, -0.5F, 0.0F, 0.0F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition rightArmClaw1 = rightForearm.addOrReplaceChild("right_arm_claw1", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 7.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        rightArmClaw1.addOrReplaceChild("right_arm_claw1_tip", CubeListBuilder.create()
                        .texOffs(93, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition rightArmClaw2 = rightForearm.addOrReplaceChild("right_arm_claw2", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 7.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        rightArmClaw2.addOrReplaceChild("right_arm_claw2_tip", CubeListBuilder.create()
                        .texOffs(93, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition rightArmClaw3 = rightForearm.addOrReplaceChild("right_arm_claw3", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 7.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        rightArmClaw3.addOrReplaceChild("right_arm_claw3_tip", CubeListBuilder.create()
                        .texOffs(93, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(102, 0).addBox(-2.0F, -1.5F, -2.5F, 4.0F, 8.0F, 5.0F),
                PartPose.offsetAndRotation(-3.6F, 11.0F, 5.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(98, 34).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.0F, 0.2F, -0.3F, 0.0F, 0.0F));
        PartDefinition rightLegClaw1 = rightShin.addOrReplaceChild("right_leg_claw1", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 6.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        rightLegClaw1.addOrReplaceChild("right_leg_claw1_tip", CubeListBuilder.create()
                        .texOffs(93, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition rightLegClaw2 = rightShin.addOrReplaceChild("right_leg_claw2", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 6.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        rightLegClaw2.addOrReplaceChild("right_leg_claw2_tip", CubeListBuilder.create()
                        .texOffs(93, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition rightLegClaw3 = rightShin.addOrReplaceChild("right_leg_claw3", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 6.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        rightLegClaw3.addOrReplaceChild("right_leg_claw3_tip", CubeListBuilder.create()
                        .texOffs(93, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(86, 24).mirror().addBox(-2.0F, -1.5F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offsetAndRotation(3.8F, 9.5F, -5.5F, -0.5F, 0.0F, 0.0F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(0, 32).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition leftArmClaw1 = leftForearm.addOrReplaceChild("left_arm_claw1", CubeListBuilder.create()
                        .texOffs(72, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 7.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        leftArmClaw1.addOrReplaceChild("left_arm_claw1_tip", CubeListBuilder.create()
                        .texOffs(93, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition leftArmClaw2 = leftForearm.addOrReplaceChild("left_arm_claw2", CubeListBuilder.create()
                        .texOffs(72, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-0.0F, 7.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        leftArmClaw2.addOrReplaceChild("left_arm_claw2_tip", CubeListBuilder.create()
                        .texOffs(93, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition leftArmClaw3 = leftForearm.addOrReplaceChild("left_arm_claw3", CubeListBuilder.create()
                        .texOffs(72, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 7.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        leftArmClaw3.addOrReplaceChild("left_arm_claw3_tip", CubeListBuilder.create()
                        .texOffs(93, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(102, 0).mirror().addBox(-2.0F, -1.5F, -2.5F, 4.0F, 8.0F, 5.0F),
                PartPose.offsetAndRotation(3.6F, 11.0F, 5.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(98, 34).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 6.0F, 0.2F, -0.3F, 0.0F, 0.0F));
        PartDefinition leftLegClaw1 = leftShin.addOrReplaceChild("left_leg_claw1", CubeListBuilder.create()
                        .texOffs(72, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 6.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        leftLegClaw1.addOrReplaceChild("left_leg_claw1_tip", CubeListBuilder.create()
                        .texOffs(93, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition leftLegClaw2 = leftShin.addOrReplaceChild("left_leg_claw2", CubeListBuilder.create()
                        .texOffs(72, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-0.0F, 6.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        leftLegClaw2.addOrReplaceChild("left_leg_claw2_tip", CubeListBuilder.create()
                        .texOffs(93, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        PartDefinition leftLegClaw3 = leftShin.addOrReplaceChild("left_leg_claw3", CubeListBuilder.create()
                        .texOffs(72, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 6.6F, -1.0F, 0.15F, 0.0F, 0.0F));
        leftLegClaw3.addOrReplaceChild("left_leg_claw3_tip", CubeListBuilder.create()
                        .texOffs(93, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.7F, 0.1F, 0.75F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 9.6F, 7.5F, 0.9F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(SlothEntity sloth, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        boolean threeToed = sloth.getKind() == SlothEntity.Kind.THREE_TOED;
        show(threeToed, middleClaws);
        if (!threeToed) {
            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? 1.0F : -1.0F;
                outerClaws[i].x += 0.4F * side;
                innerClaws[i].x -= 0.4F * side;
            }
        }
        boolean upsideDown = sloth.isHanging();
        show(upsideDown, hanging);
        if (upsideDown) {
            hang(sloth, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        } else if (sloth.getVehicle() instanceof Player) {
            hug(0.0F, 0.0F);
            tip(-1.35F, 11.0F, 13.0F, 0.5F);
            head.yRot = Mth.sin(ageInTicks * 0.02F) * 0.7F;
        } else if (sloth.getState() == SlothEntity.State.CLIMBING || sloth.getState() == SlothEntity.State.LOWERING) {
            hug(ageInTicks * 0.12F, climbing(sloth));
            tip(-1.45F, 11.0F, 13.0F, 3.0F);
        } else {
            crawl(limbSwing, limbSwingAmount, netHeadYaw, headPitch);
        }
    }

    /** Upside down, all four feet hooked over the branch, its head turned right round to look at you. */
    private void hang(SlothEntity sloth, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.zRot = Mth.PI;
        root.y = 28.4F;
        head.zRot = Mth.PI;
        neck.xRot = 0.1F;
        head.xRot = -0.25F;
        if (sloth.isAsleep()) {
            // Its chin on its chest.
            neck.xRot = 0.75F;
            head.xRot = -0.55F;
        } else {
            head.yRot = Mth.clamp(netHeadYaw, -80.0F, 80.0F) * Mth.DEG_TO_RAD;
            neck.xRot -= headPitch * 0.4F * Mth.DEG_TO_RAD;
        }
        // It reaches along, one arm at a time.
        float amount = Math.min(1.0F, limbSwingAmount);
        for (int i = 0; i < 2; i++) {
            float swing = Mth.cos(limbSwing * 0.35F + i * Mth.PI) * amount;
            arms[i].xRot += swing * 0.45F;
            legs[i].xRot -= swing * 0.35F;
        }
        root.xRot = Mth.sin(ageInTicks * 0.025F + sloth.getId()) * 0.03F;
    }

    /** Arms and legs round something in front of its belly. */
    private void hug(float stride, float amount) {
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            float reach = Mth.sin(stride + i * Mth.PI) * amount;
            turn(arms[i], -0.25F - reach * 0.4F, -0.25F * side, -0.15F * side);
            turn(forearms[i], -0.35F, 0.0F, 0.25F * side);
            turn(legs[i], 0.35F + reach * 0.35F, -0.2F * side, -0.25F * side);
            turn(shins[i], -0.9F, 0.0F, 0.0F);
        }
        neck.xRot = 1.0F;
        head.xRot = 0.25F;
    }

    /** Flat out on its belly, hauling itself along by its claws. */
    private void crawl(float limbSwing, float limbSwingAmount, float netHeadYaw, float headPitch) {
        body.y += 6.0F;
        neck.y += 6.0F;
        neck.xRot = -0.2F;
        tail.y += 6.0F;
        look(head, netHeadYaw, headPitch);
        float amount = Math.min(1.0F, limbSwingAmount);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            float swing = Mth.cos(limbSwing * 0.5F + i * Mth.PI) * amount;
            arms[i].y += 7.0F;
            turn(arms[i], -1.25F, (-0.5F + swing * 0.5F) * side, 0.0F);
            turn(forearms[i], 0.1F, 0.0F, 0.0F);
            legs[i].y += 6.0F;
            legs[i].x += 0.5F * side;
            turn(legs[i], 1.0F, (-0.7F - swing * 0.35F) * side, 0.0F);
            turn(shins[i], -0.9F, 0.0F, 0.0F);
        }
    }
}
