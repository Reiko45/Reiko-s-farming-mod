package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deepsea.LobsterEntity;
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
 * A lobster: a stout crusher claw on its right and a slim cutter on its left, eight thin legs, two pairs of feelers and a tail in joints
 * with a fan on the end. It tiptoes along with its feelers going; puts up its claws, open, at whoever comes too close; and folds its tail
 * under it with a snap to shoot off backwards. A spiny lobster has no claws, but thorns, and feelers like canes. The Lobster Pot has them in
 * it too. Texture 128x64.
 */
public class LobsterModel extends HierarchicalModel<LobsterEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("lobster"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.35F;
    private static final int LEGS = 4;
    private static final int JOINTS = 4;

    private final ModelPart[] rightLegs = new ModelPart[LEGS];
    private final ModelPart[] leftLegs = new ModelPart[LEGS];
    /** The rest of its tail, each joint on from the one before. */
    private final ModelPart[] joints = new ModelPart[JOINTS];

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart thorns;
    private final ModelPart rightFeeler;
    private final ModelPart leftFeeler;
    private final ModelPart rightClaw;
    private final ModelPart rightThumb;
    private final ModelPart leftClaw;
    private final ModelPart leftThumb;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart eggs;
    private final ModelPart tail;

    public LobsterModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.thorns = body.getChild("thorns");
        this.rightFeeler = body.getChild("right_feeler");
        this.leftFeeler = body.getChild("left_feeler");
        this.rightClaw = body.getChild("right_claw");
        this.rightThumb = rightClaw.getChild("right_pincer").getChild("right_thumb");
        this.leftClaw = body.getChild("left_claw");
        this.leftThumb = leftClaw.getChild("left_pincer").getChild("left_thumb");
        this.rightHorn = body.getChild("right_horn");
        this.leftHorn = body.getChild("left_horn");
        this.eggs = body.getChild("eggs");
        this.tail = body.getChild("tail");
        for (int leg = 0; leg < LEGS; leg++) {
            rightLegs[leg] = body.getChild("right_leg" + leg);
            leftLegs[leg] = body.getChild("left_leg" + leg);
        }
        ModelPart at = tail;
        for (int joint = 0; joint < JOINTS; joint++) {
            at = at.getChild("joint" + (joint + 1));
            joints[joint] = at;
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -2.3F, -6.0F, 6.0F, 4.0F, 11.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F))
                        .texOffs(62, 0).addBox(-3.5F, -1.7F, -4.8F, 7.0F, 3.0F, 9.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(0, 26).addBox(-2.0F, -2.9F, -4.7F, 4.0F, 1.0F, 9.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(84, 43).addBox(-1.0F, -2.1F, -8.8F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                PartPose.offset(0.0F, 20.2F, 0.0F));
        // And the thorns it's called after.
        body.addOrReplaceChild("thorns", CubeListBuilder.create()
                        .texOffs(120, 4).addBox(-2.1F, -1.2F, -5.15F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(120, 4).addBox(1.1F, -1.2F, -5.15F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(120, 4).addBox(-1.7F, -1.2F, -2.75F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(120, 4).addBox(0.7F, -1.2F, -2.75F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(120, 4).addBox(-2.1F, -1.2F, -0.15F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(120, 4).addBox(1.1F, -1.2F, -0.15F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(120, 4).addBox(-1.4F, -1.2F, 2.05F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(120, 4).addBox(0.4F, -1.2F, 2.05F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F)),
                PartPose.offset(0.0F, -2.6F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 0).addBox(-1.0F, -1.1F, -1.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                    PartPose.offsetAndRotation(1.2F * out, -1.7F, -5.9F, 0.0F, -0.2F * out, 0.0F));
        }
        PartDefinition rightFeeler = body.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-0.5F, -0.5F, -9.4F, 1.0F, 1.0F, 10.0F, new CubeDeformation(-0.25F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(-0.9F, -0.8F, -6.4F, -0.35F, 0.35F, 0.0F));
        rightFeeler.addOrReplaceChild("right_feeler_tip", CubeListBuilder.create()
                        .texOffs(22, 15).addBox(-0.5F, -0.5F, -9.4F, 1.0F, 1.0F, 10.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -8.8F, 0.3F, 0.25F, 0.0F));
        PartDefinition leftFeeler = body.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                        .texOffs(44, 15).addBox(-0.5F, -0.5F, -9.4F, 1.0F, 1.0F, 10.0F, new CubeDeformation(-0.25F, -0.25F, -0.4F)),
                PartPose.offsetAndRotation(0.9F, -0.8F, -6.4F, -0.35F, -0.35F, 0.0F));
        leftFeeler.addOrReplaceChild("left_feeler_tip", CubeListBuilder.create()
                        .texOffs(66, 15).addBox(-0.5F, -0.5F, -9.4F, 1.0F, 1.0F, 10.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -8.8F, 0.3F, -0.25F, 0.0F));
        PartDefinition rightClaw = body.addOrReplaceChild("right_claw", CubeListBuilder.create()
                        .texOffs(114, 26).addBox(-1.0F, -0.9F, -4.4F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(-2.4F, -0.4F, -5.0F, 0.0F, 0.55F, 0.0F));
        PartDefinition rightPincer = rightClaw.addOrReplaceChild("right_pincer", CubeListBuilder.create()
                        .texOffs(26, 26).addBox(-2.5F, -1.5F, -5.5F, 5.0F, 3.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F))
                        .texOffs(110, 15).addBox(-2.0F, -2.0F, -4.9F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(84, 26).addBox(-2.45F, -1.5F, -9.8F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.35F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, -0.75F, 0.0F));
        rightPincer.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                        .texOffs(0, 36).addBox(-0.75F, -1.0F, -4.2F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.15F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(1.0F, 0.0F, -5.0F, 0.0F, -0.12F, 0.0F));
        PartDefinition leftClaw = body.addOrReplaceChild("left_claw", CubeListBuilder.create()
                        .texOffs(14, 36).addBox(-1.0F, -0.9F, -4.4F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(2.4F, -0.4F, -5.0F, 0.0F, -0.55F, 0.0F));
        PartDefinition leftPincer = leftClaw.addOrReplaceChild("left_pincer", CubeListBuilder.create()
                        .texOffs(48, 26).addBox(-2.0F, -1.5F, -5.5F, 4.0F, 3.0F, 6.0F, new CubeDeformation(-0.24F, 0.0F, -0.1F))
                        .texOffs(68, 26).addBox(-1.5F, -2.0F, -4.9F, 3.0F, 4.0F, 5.0F, new CubeDeformation(-0.14F, 0.0F, -0.3F))
                        .texOffs(100, 26).addBox(-0.24F, -1.5F, -10.2F, 2.0F, 3.0F, 5.0F, new CubeDeformation(-0.08F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.75F, 0.0F));
        leftPincer.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                        .texOffs(28, 36).addBox(-1.08F, -1.0F, -4.2F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.32F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(-0.8F, 0.0F, -5.0F, 0.0F, 0.12F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // What a spiny lobster has instead of claws: two feelers as thick as canes.
            PartDefinition horn = body.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 36).addBox(-1.0F, -1.0F, -4.3F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                            .texOffs(88, 15).addBox(-0.5F, -0.5F, -13.7F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(1.5F * out, -1.0F, -6.0F, -0.5F, -0.28F * out, 0.0F));
            horn.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 0).addBox(-0.5F, -0.5F, -12.3F, 1.0F, 1.0F, 13.0F, new CubeDeformation(-0.15F, -0.15F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -13.4F, 0.25F, -0.2F * out, 0.0F));
        }
        PartDefinition rightLeg0 = body.addOrReplaceChild("right_leg0", CubeListBuilder.create()
                        .texOffs(62, 12).addBox(-4.6F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(-2.6F, 0.4F, -3.2F, 0.0F, -0.35F, -0.35F));
        rightLeg0.addOrReplaceChild("right_shin0", CubeListBuilder.create()
                        .texOffs(86, 12).addBox(-3.8F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(-4.2F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95F));
        PartDefinition rightLeg1 = body.addOrReplaceChild("right_leg1", CubeListBuilder.create()
                        .texOffs(62, 12).addBox(-4.6F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(-2.6F, 0.4F, -1.2F, 0.0F, -0.05F, -0.35F));
        rightLeg1.addOrReplaceChild("right_shin1", CubeListBuilder.create()
                        .texOffs(86, 12).addBox(-3.8F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(-4.2F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95F));
        PartDefinition rightLeg2 = body.addOrReplaceChild("right_leg2", CubeListBuilder.create()
                        .texOffs(62, 12).addBox(-4.6F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(-2.6F, 0.4F, 0.8F, 0.0F, 0.25F, -0.35F));
        rightLeg2.addOrReplaceChild("right_shin2", CubeListBuilder.create()
                        .texOffs(86, 12).addBox(-3.8F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(-4.2F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95F));
        PartDefinition rightLeg3 = body.addOrReplaceChild("right_leg3", CubeListBuilder.create()
                        .texOffs(62, 12).addBox(-4.6F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(-2.6F, 0.4F, 2.8F, 0.0F, 0.55F, -0.35F));
        rightLeg3.addOrReplaceChild("right_shin3", CubeListBuilder.create()
                        .texOffs(86, 12).addBox(-3.8F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(-4.2F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95F));
        PartDefinition leftLeg0 = body.addOrReplaceChild("left_leg0", CubeListBuilder.create()
                        .texOffs(74, 12).addBox(-0.4F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(2.6F, 0.4F, -3.2F, 0.0F, 0.35F, 0.35F));
        leftLeg0.addOrReplaceChild("left_shin0", CubeListBuilder.create()
                        .texOffs(96, 12).addBox(-0.2F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(4.2F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95F));
        PartDefinition leftLeg1 = body.addOrReplaceChild("left_leg1", CubeListBuilder.create()
                        .texOffs(74, 12).addBox(-0.4F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(2.6F, 0.4F, -1.2F, 0.0F, 0.05F, 0.35F));
        leftLeg1.addOrReplaceChild("left_shin1", CubeListBuilder.create()
                        .texOffs(96, 12).addBox(-0.2F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(4.2F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95F));
        PartDefinition leftLeg2 = body.addOrReplaceChild("left_leg2", CubeListBuilder.create()
                        .texOffs(74, 12).addBox(-0.4F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(2.6F, 0.4F, 0.8F, 0.0F, -0.25F, 0.35F));
        leftLeg2.addOrReplaceChild("left_shin2", CubeListBuilder.create()
                        .texOffs(96, 12).addBox(-0.2F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(4.2F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95F));
        PartDefinition leftLeg3 = body.addOrReplaceChild("left_leg3", CubeListBuilder.create()
                        .texOffs(74, 12).addBox(-0.4F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(2.6F, 0.4F, 2.8F, 0.0F, -0.55F, 0.35F));
        leftLeg3.addOrReplaceChild("left_shin3", CubeListBuilder.create()
                        .texOffs(96, 12).addBox(-0.2F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(4.2F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95F));
        // A berry of eggs, carried under the tail.
        body.addOrReplaceChild("eggs", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-2.0F, -0.4F, -0.3F, 4.0F, 2.0F, 9.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                PartPose.offset(0.0F, 1.0F, 5.6F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(56, 36).addBox(-3.0F, -1.7F, -0.45F, 6.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, 0.0F, -0.25F))
                        .texOffs(96, 43).addBox(-2.5F, -2.3F, -0.5F, 5.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, -0.3F, 4.4F));
        PartDefinition joint1 = tail.addOrReplaceChild("joint1", CubeListBuilder.create()
                        .texOffs(74, 36).addBox(-3.0F, -1.68F, -0.45F, 6.0F, 3.0F, 3.0F, new CubeDeformation(-0.39F, -0.065F, -0.215F))
                        .texOffs(112, 43).addBox(-2.0F, -2.18F, -0.5F, 4.0F, 1.0F, 3.0F, new CubeDeformation(-0.125F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, 0.1F, 2.1F));
        PartDefinition joint2 = joint1.addOrReplaceChild("joint2", CubeListBuilder.create()
                        .texOffs(92, 36).addBox(-2.5F, -1.66F, -0.45F, 5.0F, 3.0F, 3.0F, new CubeDeformation(-0.115F, -0.165F, -0.215F))
                        .texOffs(0, 49).addBox(-2.0F, -2.06F, -0.5F, 4.0F, 1.0F, 3.0F, new CubeDeformation(-0.35F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, 0.1F, 2.1F));
        PartDefinition joint3 = joint2.addOrReplaceChild("joint3", CubeListBuilder.create()
                        .texOffs(108, 36).addBox(-2.5F, -1.64F, -0.45F, 5.0F, 3.0F, 3.0F, new CubeDeformation(-0.305F, -0.23F, -0.18F))
                        .texOffs(14, 49).addBox(-1.5F, -1.94F, -0.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.075F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, 0.1F, 2.1F));
        PartDefinition joint4 = joint3.addOrReplaceChild("joint4", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-2.0F, -1.62F, -0.45F, 4.0F, 3.0F, 3.0F, new CubeDeformation(-0.03F, -0.33F, -0.18F))
                        .texOffs(26, 49).addBox(-1.5F, -1.82F, -0.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, 0.1F, 2.1F));
        PartDefinition fan = joint4.addOrReplaceChild("fan", CubeListBuilder.create()
                        .texOffs(14, 43).addBox(-1.5F, -0.95F, -0.1F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, -0.05F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.1F, 0.1F, 0.0F, 0.0F));
        PartDefinition rightPaddle = fan.addOrReplaceChild("right_paddle", CubeListBuilder.create()
                        .texOffs(28, 43).addBox(-2.4F, -0.55F, 0.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.365F, -0.115F, 0.035F)),
                PartPose.offsetAndRotation(-1.0F, -0.3F, 0.2F, 0.0F, -0.42F, 0.0F));
        rightPaddle.addOrReplaceChild("right_paddle_out", CubeListBuilder.create()
                        .texOffs(42, 43).addBox(-2.45F, -0.55F, -0.2F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.415F, -0.165F, -0.165F)),
                PartPose.offsetAndRotation(-1.2F, 0.1F, 0.2F, 0.0F, -0.4F, 0.0F));
        PartDefinition leftPaddle = fan.addOrReplaceChild("left_paddle", CubeListBuilder.create()
                        .texOffs(56, 43).addBox(-0.6F, -0.55F, 0.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.365F, -0.115F, 0.035F)),
                PartPose.offsetAndRotation(1.0F, -0.3F, 0.2F, 0.0F, 0.42F, 0.0F));
        leftPaddle.addOrReplaceChild("left_paddle_out", CubeListBuilder.create()
                        .texOffs(70, 43).addBox(-0.55F, -0.55F, -0.2F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.415F, -0.165F, -0.165F)),
                PartPose.offsetAndRotation(1.2F, 0.1F, 0.2F, 0.0F, 0.4F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LobsterEntity lobster, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + lobster.getId() * 17.0F;
        dress(lobster.getVariant(), lobster.isBerried(), age);
        float going = Math.min(1.0F, limbSwingAmount * 2.5F);
        for (int leg = 0; leg < LEGS; leg++) {
            // Each leg a bit after the one behind it, and the two sides out of step.
            float right = limbSwing * 1.6F + leg * 1.4F;
            float left = right + Mth.PI;
            rightLegs[leg].yRot += Mth.sin(right) * 0.35F * going;
            leftLegs[leg].yRot += Mth.sin(left) * 0.35F * going;
            rightLegs[leg].zRot += Math.max(0.0F, Mth.cos(right)) * 0.4F * going;
            leftLegs[leg].zRot -= Math.max(0.0F, Mth.cos(left)) * 0.4F * going;
        }
        float time = lobster.actionTicks(ageInTicks - lobster.tickCount);
        switch (lobster.getAction()) {
            case THREATENING -> {
                float up = (float) Mth.smoothstep(Mth.clamp(time / 6.0F, 0.0F, 1.0F));
                body.xRot -= 0.3F * up;
                body.y -= 0.8F * up;
                tail.xRot += 0.35F * up;
                float snap = Math.max(0.0F, Mth.sin(age * 0.35F));
                rightClaw.xRot -= 0.75F * up;
                leftClaw.xRot -= 0.75F * up;
                rightClaw.yRot += 0.45F * up;
                leftClaw.yRot -= 0.45F * up;
                rightThumb.yRot -= (0.65F - 0.6F * snap) * up;
                leftThumb.yRot += (0.1F + 0.55F * snap) * up;
            }
            case FLICKING -> {
                // Its tail shuts under it and opens, twice.
                float flick = Math.abs(Mth.sin(time / 14.0F * Mth.TWO_PI));
                curl(0.62F * flick);
                rightClaw.yRot -= 0.5F;
                leftClaw.yRot += 0.5F;
                body.xRot += 0.2F * flick;
            }
            default -> {
            }
        }
    }

    /** Shows what its kind has and hides what it hasn't, with its feelers and its tail as they are when it sits still. */
    private void dress(LobsterEntity.Variant variant, boolean berried, float age) {
        boolean spiny = variant == LobsterEntity.Variant.SPINY;
        rightClaw.visible = !spiny;
        leftClaw.visible = !spiny;
        rightHorn.visible = spiny;
        leftHorn.visible = spiny;
        thorns.visible = spiny;
        eggs.visible = berried;
        rightFeeler.yRot += Mth.sin(age * 0.07F) * 0.3F;
        leftFeeler.yRot += Mth.sin(age * 0.06F + 2.0F) * 0.3F;
        rightFeeler.xRot += Mth.sin(age * 0.11F) * 0.14F;
        leftFeeler.xRot += Mth.sin(age * 0.1F + 1.0F) * 0.14F;
        rightHorn.yRot += Mth.sin(age * 0.05F) * 0.2F;
        leftHorn.yRot += Mth.sin(age * 0.045F + 1.5F) * 0.2F;
        curl(0.07F + Mth.sin(age * 0.04F) * 0.02F);
    }

    /** Bends its tail under it, this much at each joint. */
    private void curl(float by) {
        tail.xRot -= by * 0.6F;
        for (ModelPart joint : joints) {
            joint.xRot -= by;
        }
    }

    /** One sitting in a Lobster Pot. {@code age} is a clock. */
    public void poseInPot(LobsterEntity.Variant variant, boolean berried, float age) {
        root.getAllParts().forEach(ModelPart::resetPose);
        dress(variant, berried, age);
        curl(0.16F);
        float work = Math.max(0.0F, Mth.sin(age * 0.03F)) * 0.3F;
        rightClaw.yRot -= 0.35F - work;
        leftClaw.yRot += 0.35F - work;
    }
}
