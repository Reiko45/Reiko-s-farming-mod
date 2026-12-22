package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigreptile.ChameleonEntity;
import net.minecraft.client.model.ColorableHierarchicalModel;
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
 * A chameleon: a flat, high-backed lizard with eyes in turrets that each look their own way, mittens for feet, a curled tail and a tongue
 * longer than all the rest of it. A veiled one has a tall helmet, a Jackson's three horns. It rocks back and forth as it walks, like
 * a leaf in the wind. Its skin is drawn in whatever colour it is at the moment (see ChameleonMarkingsLayer for what keeps its own).
 * Texture 128x64.
 */
public class ChameleonModel extends ColorableHierarchicalModel<ChameleonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("chameleon"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.42F;
    /** How long its tongue's drawn, before it's stretched. */
    private static final float TONGUE_LENGTH = 8.0F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEye;
    private final ModelPart leftEye;
    private final ModelPart veiledCasque;
    private final ModelPart pantherCasque;
    private final ModelPart jacksonsCasque;
    private final ModelPart noseHorn;
    private final ModelPart rightBrowHorn;
    private final ModelPart leftBrowHorn;
    private final ModelPart jaw;
    private final ModelPart tongue;
    private final ModelPart tongueTip;
    private final ModelPart tail1;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontShin;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontShin;
    private final ModelPart rightHindLeg;
    private final ModelPart rightHindShin;
    private final ModelPart leftHindLeg;
    private final ModelPart leftHindShin;

    public ChameleonModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightEye = head.getChild("right_eye");
        this.leftEye = head.getChild("left_eye");
        this.veiledCasque = head.getChild("veiled_casque");
        this.pantherCasque = head.getChild("panther_casque");
        this.jacksonsCasque = head.getChild("jacksons_casque");
        this.noseHorn = head.getChild("nose_horn");
        this.rightBrowHorn = head.getChild("right_brow_horn");
        this.leftBrowHorn = head.getChild("left_brow_horn");
        this.jaw = head.getChild("jaw");
        this.tongue = head.getChild("tongue");
        this.tongueTip = tongue.getChild("tongue_tip");
        this.tail1 = body.getChild("tail").getChild("tail1");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.rightFrontShin = rightFrontLeg.getChild("right_front_shin");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.leftFrontShin = leftFrontLeg.getChild("left_front_shin");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.rightHindShin = rightHindLeg.getChild("right_hind_shin");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.leftHindShin = leftHindLeg.getChild("left_hind_shin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // As thin as a leaf seen from in front, and tall and round from the side.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -4.5F, -7.0F, 5.0F, 8.0F, 13.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(36, 0).addBox(-2.0F, -5.4F, -6.0F, 4.0F, 10.0F, 11.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                        .texOffs(66, 0).addBox(-1.5F, -5.8F, -4.7F, 3.0F, 11.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F))
                        .texOffs(52, 45).addBox(-0.5F, -5.4F, -6.625F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.025F))
                        .texOffs(56, 45).addBox(-0.5F, -6.2F, -5.225F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.025F))
                        .texOffs(60, 45).addBox(-0.5F, -6.9F, -3.825F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.025F))
                        .texOffs(64, 45).addBox(-0.5F, -6.9F, -2.425F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.025F))
                        .texOffs(68, 45).addBox(-0.5F, -6.9F, -1.025F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.025F))
                        .texOffs(72, 45).addBox(-0.5F, -6.9F, 0.375F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.025F))
                        .texOffs(76, 45).addBox(-0.5F, -6.9F, 1.775F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.025F))
                        .texOffs(80, 45).addBox(-0.5F, -6.2F, 3.175F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.025F))
                        .texOffs(84, 45).addBox(-0.5F, -5.4F, 4.575F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.025F)),
                PartPose.offset(0.0F, 14.6F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(24, 21).addBox(-2.0F, -3.1F, -2.4F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offset(0.0F, -1.2F, -6.4F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-2.5F, -2.6F, -5.4F, 5.0F, 4.0F, 7.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F))
                        .texOffs(46, 32).addBox(-2.0F, -2.4F, -7.6F, 4.0F, 4.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(102, 32).addBox(-1.5F, -1.6F, -8.9F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -2.2F, -7.4F, 0.06F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its eyes stick out in turrets, and each looks where it likes.
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 32).addBox(left ? -0.8F : -1.2F, -2.0F, -2.0F, 2.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, -0.25F, -0.25F))
                            .texOffs(86, 32).addBox(left ? 0.8F : -1.8F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                            .texOffs(108, 10).addBox(left ? 1.3F : -2.3F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F)),
                    PartPose.offset(1.9F * out, -0.5F, -3.4F));
        }
        // A veiled chameleon's tall helmet.
        head.addOrReplaceChild("veiled_casque", CubeListBuilder.create()
                        .texOffs(40, 21).addBox(-1.0F, -4.0F, -2.6F, 2.0F, 5.0F, 5.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                        .texOffs(26, 32).addBox(-1.0F, -6.8F, -1.0F, 2.0F, 4.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, -0.2F))
                        .texOffs(94, 32).addBox(-0.5F, -8.7F, 0.25F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -0.8F, -0.12F, 0.0F, 0.0F));
        // A panther chameleon's low one, with a ridge down its nose.
        head.addOrReplaceChild("panther_casque", CubeListBuilder.create()
                        .texOffs(88, 12).addBox(-1.5F, -1.5F, -2.9F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(112, 32).addBox(-1.0F, -2.6F, -0.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                        .texOffs(0, 40).addBox(-1.85F, -0.3F, -7.7F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F, 0.0F, -0.3F))
                        .texOffs(10, 40).addBox(0.85F, -0.3F, -7.7F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, -2.6F, -0.8F));
        // A Jackson's chameleon has three horns instead.
        head.addOrReplaceChild("jacksons_casque", CubeListBuilder.create()
                        .texOffs(104, 12).addBox(-1.5F, -1.6F, -2.55F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.05F, -0.05F, -0.3F))
                        .texOffs(20, 40).addBox(-1.0F, -2.75F, -0.6F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.45F, -0.2F)),
                PartPose.offset(0.0F, -2.6F, -0.8F));
        head.addOrReplaceChild("nose_horn", CubeListBuilder.create()
                        .texOffs(30, 40).addBox(-1.0F, -1.0F, -2.6F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.35F, -0.35F, -0.2F))
                        .texOffs(118, 40).addBox(-0.5F, -0.5F, -4.9F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.05F, -0.05F, -0.3F))
                        .texOffs(122, 32).addBox(-0.5F, -0.5F, -6.3F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.25F, -0.25F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -8.0F, -0.12F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "brow_horn", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 40).addBox(-1.0F, -1.0F, -2.6F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.35F, -0.35F, -0.2F))
                            .texOffs(0, 45).addBox(-0.5F, -0.5F, -4.9F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.05F, -0.05F, -0.3F))
                            .texOffs(40, 45).addBox(-0.5F, -0.5F, -6.3F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.25F, -0.25F, -0.1F)),
                    PartPose.offsetAndRotation(1.3F * out, -2.0F, -5.6F, -0.3F, -0.12F * out, 0.0F));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(100, 21).addBox(-2.0F, -0.3F, -5.5F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, -0.1F))
                        .texOffs(60, 32).addBox(-1.5F, -0.41F, -8.8F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.45F, -0.2F))
                        .texOffs(88, 45).addBox(-0.5F, 0.65F, -7.65F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.45F, -0.05F))
                        .texOffs(92, 45).addBox(-0.5F, 0.65F, -6.25F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.45F, -0.05F))
                        .texOffs(96, 45).addBox(-0.5F, 0.65F, -4.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.45F, -0.05F))
                        .texOffs(100, 45).addBox(-0.5F, 0.65F, -3.45F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.45F, -0.05F))
                        .texOffs(104, 45).addBox(-0.5F, 0.65F, -2.05F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.45F, -0.05F)),
                PartPose.offset(0.0F, 1.4F, 0.4F));
        // Its tongue, drawn a block long at most and stretched as far as it needs to go.
        PartDefinition tongue = head.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(54, 21).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.05F, -0.05F, 0.0F)),
                PartPose.offset(0.0F, 1.3F, -4.0F));
        tongue.addOrReplaceChild("tongue_tip", CubeListBuilder.create()
                        .texOffs(50, 40).addBox(-1.0F, -1.0F, -2.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.1F, -0.3F))
                        .texOffs(46, 45).addBox(-1.0F, -1.0F, -2.95F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.35F, -0.4F, -0.05F)),
                PartPose.offset(0.0F, 0.0F, -8.0F));
        // Its tail rolls up like a watch spring.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-1.5F, -2.5F, -0.7F, 3.0F, 5.0F, 7.0F, new CubeDeformation(0.0F, -0.4F, -0.3F))
                        .texOffs(108, 45).addBox(-0.5F, -3.45F, 0.55F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(112, 45).addBox(-0.5F, -3.45F, 2.05F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.45F, -0.05F))
                        .texOffs(116, 45).addBox(-0.5F, -3.45F, 3.55F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.45F, -0.05F))
                        .texOffs(120, 45).addBox(-0.5F, -3.45F, 5.05F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.45F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 5.6F, 0.42F, 0.0F, 0.0F));
        PartDefinition tail1 = tail.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(108, 0).addBox(-1.5F, -2.0F, -0.45F, 3.0F, 4.0F, 6.0F, new CubeDeformation(-0.25F, -0.3F, -0.05F))
                        .texOffs(112, 10).addBox(-0.5F, -2.45F, 0.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.05F, -0.05F))
                        .texOffs(116, 10).addBox(-0.5F, -2.45F, 2.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.05F, -0.05F))
                        .texOffs(120, 10).addBox(-0.5F, -2.45F, 3.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.05F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.65F, -0.2F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(72, 21).addBox(-1.5F, -1.5F, -0.7F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.45F, -0.1F, -0.3F))
                        .texOffs(124, 10).addBox(-0.5F, -2.05F, 0.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.15F, -0.05F))
                        .texOffs(66, 19).addBox(-0.5F, -2.05F, 2.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.15F, -0.05F))
                        .texOffs(70, 19).addBox(-0.5F, -2.05F, 3.55F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.15F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.15F, -0.5F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-1.0F, -1.5F, -0.7F, 2.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.35F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.65F, -0.72F, 0.0F, 0.0F));
        PartDefinition tail4 = tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(74, 32).addBox(-1.0F, -1.0F, -0.6F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.25F, -0.05F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.65F, -0.9F, 0.0F, 0.0F));
        PartDefinition tail5 = tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                        .texOffs(60, 40).addBox(-1.0F, -1.0F, -0.4F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.25F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.85F, -1.0F, 0.0F, 0.0F));
        tail5.addOrReplaceChild("tail6", CubeListBuilder.create()
                        .texOffs(110, 40).addBox(-0.5F, -1.0F, -0.6F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.25F, -1.05F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Two toes one way and two the other, to hold twigs with.
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 21).addBox(-1.0F, -1.1F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(1.7F * out, 1.2F, -4.8F, 0.35F, 0.0F, -0.62F * out));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 12).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.0F, -0.75F, 0.0F, 0.62F * out));
            frontShin.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 45).addBox(-1.0F, -0.85F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.35F, -0.1F))
                            .texOffs(70, 40).addBox(left ? -0.175F : -1.825F, -0.05F, -2.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.325F, -0.4F, -0.3F))
                            .texOffs(80, 40).addBox(left ? -1.85F : -0.15F, -0.05F, -2.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F))
                            .texOffs(74, 19).addBox(left ? 0.65F : -1.65F, 0.725F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.225F, -0.15F))
                            .texOffs(78, 19).addBox(left ? 0.0F : -1.0F, 0.725F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.225F, -0.15F))
                            .texOffs(82, 19).addBox(left ? -1.35F : 0.35F, 0.725F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.225F, -0.15F))
                            .texOffs(16, 45).addBox(-1.0F, -0.05F, 0.55F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.45F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 4.1F, 0.0F, 0.469F, -0.102F * out, -0.019F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 21).addBox(-1.0F, -1.1F, -1.5F, 2.0F, 6.0F, 3.0F, new CubeDeformation(-0.05F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(1.7F * out, 1.2F, 4.2F, -0.55F, 0.0F, -0.66F * out));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 32).addBox(-1.0F, -0.85F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.28F, -0.45F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.0F, 0.95F, 0.0F, 0.66F * out));
            hindShin.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 45).addBox(-1.0F, -0.85F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.35F, -0.1F))
                            .texOffs(90, 40).addBox(left ? -0.175F : -1.825F, -0.05F, -2.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.325F, -0.4F, -0.3F))
                            .texOffs(100, 40).addBox(left ? -1.85F : -0.15F, -0.05F, -2.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F))
                            .texOffs(86, 19).addBox(left ? 0.65F : -1.65F, 0.725F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.225F, -0.15F))
                            .texOffs(90, 19).addBox(left ? 0.0F : -1.0F, 0.725F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.225F, -0.15F))
                            .texOffs(94, 19).addBox(left ? -1.35F : 0.35F, 0.725F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.225F, -0.15F))
                            .texOffs(32, 45).addBox(-1.0F, -0.05F, 0.55F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.45F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.0F, -0.62F, -0.541F * out, 0.435F * out));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ChameleonEntity chameleon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float partialTick = ageInTicks - chameleon.tickCount;
        String kind = chameleon.coatName();
        veiledCasque.visible = kind.equals("veiled");
        pantherCasque.visible = kind.equals("panther");
        jacksonsCasque.visible = kind.equals("jacksons");
        noseHorn.visible = jacksonsCasque.visible;
        rightBrowHorn.visible = jacksonsCasque.visible;
        leftBrowHorn.visible = jacksonsCasque.visible;

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        if (!chameleon.isAsleep()) {
            // One eye looks one way while the other's looking somewhere else.
            float id = chameleon.getId();
            rightEye.yRot = look(ageInTicks * 0.031F + id) * 0.6F;
            rightEye.zRot = look(ageInTicks * 0.043F + id * 2.0F) * 0.4F;
            leftEye.yRot = look(ageInTicks * 0.037F + id * 3.0F) * 0.6F;
            leftEye.zRot = look(ageInTicks * 0.029F + id * 4.0F) * 0.4F;
        }
        // Slowly, a step forward and half a step back.
        float amount = Math.min(1.0F, limbSwingAmount * 3.0F);
        float stride = limbSwing * 2.2F;
        rightHindLeg.xRot += Mth.cos(stride) * 0.4F * amount;
        leftHindLeg.xRot += Mth.cos(stride + Mth.PI) * 0.4F * amount;
        rightFrontLeg.xRot += Mth.cos(stride + Mth.PI) * 0.4F * amount;
        leftFrontLeg.xRot += Mth.cos(stride) * 0.4F * amount;
        float rock = Mth.sin(ageInTicks * 0.5F) * amount + Mth.sin(ageInTicks * 0.07F) * 0.25F;
        body.z += rock * 0.7F;
        body.zRot = Mth.sin(stride) * 0.05F * amount;

        float rest = chameleon.getRest(partialTick);
        if (rest > 0.0F) {
            body.y += 3.0F * rest;
            for (int i = 0; i < 2; i++) {
                float out = i == 0 ? 1.0F : -1.0F;
                ModelPart front = i == 0 ? rightFrontLeg : leftFrontLeg;
                ModelPart hind = i == 0 ? rightHindLeg : leftHindLeg;
                front.xRot += 0.3F * rest;
                front.zRot += 0.35F * rest * out;
                hind.xRot -= 0.35F * rest;
                hind.zRot += 0.35F * rest * out;
                ModelPart frontShin = i == 0 ? rightFrontShin : leftFrontShin;
                ModelPart hindShin = i == 0 ? rightHindShin : leftHindShin;
                frontShin.xRot -= 0.5F * rest;
                frontShin.zRot -= 0.35F * rest * out;
                hindShin.xRot += 0.6F * rest;
                hindShin.zRot -= 0.35F * rest * out;
            }
            tail1.xRot -= 0.2F * rest;
        }

        float reach = chameleon.getTongue(partialTick);
        tongue.visible = reach > 0.0F;
        if (tongue.visible) {
            jaw.xRot = 0.4F;
            tongue.zScale = Math.max(0.1F, reach * 16.0F / (chameleon.isBaby() ? SCALE * 0.5F : SCALE) / TONGUE_LENGTH);
            tongueTip.zScale = 1.0F / tongue.zScale;
        }
    }

    /** A glance somewhere, held, and then another: {@code time} runs through them. */
    private static float look(float time) {
        float t = time % 1.0F;
        float turn = Mth.clamp(t * 5.0F, 0.0F, 1.0F);
        return Mth.lerp(turn, glance((int) time), glance((int) time + 1));
    }

    private static float glance(int n) {
        return Mth.sin(n * 12.9898F) * 0.999F;
    }
}
