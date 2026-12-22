package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.jungle.MonkeyEntity;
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
 * A monkey, one body for four kinds: a spider monkey's limbs are longer, a howler has a beard and a barrel of a chest. It goes on all
 * fours with its tail curled up behind, or on three with a fruit in its fourth hand; sits to eat, howl, sleep, or because it's been told
 * to; and goes up a trunk hand over hand. Its renderer draws each kind at its {@link MonkeyEntity.Kind#scale() size}. Texture 128x64.
 */
public class MonkeyModel extends PartsModel<MonkeyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("monkey"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart beard;
    private final ModelPart[] arms;
    private final ModelPart[] forearms;
    private final ModelPart[] legs;
    private final ModelPart[] shins;
    private final ModelPart[] feet;
    private final ModelPart[] tail = new ModelPart[6];

    public MonkeyModel(ModelPart root) {
        super(root);
        body = find("body");
        head = find("head");
        beard = find("beard");
        arms = pair("arm");
        forearms = pair("forearm");
        legs = pair("leg");
        shins = pair("shin");
        feet = pair("foot");
        for (int i = 0; i < tail.length; i++) {
            tail[i] = find("tail" + (i + 1));
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The trunk: chest, belly and hips.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.5F, -8.0F, 8.0F, 8.0F, 7.0F)
                        .texOffs(86, 0).addBox(-3.5F, -4.0F, -1.0F, 7.0F, 7.0F, 6.0F)
                        .texOffs(60, 0).addBox(-4.0F, -4.2F, 4.0F, 8.0F, 8.0F, 5.0F),
                PartPose.offset(0.0F, 11.0F, 0.0F));
        // The long tail, curling over at its end.
        PartDefinition tail1 = body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(99, 18).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -2.6F, 8.4F, 0.75F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(73, 20).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.7F, 0.35F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(87, 20).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.7F, -0.35F, 0.0F, 0.0F));
        PartDefinition tail4 = tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(19, 22).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.7F, -0.75F, 0.0F, 0.0F));
        PartDefinition tail5 = tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                        .texOffs(53, 22).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.7F, -0.95F, 0.0F, 0.0F));
        tail5.addOrReplaceChild("tail6", CubeListBuilder.create()
                        .texOffs(108, 23).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.7F, -1.0F, 0.0F, 0.0F));
        // The head: its bare muzzle, heavy brow, round ears, the fur on its crown and cheeks, and a howler's beard.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-4.0F, -6.5F, -5.5F, 8.0F, 8.0F, 7.0F)
                        .texOffs(23, 0).addBox(-2.5F, -1.4F, -7.3F, 5.0F, 3.0F, 2.0F)
                        .texOffs(62, 22).addBox(-3.5F, -4.9F, -6.0F, 7.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F))
                        .texOffs(78, 13).addBox(-3.5F, -7.4F, -4.6F, 7.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, 7.0F, -8.5F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-4.0F, -3.2F, -1.5F, 0.0F, 0.5F, 0.0F));
        head.addOrReplaceChild("right_cheek", CubeListBuilder.create()
                        .texOffs(40, 15).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(-3.6F, -4.5F, -4.6F, 0.0F, 0.3F, 0.08F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(0, 0).mirror().addBox(0.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(4.0F, -3.2F, -1.5F, 0.0F, -0.5F, 0.0F));
        head.addOrReplaceChild("left_cheek", CubeListBuilder.create()
                        .texOffs(40, 15).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(3.6F, -4.5F, -4.6F, 0.0F, -0.3F, -0.08F));
        head.addOrReplaceChild("beard", CubeListBuilder.create()
                        .texOffs(56, 13).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 5.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.4F, -4.4F, 0.12F, 0.0F, 0.0F));
        // Long arms and legs, jointed at the elbow and the knee, with grasping hands and feet.
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(109, 12).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(-3.7F, 9.5F, -5.5F, 0.08F, 0.0F, 0.0F));
        rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F))
                        .texOffs(44, 20).addBox(-1.5F, 6.0F, -3.0F, 3.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.16F, 0.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 8.0F, 4.0F),
                PartPose.offsetAndRotation(-3.3F, 11.0F, 6.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(12, 15).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, 5.7F, 0.4F, 0.62F, 0.0F, 0.0F));
        rightShin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(24, 15).addBox(-1.5F, 0.0F, -4.0F, 3.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 5.4F, 0.2F, -0.27F, 0.0F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(109, 12).mirror().addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(3.7F, 9.5F, -5.5F, 0.08F, 0.0F, 0.0F));
        leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(0, 15).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F))
                        .texOffs(44, 20).addBox(-1.5F, 6.0F, -3.0F, 3.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.16F, 0.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(112, 0).mirror().addBox(-1.5F, -1.5F, -2.0F, 3.0F, 8.0F, 4.0F),
                PartPose.offsetAndRotation(3.3F, 11.0F, 6.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(12, 15).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, 5.7F, 0.4F, 0.62F, 0.0F, 0.0F));
        leftShin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(24, 15).mirror().addBox(-1.5F, 0.0F, -4.0F, 3.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 5.4F, 0.2F, -0.27F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(MonkeyEntity monkey, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        MonkeyEntity.Kind kind = monkey.getKind();
        float limb = switch (kind) {
            case SPIDER -> 1.22F;
            case HOWLER -> 0.95F;
            default -> 1.0F;
        };
        beard.visible = kind == MonkeyEntity.Kind.HOWLER;
        if (kind == MonkeyEntity.Kind.HOWLER) {
            body.xScale = 1.12F;
            body.yScale = 1.08F;
        }
        for (int i = 0; i < 2; i++) {
            arms[i].yScale = limb;
            legs[i].yScale = limb;
        }
        if (monkey.isPassenger()) {
            cling();
            look(head, netHeadYaw, headPitch);
            return;
        }
        if (monkey.isClimbing()) {
            climb(monkey, ageInTicks);
            return;
        }
        if (monkey.isInSittingPose() || monkey.isEating() || monkey.isHowling() || monkey.isAsleep()) {
            sit(monkey, ageInTicks, netHeadYaw, headPitch);
            return;
        }
        // Its body as high as its limbs are long.
        float lift = (limb - 1.0F) * -13.0F;
        body.y += lift;
        head.y += lift;
        look(head, netHeadYaw, headPitch);
        float amount = Math.min(1.0F, limbSwingAmount);
        float stride = limbSwing * 0.75F;
        for (int i = 0; i < 2; i++) {
            float swing = Mth.cos(stride + i * Mth.PI) * amount;
            arms[i].y += lift;
            legs[i].y += lift;
            arms[i].xRot += swing * 0.95F;
            forearms[i].xRot -= Math.max(0.0F, -swing) * 0.6F;
            legs[i].xRot -= swing * 0.85F;
            shins[i].xRot += Math.max(0.0F, swing) * 0.7F;
        }
        body.xRot = Mth.sin(stride * 2.0F) * 0.06F * amount;
        if (!monkey.getCarried().isEmpty()) {
            // One hand full: it goes on three.
            turn(arms[0], -1.25F + Mth.sin(stride) * 0.1F * amount, -0.2F, 0.1F);
            turn(forearms[0], -0.7F, 0.0F, 0.0F);
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot = Mth.sin(ageInTicks * 0.07F - i * 0.6F) * 0.09F;
            tail[i].xRot += Mth.sin(ageInTicks * 0.05F - i * 0.5F) * 0.04F;
        }
    }

    /** Sat up on its haunches with its tail round it: to eat out of its hand, howl at the sky, or nod off. */
    private void sit(MonkeyEntity monkey, float ageInTicks, float netHeadYaw, float headPitch) {
        at(body, 0.0F, 14.5F, 1.0F);
        body.xRot = -1.05F;
        at(head, 0.0F, 5.6F, -2.9F);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            at(arms[i], 3.7F * side, 8.6F, -1.2F);
            turn(arms[i], -0.6F, 0.0F, -0.1F * side);
            turn(forearms[i], -0.35F, 0.0F, 0.0F);
            at(legs[i], 3.6F * side, 19.5F, 2.5F);
            turn(legs[i], -1.95F, -0.35F * side, 0.0F);
            turn(shins[i], 1.75F, 0.0F, 0.0F);
            turn(feet[i], 0.2F, 0.0F, 0.0F);
        }
        turn(tail[0], 0.95F, 0.0F, 0.0F);
        turn(tail[1], -0.1F, 0.5F, 0.0F);
        for (int i = 2; i < tail.length; i++) {
            turn(tail[i], 0.05F, 0.6F, 0.0F);
        }
        if (monkey.isHowling()) {
            head.xRot = -0.95F + Mth.sin(ageInTicks * 1.7F) * 0.04F;
            head.z += 0.8F;
            body.xScale *= 1.0F + Mth.sin(ageInTicks * 0.9F) * 0.03F;
            return;
        }
        if (monkey.isAsleep()) {
            head.xRot = 0.65F + Mth.sin(ageInTicks * 0.06F) * 0.04F;
            return;
        }
        look(head, netHeadYaw, headPitch);
        if (!monkey.getCarried().isEmpty()) {
            // Its hand up to its mouth.
            turn(arms[0], -0.75F, -0.15F, 0.1F);
            turn(forearms[0], -1.5F, 0.0F, -0.3F);
            if (monkey.isEating()) {
                forearms[0].xRot += Mth.sin(ageInTicks * 0.45F) * 0.14F;
                head.xRot += 0.12F + Mth.sin(ageInTicks * 0.9F) * 0.06F;
            }
        }
    }

    /** Up a trunk, hand over hand, looking about over its shoulder when it stops. */
    private void climb(MonkeyEntity monkey, float ageInTicks) {
        tip(-1.35F, 11.0F, 12.0F, 2.5F);
        float going = climbing(monkey);
        float reach = Mth.sin(ageInTicks * 0.9F) * going;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            turn(arms[i], -0.65F + reach * 0.35F * side, 0.0F, -0.1F * side);
            turn(forearms[i], -0.35F - reach * 0.3F * side, 0.0F, 0.0F);
            turn(legs[i], -0.3F - reach * 0.35F * side, -0.3F * side, 0.0F);
            turn(shins[i], 0.8F, 0.0F, 0.0F);
        }
        head.xRot = 0.9F;
        head.yRot = (1.0F - going) * Mth.sin(ageInTicks * 0.04F) * 0.9F;
        turn(tail[0], 0.2F, 0.0F, 0.0F);
        turn(tail[1], -0.2F, 0.0F, 0.0F);
        if (monkey.isAsleep()) {
            head.yRot = 0.0F;
        } else if (monkey.isEating()) {
            turn(arms[0], -1.0F, 0.3F, 0.2F);
            turn(forearms[0], -1.4F + Mth.sin(ageInTicks * 0.45F) * 0.14F, 0.0F, -0.4F);
            head.yRot = 0.0F;
        }
    }

    /** A baby on its mother's back, flat out and holding on. */
    private void cling() {
        body.y += 5.0F;
        head.y += 5.0F;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            arms[i].y += 5.0F;
            legs[i].y += 5.0F;
            turn(arms[i], -0.5F, 0.0F, -0.55F * side);
            turn(legs[i], 0.3F, 0.0F, -0.55F * side);
        }
    }

    /** To its right hand, as posed. */
    public void translateToHand(PoseStack pose) {
        root.translateAndRotate(pose);
        arms[0].translateAndRotate(pose);
        forearms[0].translateAndRotate(pose);
        pose.translate(0.0F, 8.0F / 16.0F, -1.5F / 16.0F);
    }
}
