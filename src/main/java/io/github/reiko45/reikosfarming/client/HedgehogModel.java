package io.github.reiko45.reikosfarming.client;


import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.hedgehog.HedgehogEntity;
import net.minecraft.client.model.HierarchicalModel;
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
 * A hedgehog: a low, round body under row upon row of banded spines that stand out from it, a pointed face with a long snout
 * and a shiny black nose, little round ears, and short legs mostly hidden under the spines. It trundles along with its body
 * rocking, puts its nose down to snuffle, and rolls up into a ball: once its face and feet are tucked away, all that's left
 * to see is a round bundle of spines, a part of its own. Texture 256x80, drawn twice as fine as usual.
 */
public class HedgehogModel extends HierarchicalModel<HedgehogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("hedgehog"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart ball;
    private final ModelPart head;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public HedgehogModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.ball = root.getChild("ball");
        this.head = body.getChild("head");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -1.6F, -3.9F, 6.0F, 4.0F, 8.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(111, 0).addBox(-3.15F, 0.2F, -3.8F, 0.0F, 2.6F, 7.6F, SIDE_FACE)
                        .texOffs(0, 12).addBox(3.15F, 0.2F, -3.8F, 0.0F, 2.6F, 7.6F, SIDE_FACE)
                        .texOffs(16, 12).addBox(-3.25F, -2.95F, -3.3F, 6.5F, 3.5F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.1F))
                        .texOffs(55, 23).addBox(-2.5F, -2.65F, -4.25F, 5.0F, 2.5F, 1.5F, new CubeDeformation(-0.1F, -0.05F, -0.05F))
                        .texOffs(5, 23).addBox(-2.5F, -2.55F, 3.0F, 5.0F, 3.5F, 1.5F, new CubeDeformation(0.0F, -0.15F, -0.2F))
                        .texOffs(100, 12).addBox(-2.5F, -3.6F, -2.55F, 5.0F, 1.0F, 5.5F, new CubeDeformation(0.0F, -0.1F, -0.15F)),
                PartPose.offset(0.0F, 20.5F, 0.5F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(85, 12).addBox(-2.0F, -2.05F, -2.95F, 4.0F, 4.0F, 3.5F, new CubeDeformation(-0.1F, -0.15F, -0.15F))
                        .texOffs(28, 23).addBox(-2.25F, -0.95F, -1.7F, 4.5F, 2.5F, 2.0F, new CubeDeformation(0.0F, -0.05F, 0.0F))
                        .texOffs(68, 23).addBox(-1.25F, -0.4F, -4.3F, 2.5F, 2.0F, 2.0F, new CubeDeformation(-0.05F, 0.0F, -0.2F))
                        .texOffs(112, 23).addBox(-0.75F, 0.0F, -5.25F, 1.5F, 1.5F, 1.5F, new CubeDeformation(0.0F, -0.1F, -0.05F))
                        .texOffs(63, 20).addBox(-0.5F, -0.125F, -5.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.025F, -0.1F))
                        .texOffs(120, 32).addBox(-0.75F, 1.25F, -4.9F, 1.5F, 0.5F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, 0.5F, -4.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 35).addBox(-0.75F, -1.0F, -0.5F, 1.5F, 1.5F, 1.0F, new CubeDeformation(-0.15F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.6F * out, -1.6F, -1.0F, 0.0F, -0.25F * out, 0.35F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(41, 23).addBox(left ? -0.7F : -0.8F, -0.85F, -1.0F, 1.5F, 2.5F, 2.0F, new CubeDeformation(0.0F, -0.05F, -0.2F))
                            .texOffs(40, 35).addBox(-0.75F, 1.5F, -1.3F, 1.5F, 0.5F, 2.0F, new CubeDeformation(-0.05F, 0.0F, -0.1F))
                            .texOffs(71, 11).addBox(left ? 0.275F : -0.775F, 1.6F, -1.55F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(73, 11).addBox(left ? -0.075F : -0.425F, 1.6F, -1.55F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(75, 11).addBox(left ? -0.425F : -0.075F, 1.6F, -1.55F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(77, 11).addBox(left ? -0.775F : 0.275F, 1.6F, -1.55F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F)),
                    PartPose.offset(2.0F * out, 1.5F, 2.5F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 23).addBox(left ? -0.7F : -0.8F, -0.85F, -1.0F, 1.5F, 2.5F, 2.0F, new CubeDeformation(0.0F, -0.05F, -0.2F))
                            .texOffs(47, 35).addBox(-0.75F, 1.5F, -1.3F, 1.5F, 0.5F, 2.0F, new CubeDeformation(-0.05F, 0.0F, -0.1F))
                            .texOffs(79, 11).addBox(left ? 0.275F : -0.775F, 1.6F, -1.55F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(81, 11).addBox(left ? -0.075F : -0.425F, 1.6F, -1.55F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(83, 11).addBox(left ? -0.425F : -0.075F, 1.6F, -1.55F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(85, 11).addBox(left ? -0.775F : 0.275F, 1.6F, -1.55F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F)),
                    PartPose.offset(2.0F * out, 1.5F, -2.5F));
        }
        body.addOrReplaceChild("spines_0", CubeListBuilder.create()
                        .texOffs(95, 29).addBox(-2.3F, -2.4F, 0.0F, 4.6F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -2.2F, -4.0F, -0.35F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_1", CubeListBuilder.create()
                        .texOffs(71, 29).addBox(-3.0F, -2.4F, 0.0F, 6.0F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -2.6F, -3.0F, -0.6F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_2", CubeListBuilder.create()
                        .texOffs(15, 29).addBox(-3.3F, -2.4F, 0.0F, 6.6F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.0F, -2.0F, -0.75F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_3", CubeListBuilder.create()
                        .texOffs(29, 29).addBox(-3.5F, -2.4F, 0.0F, 7.0F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, -1.0F, -0.85F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_4", CubeListBuilder.create()
                        .texOffs(0, 29).addBox(-3.6F, -2.4F, 0.0F, 7.2F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.3F, 0.0F, -0.95F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_5", CubeListBuilder.create()
                        .texOffs(43, 29).addBox(-3.5F, -2.4F, 0.0F, 7.0F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 1.0F, -1.05F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_6", CubeListBuilder.create()
                        .texOffs(57, 29).addBox(-3.3F, -2.4F, 0.0F, 6.6F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.0F, 2.0F, -1.15F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_7", CubeListBuilder.create()
                        .texOffs(83, 29).addBox(-2.9F, -2.4F, 0.0F, 5.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -2.5F, 3.0F, -1.3F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_8", CubeListBuilder.create()
                        .texOffs(105, 29).addBox(-2.5F, -2.4F, 0.0F, 5.0F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -1.8F, 3.8F, -1.5F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_9", CubeListBuilder.create()
                        .texOffs(115, 29).addBox(-2.5F, -2.4F, 0.0F, 5.0F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -0.7F, 4.1F, -1.7F, 0.0F, 0.0F));
        body.addOrReplaceChild("spines_10", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-2.5F, -2.4F, 0.0F, 5.0F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, 0.3F, 4.1F, -1.9F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "flank_0", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 23).addBox(left ? 0.0F : -2.2F, -2.4F, 0.0F, 2.2F, 2.8F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.0F * out, 0.0F, -3.6F, 0.0F, -0.45F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "flank_1", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 23).addBox(left ? 0.0F : -2.2F, -2.9F, 0.0F, 2.2F, 3.5F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.6F * out, 0.0F, -2.4F, 0.0F, -0.6F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "flank_2", CubeListBuilder.create().mirror(left)
                            .texOffs(77, 23).addBox(left ? 0.0F : -2.2F, -3.0F, 0.0F, 2.2F, 3.7F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.9F * out, 0.0F, -1.2F, 0.0F, -0.7F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "flank_3", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 23).addBox(left ? 0.0F : -2.2F, -3.1F, 0.0F, 2.2F, 3.8F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(3.0F * out, 0.0F, 0.0F, 0.0F, -0.8F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "flank_4", CubeListBuilder.create().mirror(left)
                            .texOffs(87, 23).addBox(left ? 0.0F : -2.2F, -3.0F, 0.0F, 2.2F, 3.7F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.9F * out, 0.0F, 1.2F, 0.0F, -0.95F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "flank_5", CubeListBuilder.create().mirror(left)
                            .texOffs(97, 23).addBox(left ? 0.0F : -2.2F, -2.8F, 0.0F, 2.2F, 3.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.6F * out, 0.0F, 2.4F, 0.0F, -1.1F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "flank_6", CubeListBuilder.create().mirror(left)
                            .texOffs(123, 23).addBox(left ? 0.0F : -2.2F, -2.4F, 0.0F, 2.2F, 2.8F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.0F * out, 0.0F, 3.5F, 0.0F, -1.3F * out, 0.0F));
        }
        PartDefinition ball = parts.addOrReplaceChild("ball", CubeListBuilder.create()
                        .texOffs(43, 12).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.05F))
                        .texOffs(94, 0).addBox(-2.25F, -3.5F, -2.0F, 4.5F, 7.0F, 4.0F, new CubeDeformation(-0.15F, 0.0F, 0.0F))
                        .texOffs(71, 0).addBox(-2.25F, -2.0F, -3.5F, 4.5F, 4.0F, 7.0F, new CubeDeformation(-0.1F, 0.05F, 0.05F))
                        .texOffs(63, 12).addBox(-3.5F, -2.0F, -2.0F, 7.0F, 4.0F, 4.0F, new CubeDeformation(-0.0F, 0.1F, 0.1F))
                        .texOffs(50, 0).addBox(-2.5F, -3.0F, -2.75F, 5.0F, 6.0F, 5.5F, new CubeDeformation(-0.05F, 0.05F, -0.1F))
                        .texOffs(28, 0).addBox(-2.5F, -2.75F, -3.0F, 5.0F, 5.5F, 6.0F, new CubeDeformation(0.15F, 0.1F, 0.25F)),
                PartPose.offset(0.0F, 20.0F, 0.5F));
        PartDefinition ring0 = ball.addOrReplaceChild("ring_0", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        ring0.addOrReplaceChild("ring_spines_0", CubeListBuilder.create()
                        .texOffs(10, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring1 = ball.addOrReplaceChild("ring_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.4189F, 0.0F, 0.0F));
        ring1.addOrReplaceChild("ring_spines_1", CubeListBuilder.create()
                        .texOffs(20, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring2 = ball.addOrReplaceChild("ring_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.8378F, 0.0F, 0.0F));
        ring2.addOrReplaceChild("ring_spines_2", CubeListBuilder.create()
                        .texOffs(30, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring3 = ball.addOrReplaceChild("ring_3", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.2566F, 0.0F, 0.0F));
        ring3.addOrReplaceChild("ring_spines_3", CubeListBuilder.create()
                        .texOffs(40, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring4 = ball.addOrReplaceChild("ring_4", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.6755F, 0.0F, 0.0F));
        ring4.addOrReplaceChild("ring_spines_4", CubeListBuilder.create()
                        .texOffs(50, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring5 = ball.addOrReplaceChild("ring_5", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.0944F, 0.0F, 0.0F));
        ring5.addOrReplaceChild("ring_spines_5", CubeListBuilder.create()
                        .texOffs(60, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring6 = ball.addOrReplaceChild("ring_6", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.5133F, 0.0F, 0.0F));
        ring6.addOrReplaceChild("ring_spines_6", CubeListBuilder.create()
                        .texOffs(70, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring7 = ball.addOrReplaceChild("ring_7", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.9322F, 0.0F, 0.0F));
        ring7.addOrReplaceChild("ring_spines_7", CubeListBuilder.create()
                        .texOffs(80, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring8 = ball.addOrReplaceChild("ring_8", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 3.351F, 0.0F, 0.0F));
        ring8.addOrReplaceChild("ring_spines_8", CubeListBuilder.create()
                        .texOffs(90, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring9 = ball.addOrReplaceChild("ring_9", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 3.7699F, 0.0F, 0.0F));
        ring9.addOrReplaceChild("ring_spines_9", CubeListBuilder.create()
                        .texOffs(100, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring10 = ball.addOrReplaceChild("ring_10", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 4.1888F, 0.0F, 0.0F));
        ring10.addOrReplaceChild("ring_spines_10", CubeListBuilder.create()
                        .texOffs(110, 32).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring11 = ball.addOrReplaceChild("ring_11", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 4.6077F, 0.0F, 0.0F));
        ring11.addOrReplaceChild("ring_spines_11", CubeListBuilder.create()
                        .texOffs(0, 35).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring12 = ball.addOrReplaceChild("ring_12", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 5.0265F, 0.0F, 0.0F));
        ring12.addOrReplaceChild("ring_spines_12", CubeListBuilder.create()
                        .texOffs(10, 35).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring13 = ball.addOrReplaceChild("ring_13", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 5.4454F, 0.0F, 0.0F));
        ring13.addOrReplaceChild("ring_spines_13", CubeListBuilder.create()
                        .texOffs(20, 35).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition ring14 = ball.addOrReplaceChild("ring_14", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 5.8643F, 0.0F, 0.0F));
        ring14.addOrReplaceChild("ring_spines_14", CubeListBuilder.create()
                        .texOffs(30, 35).addBox(-2.4F, -2.4F, 0.0F, 4.8F, 2.4F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition slope0 = ball.addOrReplaceChild(side + "slope_0", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.2F, 0.0F, 0.0F));
            slope0.addOrReplaceChild(side + "quill_0", CubeListBuilder.create().mirror(left)
                            .texOffs(59, 35).addBox(left ? -1.1F : -1.3F, -2.2F, 0.0F, 2.4F, 2.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, -2.5F, 0.0F, -0.75F, 0.0F, 0.785F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition slope1 = ball.addOrReplaceChild(side + "slope_1", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.8981F, 0.0F, 0.0F));
            slope1.addOrReplaceChild(side + "quill_1", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 35).addBox(left ? -1.1F : -1.3F, -2.2F, 0.0F, 2.4F, 2.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, -2.5F, 0.0F, -0.75F, 0.0F, 0.785F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition slope2 = ball.addOrReplaceChild(side + "slope_2", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.5963F, 0.0F, 0.0F));
            slope2.addOrReplaceChild(side + "quill_2", CubeListBuilder.create().mirror(left)
                            .texOffs(69, 35).addBox(left ? -1.1F : -1.3F, -2.2F, 0.0F, 2.4F, 2.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, -2.5F, 0.0F, -0.75F, 0.0F, 0.785F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition slope3 = ball.addOrReplaceChild(side + "slope_3", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.2944F, 0.0F, 0.0F));
            slope3.addOrReplaceChild(side + "quill_3", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 35).addBox(left ? -1.1F : -1.3F, -2.2F, 0.0F, 2.4F, 2.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, -2.5F, 0.0F, -0.75F, 0.0F, 0.785F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition slope4 = ball.addOrReplaceChild(side + "slope_4", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.9925F, 0.0F, 0.0F));
            slope4.addOrReplaceChild(side + "quill_4", CubeListBuilder.create().mirror(left)
                            .texOffs(79, 35).addBox(left ? -1.1F : -1.3F, -2.2F, 0.0F, 2.4F, 2.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, -2.5F, 0.0F, -0.75F, 0.0F, 0.785F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition slope5 = ball.addOrReplaceChild(side + "slope_5", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 3.6907F, 0.0F, 0.0F));
            slope5.addOrReplaceChild(side + "quill_5", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 35).addBox(left ? -1.1F : -1.3F, -2.2F, 0.0F, 2.4F, 2.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, -2.5F, 0.0F, -0.75F, 0.0F, 0.785F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition slope6 = ball.addOrReplaceChild(side + "slope_6", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 4.3888F, 0.0F, 0.0F));
            slope6.addOrReplaceChild(side + "quill_6", CubeListBuilder.create().mirror(left)
                            .texOffs(89, 35).addBox(left ? -1.1F : -1.3F, -2.2F, 0.0F, 2.4F, 2.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, -2.5F, 0.0F, -0.75F, 0.0F, 0.785F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition slope7 = ball.addOrReplaceChild(side + "slope_7", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 5.0869F, 0.0F, 0.0F));
            slope7.addOrReplaceChild(side + "quill_7", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 35).addBox(left ? -1.1F : -1.3F, -2.2F, 0.0F, 2.4F, 2.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, -2.5F, 0.0F, -0.75F, 0.0F, 0.785F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition slope8 = ball.addOrReplaceChild(side + "slope_8", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 5.7851F, 0.0F, 0.0F));
            slope8.addOrReplaceChild(side + "quill_8", CubeListBuilder.create().mirror(left)
                            .texOffs(99, 35).addBox(left ? -1.1F : -1.3F, -2.2F, 0.0F, 2.4F, 2.4F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, -2.5F, 0.0F, -0.75F, 0.0F, 0.785F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            ball.addOrReplaceChild(side + "cap_0", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 23).addBox(left ? 0.0F : -2.2F, -1.6F, 0.0F, 2.2F, 3.2F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(3.1F * out, 0.0F, -2.2F, 0.0F, -0.75F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            ball.addOrReplaceChild(side + "cap_1", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 23).addBox(left ? 0.0F : -2.2F, -2.4F, 0.0F, 2.2F, 4.8F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(3.1F * out, 0.0F, -1.25F, 0.0F, -0.75F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            ball.addOrReplaceChild(side + "cap_2", CubeListBuilder.create().mirror(left)
                            .texOffs(121, 12).addBox(left ? 0.0F : -2.2F, -2.8F, 0.0F, 2.2F, 5.6F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(3.1F * out, 0.0F, -0.3F, 0.0F, -0.75F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            ball.addOrReplaceChild(side + "cap_3", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 23).addBox(left ? 0.0F : -2.2F, -2.8F, 0.0F, 2.2F, 5.6F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(3.1F * out, 0.0F, 0.65F, 0.0F, -0.75F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            ball.addOrReplaceChild(side + "cap_4", CubeListBuilder.create().mirror(left)
                            .texOffs(23, 23).addBox(left ? 0.0F : -2.2F, -2.4F, 0.0F, 2.2F, 4.8F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(3.1F * out, 0.0F, 1.6F, 0.0F, -0.75F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            ball.addOrReplaceChild(side + "cap_5", CubeListBuilder.create().mirror(left)
                            .texOffs(107, 23).addBox(left ? 0.0F : -2.2F, -1.6F, 0.0F, 2.2F, 3.2F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(3.1F * out, 0.0F, 2.55F, 0.0F, -0.75F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 40);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(HedgehogEntity hedgehog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        float curl = hedgehog.getCurl(partialTick);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F * (1.0F - curl);
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.4F * (1.0F - curl);

        // A short-legged trundle, the round body rocking from side to side.
        float stride = limbSwing * 1.8F;
        float swing = 1.2F * Math.min(1.0F, limbSwingAmount) * (1.0F - curl);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        body.zRot = Mth.sin(stride) * 0.06F * Math.min(1.0F, limbSwingAmount) * (1.0F - curl);

        float snuffle = hedgehog.getSnuffle(partialTick);
        if (snuffle > 0.0F) {
            // Nose down in the grass, twitching from side to side.
            head.xRot = 0.45F * snuffle;
            head.yRot += Mth.sin(ageInTicks * 2.4F) * 0.12F * snuffle;
            head.y += 0.4F * snuffle;
        } else if (curl < 0.5F) {
            // The nose never quite stops: a little twitch now and then.
            head.xRot += Mth.sin(ageInTicks * 1.7F) * 0.03F;
        }

        if (curl > 0.0F) {
            // Rolled up: the face tucked down and in, the feet drawn up, the spines pulled round into a ball.
            head.xRot += 1.3F * curl;
            head.z += 2.4F * curl;
            head.y += 0.8F * curl;
            body.xRot = 0.2F * curl;
            body.xScale = 1.0F + 0.06F * curl;
            body.yScale = 1.0F + 0.32F * curl;
            body.zScale = 1.0F - 0.22F * curl;
            body.y += 0.4F * curl;
            boolean feet = curl < 0.5F;
            rightHindLeg.visible = feet;
            leftHindLeg.visible = feet;
            rightFrontLeg.visible = feet;
            leftFrontLeg.visible = feet;
            head.visible = curl < 0.95F;
        }
        // Rolled right up, it's a ball of spines and nothing else.
        ball.visible = curl >= 0.95F;
        body.visible = !ball.visible;

        if (young) {
            // A hoglet: a bigger head on a little body, its spines still soft.
            head.xScale = 1.2F;
            head.yScale = 1.2F;
            head.zScale = 1.2F;
        }
    }
}
