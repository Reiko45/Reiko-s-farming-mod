package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crawly.ScorpionEntity;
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
 * A scorpion: a plated back, eight thin legs, a pair of claws (great blunt ones on an emperor, long slim ones on the others) and a tail of
 * five rings that curls up over it to the sting. Up go claws and tail at someone who's too close, and over the top goes the sting. A mother
 * has her young on her back. Texture 128x64.
 */
public class ScorpionModel extends HierarchicalModel<ScorpionEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("scorpion"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.5F;

    /** Its legs from the front to the back, first the right ones and then the left: hip, thigh, shin and foot. */
    private final ModelPart[][] legs = new ModelPart[8][4];
    private final ModelPart[] tail = new ModelPart[5];
    private final ModelPart[] young = new ModelPart[ScorpionEntity.MOST_YOUNG];
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart rightForearm;
    private final ModelPart rightClaw;
    private final ModelPart rightFatHand;
    private final ModelPart rightFatThumb;
    private final ModelPart rightSlimHand;
    private final ModelPart rightSlimThumb;
    private final ModelPart leftArm;
    private final ModelPart leftForearm;
    private final ModelPart leftClaw;
    private final ModelPart leftFatHand;
    private final ModelPart leftFatThumb;
    private final ModelPart leftSlimHand;
    private final ModelPart leftSlimThumb;
    private final ModelPart back;
    private final ModelPart sting;

    public ScorpionModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightArm = head.getChild("right_arm");
        this.rightForearm = rightArm.getChild("right_forearm");
        this.rightClaw = rightForearm.getChild("right_claw");
        this.rightFatHand = rightClaw.getChild("right_fat_hand");
        this.rightFatThumb = rightFatHand.getChild("right_fat_thumb");
        this.rightSlimHand = rightClaw.getChild("right_slim_hand");
        this.rightSlimThumb = rightSlimHand.getChild("right_slim_thumb");
        this.leftArm = head.getChild("left_arm");
        this.leftForearm = leftArm.getChild("left_forearm");
        this.leftClaw = leftForearm.getChild("left_claw");
        this.leftFatHand = leftClaw.getChild("left_fat_hand");
        this.leftFatThumb = leftFatHand.getChild("left_fat_thumb");
        this.leftSlimHand = leftClaw.getChild("left_slim_hand");
        this.leftSlimThumb = leftSlimHand.getChild("left_slim_thumb");
        this.back = body.getChild("back");
        this.sting = back.getChild("tail_1").getChild("tail_2").getChild("tail_3").getChild("tail_4").getChild("tail_5").getChild("sting");
        for (int i = 0; i < legs.length; i++) {
            String side = i < 4 ? "right_" : "left_";
            int leg = i % 4 + 1;
            legs[i][0] = head.getChild(side + "leg_" + leg);
            legs[i][1] = legs[i][0].getChild(side + "thigh_" + leg);
            legs[i][2] = legs[i][1].getChild(side + "shin_" + leg);
            legs[i][3] = legs[i][2].getChild(side + "foot_" + leg);
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i] = (i == 0 ? back : tail[i - 1]).getChild("tail_" + (i + 1));
        }
        for (int i = 0; i < young.length; i++) {
            young[i] = back.getChild("baby_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 20.95F, -1.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(22, 0).addBox(-3.5F, -1.7F, -4.8F, 7.0F, 3.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(38, 17).addBox(-3.0F, -2.1F, -4.0F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F))
                        .texOffs(20, 29).addBox(-1.0F, -2.65F, -2.6F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "jaw", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 24).addBox(-1.0F, -0.95F, -2.3F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.15F, -0.4F)),
                    PartPose.offsetAndRotation(0.95F * out, 0.0F, -4.4F, 0.1F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Combs under it that it tastes the ground with.
            head.addOrReplaceChild(side + "comb", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 29).addBox(left ? -0.4F : -2.6F, -0.5F, -0.9F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(1.2F * out, 1.35F, 1.0F, 0.0F, -0.5F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = head.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 17).addBox(-1.0F, -1.0F, -3.6F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(2.0F * out, 0.0F, -4.0F, 0.0F, -0.85F * out, 0.0F));
            PartDefinition forearm = arm.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 0).addBox(-1.5F, -1.5F, -4.35F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.45F, -0.45F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -3.3F, 0.0F, 0.55F * out, 0.0F));
            PartDefinition claw = forearm.addOrReplaceChild(side + "claw", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -3.8F, 0.0F, 0.62F * out, 0.0F));
            // An emperor's claws. The others have the slim ones: only one pair's ever drawn.
            PartDefinition fatHand = claw.addOrReplaceChild(side + "fat_hand", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 0).addBox(-2.5F, -2.0F, -5.4F, 5.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                            .texOffs(48, 0).addBox(-2.0F, -2.5F, -4.4F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                            .texOffs(112, 0).addBox(left ? 0.2F : -2.2F, -1.6F, -9.3F, 2.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            fatHand.addOrReplaceChild(side + "fat_thumb", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 10).addBox(-1.0F, -1.0F, -4.6F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                    PartPose.offset(-1.1F * out, 0.0F, -4.6F));
            PartDefinition slimHand = claw.addOrReplaceChild(side + "slim_hand", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 0).addBox(-1.5F, -1.5F, -4.6F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                            .texOffs(14, 17).addBox(left ? 0.05F : -1.05F, -1.0F, -9.05F, 1.0F, 2.0F, 5.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            slimHand.addOrReplaceChild(side + "slim_thumb", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 17).addBox(-0.5F, -1.0F, -4.8F, 1.0F, 2.0F, 5.0F, new CubeDeformation(-0.05F, -0.4F, 0.0F)),
                    PartPose.offset(-0.5F * out, 0.0F, -4.2F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg1 = head.addOrReplaceChild(side + "leg_1", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 24).addBox(left ? -0.75F : -1.25F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(2.2F * out, 0.4F, -2.8F, 0.0F, 0.72F * out, 0.0F));
            PartDefinition thigh1 = leg1.addOrReplaceChild(side + "thigh_1", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 24).addBox(left ? -0.6F : -4.4F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.41F, -0.25F, -0.4F)),
                    PartPose.offsetAndRotation(0.7F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.62F * out));
            PartDefinition shin1 = thigh1.addOrReplaceChild(side + "shin_1", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 29).addBox(left ? -0.195F : -3.805F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.005F, -0.45F, 0.0F)),
                    PartPose.offsetAndRotation(3.8F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.12F * out));
            shin1.addOrReplaceChild(side + "foot_1", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 29).addBox(left ? -0.25F : -3.75F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(3.705F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.42F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg2 = head.addOrReplaceChild(side + "leg_2", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 24).addBox(left ? -0.75F : -1.25F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.18F, -0.23F, -0.23F)),
                    PartPose.offsetAndRotation(2.5F * out, 0.4F, -1.4F, 0.0F, 0.2F * out, 0.0F));
            PartDefinition thigh2 = leg2.addOrReplaceChild(side + "thigh_2", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 24).addBox(left ? -0.4F : -4.6F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.19F, -0.25F, -0.4F)),
                    PartPose.offsetAndRotation(0.7F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.62F * out));
            PartDefinition shin2 = thigh2.addOrReplaceChild(side + "shin_2", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 24).addBox(left ? -0.505F : -4.495F, -1.0F, -0.5F, 5.0F, 2.0F, 1.0F, new CubeDeformation(-0.295F, -0.45F, 0.0F)),
                    PartPose.offsetAndRotation(4.2F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.12F * out));
            shin2.addOrReplaceChild(side + "foot_2", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 29).addBox(left ? -0.25F : -3.75F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(4.095F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.42F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg3 = head.addOrReplaceChild(side + "leg_3", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 24).addBox(left ? -0.75F : -1.25F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(2.6F * out, 0.4F, 0.0F, 0.0F, -0.35F * out, 0.0F));
            PartDefinition thigh3 = leg3.addOrReplaceChild(side + "thigh_3", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 24).addBox(left ? -0.7F : -5.3F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.47F, -0.25F, -0.4F)),
                    PartPose.offsetAndRotation(0.7F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.62F * out));
            PartDefinition shin3 = thigh3.addOrReplaceChild(side + "shin_3", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 24).addBox(left ? -0.315F : -4.685F, -1.0F, -0.5F, 5.0F, 2.0F, 1.0F, new CubeDeformation(-0.085F, -0.45F, 0.0F)),
                    PartPose.offsetAndRotation(4.6F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.12F * out));
            shin3.addOrReplaceChild(side + "foot_3", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 29).addBox(left ? -0.25F : -3.75F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(4.485F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.42F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg4 = head.addOrReplaceChild(side + "leg_4", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 24).addBox(left ? -0.75F : -1.25F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(2.5F * out, 0.4F, 1.4F, 0.0F, -0.82F * out, 0.0F));
            PartDefinition thigh4 = leg4.addOrReplaceChild(side + "thigh_4", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 24).addBox(left ? -0.4F : -5.6F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.25F, -0.4F)),
                    PartPose.offsetAndRotation(0.7F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.62F * out));
            PartDefinition shin4 = thigh4.addOrReplaceChild(side + "shin_4", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 24).addBox(left ? -0.53F : -5.47F, -1.0F, -0.5F, 6.0F, 2.0F, 1.0F, new CubeDeformation(-0.27F, -0.45F, 0.0F)),
                    PartPose.offsetAndRotation(5.2F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.12F * out));
            shin4.addOrReplaceChild(side + "foot_4", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 29).addBox(left ? -0.25F : -3.75F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(5.07F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.42F * out));
        }
        // Its back in five plates, with the tail on the end of it.
        PartDefinition back = body.addOrReplaceChild("back", CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-4.0F, -2.15F, -0.4F, 8.0F, 4.0F, 3.0F, new CubeDeformation(-0.295F, -0.345F, -0.295F))
                        .texOffs(22, 10).addBox(-4.0F, -2.15F, 1.65F, 8.0F, 4.0F, 3.0F, new CubeDeformation(0.035F, -0.315F, -0.315F))
                        .texOffs(44, 10).addBox(-4.0F, -2.1F, 3.75F, 8.0F, 4.0F, 3.0F, new CubeDeformation(-0.03F, -0.33F, -0.28F))
                        .texOffs(92, 17).addBox(-3.5F, -1.55F, 6.2F, 7.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, -0.05F, 0.0F))
                        .texOffs(110, 17).addBox(-2.5F, -1.5F, 7.8F, 5.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.8F));
        // The young that ride on her back: as many are drawn as she has.
        back.addOrReplaceChild("baby_0", CubeListBuilder.create()
                        .texOffs(70, 24).addBox(-1.0F, -0.5F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(124, 20).addBox(-1.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 20).addBox(0.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 17).addBox(-0.5F, -1.8F, 0.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 10).addBox(-0.5F, -2.05F, -0.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.25F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(-1.7F, -2.5F, 1.0F, 0.0F, 0.5F, 0.0F));
        back.addOrReplaceChild("baby_1", CubeListBuilder.create()
                        .texOffs(70, 24).addBox(-1.0F, -0.5F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(124, 20).addBox(-1.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 20).addBox(0.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 17).addBox(-0.5F, -1.8F, 0.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 10).addBox(-0.5F, -2.05F, -0.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.25F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(1.6F, -2.5F, 0.6F, 0.0F, -0.7F, 0.0F));
        back.addOrReplaceChild("baby_2", CubeListBuilder.create()
                        .texOffs(70, 24).addBox(-1.0F, -0.5F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(124, 20).addBox(-1.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 20).addBox(0.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 17).addBox(-0.5F, -1.8F, 0.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 10).addBox(-0.5F, -2.05F, -0.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.25F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(0.1F, -2.7F, 3.0F, 0.0F, 0.1F, 0.0F));
        back.addOrReplaceChild("baby_3", CubeListBuilder.create()
                        .texOffs(70, 24).addBox(-1.0F, -0.5F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(124, 20).addBox(-1.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 20).addBox(0.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 17).addBox(-0.5F, -1.8F, 0.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 10).addBox(-0.5F, -2.05F, -0.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.25F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(-1.9F, -2.5F, 4.8F, 0.0F, 2.6F, 0.0F));
        back.addOrReplaceChild("baby_4", CubeListBuilder.create()
                        .texOffs(70, 24).addBox(-1.0F, -0.5F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(124, 20).addBox(-1.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 20).addBox(0.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 17).addBox(-0.5F, -1.8F, 0.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 10).addBox(-0.5F, -2.05F, -0.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.25F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(1.9F, -2.5F, 4.4F, 0.0F, -1.9F, 0.0F));
        back.addOrReplaceChild("baby_5", CubeListBuilder.create()
                        .texOffs(70, 24).addBox(-1.0F, -0.5F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(124, 20).addBox(-1.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.165F, -0.165F, 0.035F))
                        .texOffs(124, 20).addBox(0.5F, -0.6F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(124, 17).addBox(-0.5F, -1.8F, 0.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 10).addBox(-0.5F, -2.05F, -0.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.25F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(0.2F, -2.6F, 6.6F, 0.0F, 0.4F, 0.0F));
        // Five rings and the sting, each on the end of the last.
        PartDefinition tail1 = back.addOrReplaceChild("tail_1", CubeListBuilder.create()
                        .texOffs(72, 17).addBox(-1.5F, -1.5F, -0.05F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -0.1F, 9.9F, 0.42F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail_2", CubeListBuilder.create()
                        .texOffs(80, 10).addBox(-1.5F, -1.5F, -0.45F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.15F, -0.25F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.7F, 0.55F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail_3", CubeListBuilder.create()
                        .texOffs(94, 10).addBox(-1.5F, -1.5F, -0.3F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.9F, 0.62F, 0.0F, 0.0F));
        PartDefinition tail4 = tail3.addOrReplaceChild("tail_4", CubeListBuilder.create()
                        .texOffs(108, 10).addBox(-1.5F, -1.5F, -0.1F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.25F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.2F, 0.72F, 0.0F, 0.0F));
        PartDefinition tail5 = tail4.addOrReplaceChild("tail_5", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-1.5F, -1.5F, -0.2F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.35F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.6F, 0.6F, 0.0F, 0.0F));
        PartDefinition sting = tail5.addOrReplaceChild("sting", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-1.5F, -1.45F, -0.6F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F))
                        .texOffs(84, 17).addBox(-1.0F, -2.0F, 0.4F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.4F, 0.95F, 0.0F, 0.0F));
        sting.addOrReplaceChild("barb", CubeListBuilder.create()
                        .texOffs(122, 13).addBox(-0.5F, -0.5F, -0.35F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.05F, -0.15F))
                        .texOffs(28, 29).addBox(-0.5F, -0.5F, 1.05F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 2.8F, 0.55F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ScorpionEntity scorpion, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean fat = scorpion.getKind() == ScorpionEntity.EMPEROR;
        rightFatHand.visible = fat;
        leftFatHand.visible = fat;
        rightSlimHand.visible = !fat;
        leftSlimHand.visible = !fat;
        for (int i = 0; i < young.length; i++) {
            young[i].visible = i < scorpion.getYoung();
        }
        float partialTick = ageInTicks - scorpion.tickCount;
        float age = ageInTicks + scorpion.getId() * 13.0F;
        float risen = scorpion.getRisen(partialTick);
        float strike = scorpion.getStrike(partialTick);
        float moving = Math.min(1.0F, limbSwingAmount * 2.6F);
        float step = limbSwing * 2.6F;
        walk(step, moving, 0.4F, 0.35F);

        // At rest its tail's in an easy curve; roused, it winds up over its back, and trembles.
        float easy = 1.0F - Math.max(risen, strike);
        float[] slack = {0.12F, 0.2F, 0.2F, 0.15F, 0.1F};
        float[] whip = {0.45F, 0.28F, 0.1F, -0.1F, -0.25F};
        for (int i = 0; i < tail.length; i++) {
            tail[i].xRot += whip[i] * strike - slack[i] * easy + Mth.sin(age * 0.045F + i * 0.6F) * 0.03F;
            tail[i].yRot += Mth.sin(age * 0.03F + i * 0.4F) * 0.05F * easy + Mth.sin(step * 0.5F) * 0.05F * moving + Mth.sin(age * 1.3F + i) * 0.02F * risen;
        }
        sting.xRot -= 0.55F * strike;

        // Claws up and open.
        body.xRot -= 0.12F * risen;
        body.y -= 1.0F * risen;
        claws(rightArm, rightForearm, rightClaw, rightFatThumb, rightSlimThumb, 1.0F, risen, age);
        claws(leftArm, leftForearm, leftClaw, leftFatThumb, leftSlimThumb, -1.0F, risen, age + 40.0F);
        if (scorpion.isDancing()) {
            // Straight out in front, with a partner's in them.
            float sway = Mth.sin(age * 0.16F) * 0.15F;
            rightArm.yRot += -0.45F + sway;
            leftArm.yRot += 0.45F + sway;
            rightClaw.yRot += 0.45F;
            leftClaw.yRot -= 0.45F;
        }
        for (int i = 0; i < young.length; i++) {
            young[i].yRot += Mth.sin(age * 0.05F + i * 2.0F) * 0.25F;
        }
    }

    private static void claws(ModelPart arm, ModelPart forearm, ModelPart claw, ModelPart fatThumb, ModelPart slimThumb, float out, float risen, float age) {
        arm.xRot -= 0.35F * risen;
        arm.yRot += (0.25F * risen + Mth.sin(age * 0.04F) * 0.05F) * out;
        forearm.xRot -= 0.1F * risen;
        forearm.yRot += 0.1F * risen * out;
        claw.yRot += 0.25F * risen * out;
        float open = 0.5F * risen + Math.max(0.0F, Mth.sin(age * 0.05F) - 0.75F) * 1.6F;
        fatThumb.yRot -= open * 0.8F * out;
        slimThumb.yRot -= open * out;
    }

    /**
     * Four legs down and four in the air, each across from its opposite. {@code at} is how far through a step it is, and {@code moving}
     * how much of a walk it is, from 0 to 1.
     */
    private void walk(float at, float moving, float stride, float lift) {
        for (int i = 0; i < legs.length; i++) {
            float out = i < 4 ? 1.0F : -1.0F;
            float phase = at + ((i % 4 + i / 4) % 2) * Mth.PI + i % 4 * 0.35F;
            legs[i][0].yRot -= Mth.sin(phase) * stride * moving * out;
            float up = Math.max(0.0F, Mth.cos(phase)) * moving * out;
            legs[i][1].zRot += up * lift;
            legs[i][2].zRot -= up * lift * 0.4F;
        }
    }

    /** Leg {@code leg}, on both sides alike: how much further forward, up at the hip, and out at the knee. */
    private void both(int leg, float yaw, float thigh, float shin) {
        for (int side = 0; side < 2; side++) {
            float out = side == 0 ? 1.0F : -1.0F;
            legs[leg + side * 4][0].yRot += yaw * out;
            legs[leg + side * 4][1].zRot += thigh * out;
            legs[leg + side * 4][2].zRot += shin * out;
        }
    }
}
