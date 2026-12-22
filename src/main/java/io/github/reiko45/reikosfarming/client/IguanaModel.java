package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigreptile.IguanaEntity;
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
import net.minecraft.world.entity.player.Player;

/**
 * An iguana: a long, sprawling lizard with a comb of spines down its back, a round scale on each cheek, a flap of skin under its chin
 * and more tail than anything else. It crawls with a bend in its body, lies flat in the sun, nods and spreads its dewlap at others, swings
 * its tail at whatever's behind it, and drops over on its back, stiff, with cold. A marine iguana has a blunt face and a flat tail to
 * swim with. Texture 128x128.
 */
public class IguanaModel extends HierarchicalModel<IguanaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("iguana"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.5F;
    /** A marine iguana's shape: its face is blunter and its tail is flat. */
    public static final ModelLayerLocation MARINE_LAYER = new ModelLayerLocation(ReikosFarming.id("iguana"), "marine");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart dewlap;
    private final ModelPart tail;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart tail4;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontUpper;
    private final ModelPart rightFrontLower;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontUpper;
    private final ModelPart leftFrontLower;
    private final ModelPart rightHindLeg;
    private final ModelPart rightHindUpper;
    private final ModelPart rightHindLower;
    private final ModelPart leftHindLeg;
    private final ModelPart leftHindUpper;
    private final ModelPart leftHindLower;

    public IguanaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.dewlap = jaw.getChild("dewlap");
        this.tail = body.getChild("tail");
        this.tail1 = tail.getChild("tail1");
        this.tail2 = tail1.getChild("tail2");
        this.tail3 = tail2.getChild("tail3");
        this.tail4 = tail3.getChild("tail4");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.rightFrontUpper = rightFrontLeg.getChild("right_front_upper");
        this.rightFrontLower = rightFrontUpper.getChild("right_front_lower");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.leftFrontUpper = leftFrontLeg.getChild("left_front_upper");
        this.leftFrontLower = leftFrontUpper.getChild("left_front_lower");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.rightHindUpper = rightHindLeg.getChild("right_hind_upper");
        this.rightHindLower = rightHindUpper.getChild("right_hind_lower");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.leftHindUpper = leftHindLeg.getChild("left_hind_upper");
        this.leftHindLower = leftHindUpper.getChild("left_hind_lower");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A long body, wider at the hips, with a comb of spines all down its back.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-4.5F, -4.2F, -9.4F, 9.0F, 8.0F, 10.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                        .texOffs(86, 0).addBox(-4.5F, -3.9F, -0.4F, 9.0F, 8.0F, 10.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(0, 0).addBox(-3.5F, -5.0F, -8.4F, 7.0F, 2.0F, 17.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(30, 19).addBox(-3.5F, 3.35F, -7.6F, 7.0F, 1.0F, 15.0F, new CubeDeformation(-0.1F, -0.05F, -0.2F))
                        .texOffs(122, 19).addBox(-0.5F, -6.58F, -7.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.32F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -8.63F, -7.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.43F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -6.58F, -5.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.32F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -8.63F, -5.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.43F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -6.58F, -3.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.32F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -8.63F, -3.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.43F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -6.5525F, -1.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.3475F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -8.5525F, -1.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.4525F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -6.525F, 0.25F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -8.475F, 0.725F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -6.525F, 2.25F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -8.475F, 2.725F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -6.525F, 4.25F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -8.475F, 4.725F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -6.525F, 6.25F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -8.475F, 6.725F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F)),
                PartPose.offset(0.0F, 17.2F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(52, 36).addBox(-3.5F, -3.6F, -6.0F, 7.0F, 7.0F, 8.0F, new CubeDeformation(-0.25F, -0.15F, -0.35F))
                        .texOffs(0, 67).addBox(-3.0F, -4.4F, -5.2F, 6.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                        .texOffs(122, 19).addBox(-0.5F, -5.825F, -4.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -7.775F, -4.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -5.935F, -2.95F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.265F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -8.085F, -2.475F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.385F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -5.935F, -1.15F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.05F, -0.215F, -0.1F))
                        .texOffs(122, 24).addBox(-0.5F, -8.085F, -0.675F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.09F, -0.335F, -0.425F))
                        .texOffs(122, 19).addBox(-0.5F, -5.88F, 0.65F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.05F, -0.27F, -0.1F))
                        .texOffs(122, 24).addBox(-0.5F, -7.93F, 1.125F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.09F, -0.38F, -0.425F)),
                PartPose.offsetAndRotation(0.0F, -1.5F, -8.6F, -0.16F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(58, 52).addBox(-3.0F, -3.4F, -7.0F, 6.0F, 5.0F, 8.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(64, 67).addBox(-2.5F, -4.2F, -5.6F, 5.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(86, 67).addBox(-2.5F, -2.5F, -10.6F, 5.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(106, 30).addBox(-2.0F, -3.3F, -9.5F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -5.6F, 0.12F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(26, 67).addBox(-3.0F, 0.05F, -6.4F, 6.0F, 2.0F, 7.0F, new CubeDeformation(-0.3F, -0.05F, -0.2F))
                        .texOffs(0, 76).addBox(-2.5F, -0.15F, -9.7F, 5.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, 0.05F)),
                PartPose.offset(0.0F, 1.0F, -0.4F));
        // The flap under its chin that it shows off with.
        jaw.addOrReplaceChild("dewlap", CubeListBuilder.create()
                        .texOffs(112, 36).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 6.0F, new CubeDeformation(0.05F))
                        .texOffs(66, 76).addBox(-0.5F, 4.4F, 0.9F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 1.6F, -5.6F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The great round scale on its cheek.
            head.addOrReplaceChild(side + "cheek", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 67).addBox(left ? -0.3F : -0.7F, -1.25F, -1.8F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.05F, -0.2F)),
                    PartPose.offset(3.0F * out, 0.2F, -1.6F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 76).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.45F, 0.0F, -0.4F))
                            .texOffs(112, 47).addBox(-1.0F, -1.7F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.2F, -0.15F, 0.0F)),
                    PartPose.offset(3.0F * out, -1.7F, -4.2F));
        }
        head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(120, 30).addBox(-0.5F, -1.085F, -1.95F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.315F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -2.235F, -1.475F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.335F, -0.475F))
                        .texOffs(120, 30).addBox(-0.5F, -1.36F, 0.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.04F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -3.01F, 0.525F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.11F, -0.475F)),
                PartPose.offset(0.0F, -3.4F, -1.0F));
        // More than half of it is tail.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(74, 19).addBox(-3.0F, -3.0F, -0.75F, 6.0F, 6.0F, 10.0F, new CubeDeformation(-0.2F, -0.2F, -0.25F))
                        .texOffs(0, 19).addBox(-2.5F, -3.5F, -0.8F, 5.0F, 7.0F, 10.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                        .texOffs(122, 19).addBox(-0.5F, -5.125F, 0.85F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(122, 24).addBox(-0.5F, -7.075F, 1.325F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -5.07F, 2.85F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.43F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -6.42F, 3.325F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.02F, -0.475F))
                        .texOffs(122, 19).addBox(-0.5F, -5.015F, 4.85F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.485F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -6.265F, 5.325F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.065F, -0.475F))
                        .texOffs(120, 30).addBox(-0.5F, -4.46F, 6.85F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.04F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -6.11F, 7.325F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.11F, -0.475F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, 8.4F, -0.12F, 0.0F, 0.0F));
        PartDefinition tail1 = tail.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(82, 36).addBox(-2.5F, -2.5F, -0.75F, 5.0F, 5.0F, 10.0F, new CubeDeformation(-0.3F, -0.2F, -0.25F))
                        .texOffs(0, 36).addBox(-1.5F, -3.0F, -0.8F, 3.0F, 6.0F, 10.0F, new CubeDeformation(0.0F, -0.2F, -0.4F))
                        .texOffs(120, 30).addBox(-0.5F, -3.905F, 0.85F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.095F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -5.455F, 1.325F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.155F, -0.475F))
                        .texOffs(120, 30).addBox(-0.5F, -3.8775F, 3.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.1225F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -5.3775F, 3.525F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.1775F, -0.475F))
                        .texOffs(120, 30).addBox(-0.5F, -3.85F, 5.45F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.15F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -5.3F, 5.925F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.2F, -0.475F))
                        .texOffs(120, 30).addBox(-0.5F, -3.795F, 7.45F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.205F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -5.145F, 7.925F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.245F, -0.475F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 8.7F, -0.08F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-2.0F, -2.0F, -0.75F, 4.0F, 4.0F, 11.0F, new CubeDeformation(-0.35F, -0.2F, -0.25F))
                        .texOffs(26, 36).addBox(-1.0F, -2.5F, -0.8F, 2.0F, 5.0F, 11.0F, new CubeDeformation(-0.05F, -0.2F, -0.4F))
                        .texOffs(120, 30).addBox(-0.5F, -3.2125F, 1.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.2875F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -4.4125F, 1.525F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.3125F, -0.475F))
                        .texOffs(120, 30).addBox(-0.5F, -3.185F, 3.65F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.315F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -4.335F, 4.125F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.335F, -0.475F))
                        .texOffs(120, 30).addBox(-0.5F, -3.13F, 6.25F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.37F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -4.18F, 6.725F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.38F, -0.475F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 8.7F, 0.02F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(30, 52).addBox(-1.5F, -1.5F, -0.75F, 3.0F, 3.0F, 11.0F, new CubeDeformation(-0.35F, -0.2F, -0.25F))
                        .texOffs(120, 30).addBox(-0.5F, -2.5475F, 1.35F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.4525F, -0.15F))
                        .texOffs(122, 47).addBox(-0.5F, -3.4475F, 1.825F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.4475F, -0.475F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 9.7F, 0.08F, 0.0F, 0.0F));
        tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(86, 52).addBox(-1.0F, -1.0F, -0.75F, 2.0F, 2.0F, 11.0F, new CubeDeformation(-0.3F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 9.7F, 0.08F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its legs stick out sideways and bend down at the elbow and the knee.
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left),
                    PartPose.offset(3.9F * out, 0.6F, -5.8F));
            PartDefinition frontUpper = frontLeg.addOrReplaceChild(side + "front_upper", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 52).addBox(-1.5F, -1.2F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.25F, -0.35F * out, -0.95F * out));
            PartDefinition frontLower = frontUpper.addOrReplaceChild(side + "front_lower", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 67).addBox(-1.5F, -0.75F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.45F, -0.15F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, 4.3F, 0.0F, -0.55F, 0.0F, 0.85F * out));
            frontLower.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 76).addBox(-2.0F, -0.725F, -1.0F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.425F, -0.3F))
                            .texOffs(114, 76).addBox(left ? 0.69F : -1.69F, -0.05F, -2.8F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.14F, -0.05F, -0.25F))
                            .texOffs(0, 82).addBox(left ? -0.26F : -0.74F, -0.03F, -3.3F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.14F, -0.05F, -0.25F))
                            .texOffs(10, 82).addBox(left ? -1.21F : 0.21F, -0.01F, -3.2F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.19F, -0.1F, -0.3F))
                            .texOffs(20, 82).addBox(left ? -2.16F : 1.16F, 0.01F, -2.7F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.19F, -0.1F, -0.3F))
                            .texOffs(124, 0).addBox(left ? 0.69F : -1.69F, 0.05F, -3.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 2).addBox(left ? -0.26F : -0.74F, 0.05F, -3.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 4).addBox(left ? -1.21F : 0.21F, 0.05F, -3.8F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 6).addBox(left ? -2.16F : 1.16F, 0.05F, -3.3F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 3.4F, -0.1F, 0.677F, -0.047F * out, -0.001F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left),
                    PartPose.offset(3.8F * out, 0.8F, 6.2F));
            PartDefinition hindUpper = hindLeg.addOrReplaceChild(side + "hind_upper", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 19).addBox(-2.0F, -1.45F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, -0.05F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.5F, 0.1F * out, -1.15F * out));
            PartDefinition hindLower = hindUpper.addOrReplaceChild(side + "hind_lower", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 67).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 4.9F, 0.0F, 0.75F, 0.0F, 1.0F * out));
            hindLower.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 76).addBox(-2.0F, -0.725F, -1.0F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.425F, -0.3F))
                            .texOffs(18, 76).addBox(left ? 0.69F : -1.69F, -0.05F, -3.825F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.14F, -0.05F, -0.155F))
                            .texOffs(30, 76).addBox(left ? -0.26F : -0.74F, -0.03F, -4.325F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.14F, -0.05F, -0.155F))
                            .texOffs(42, 76).addBox(left ? -1.21F : 0.21F, -0.01F, -4.225F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.19F, -0.1F, -0.205F))
                            .texOffs(54, 76).addBox(left ? -2.16F : 1.16F, 0.01F, -3.725F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.19F, -0.1F, -0.205F))
                            .texOffs(124, 8).addBox(left ? 0.69F : -1.69F, 0.05F, -4.835F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 10).addBox(left ? -0.26F : -0.74F, 0.05F, -5.335F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 12).addBox(left ? -1.21F : 0.21F, 0.05F, -5.235F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 14).addBox(left ? -2.16F : 1.16F, 0.05F, -4.735F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 3.9F, -0.1F, -0.839F, -0.668F * out, 0.792F * out));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(IguanaEntity iguana, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float partialTick = ageInTicks - iguana.tickCount;
        if (iguana.isStiff()) {
            // Over on its back with its feet in the air.
            body.y = 18.6F;
            body.zRot = 2.9F;
            tail.xRot = 0.1F;
            if (iguana.isPassenger()) {
                // Across somebody's arms.
                body.yRot = Mth.HALF_PI;
                body.y += 8.0F;
                body.z = -13.0F;
            }
            return;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.3F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;

        float amount = Math.min(1.0F, limbSwingAmount * 2.0F);
        if (iguana.isInWater()) {
            // It swims as a crocodile does, its legs back along its sides and its tail doing the work.
            LizardPoses.tuckBack(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg);
            LizardPoses.wave(ageInTicks * 0.45F, 0.32F, tail, tail1, tail2, tail3, tail4);
            body.yRot = Mth.sin(ageInTicks * 0.45F + 1.0F) * 0.1F;
        } else {
            LizardPoses.crawl(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, body, limbSwing * 1.5F, amount);
            LizardPoses.wave(limbSwing * 1.5F, 0.16F * amount, tail, tail1, tail2, tail3, tail4);
            tail.yRot += Mth.sin(ageInTicks * 0.03F) * 0.04F;
        }

        float rest = iguana.getRest(partialTick);
        if (rest > 0.0F) {
            // Flat out on its belly, its tail in a curve.
            body.y += 2.9F * rest;
            neck.xRot += 0.1F * rest;
            LizardPoses.flatten(rest, rightFrontUpper, leftFrontUpper, rightFrontLower, leftFrontLower, 0.45F, 0.2F);
            LizardPoses.flatten(rest, rightHindUpper, leftHindUpper, rightHindLower, leftHindLower, 0.3F, 0.0F);
            LizardPoses.curve(0.2F * rest, tail, tail1, tail2, tail3);
            tail.xRot += 0.06F * rest;
        }
        // It bobs its head, its dewlap spread.
        float show = iguana.getDewlap(partialTick);
        dewlap.yScale = 1.0F + 0.35F * show;
        dewlap.zScale = 1.0F + 0.1F * show;
        neck.xRot -= show * (0.25F + Mth.sin(ageInTicks * 0.9F) * 0.14F);
        // A sneeze jerks its whole head down.
        float sneeze = iguana.getSneeze(partialTick);
        head.xRot += 0.5F * sneeze;
        jaw.xRot += 0.3F * sneeze;
        float whip = iguana.getWhip(partialTick);
        if (whip > 0.0F) {
            body.yRot += 0.9F * whip;
            LizardPoses.curve(0.42F * whip, tail, tail1, tail2, tail3);
        }
        if (iguana.getVehicle() instanceof Player) {
            // Along somebody's shoulder, holding on, its tail down their back.
            body.x -= 11.0F;
            body.y -= 1.2F;
            tail.xRot = -0.75F;
            tail1.xRot = -0.4F;
            tail2.xRot = -0.2F;
        }
    }

    public static LayerDefinition createMarineLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A long body, wider at the hips, with a comb of spines all down its back.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-4.5F, -4.2F, -9.4F, 9.0F, 8.0F, 10.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                        .texOffs(86, 0).addBox(-4.5F, -3.9F, -0.4F, 9.0F, 8.0F, 10.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(0, 0).addBox(-3.5F, -5.0F, -8.4F, 7.0F, 2.0F, 17.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(28, 19).addBox(-3.5F, 3.35F, -7.6F, 7.0F, 1.0F, 15.0F, new CubeDeformation(-0.1F, -0.05F, -0.2F))
                        .texOffs(120, 64).addBox(-0.5F, -6.58F, -7.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.32F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -8.63F, -7.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.43F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -6.58F, -5.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.32F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -8.63F, -5.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.43F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -6.58F, -3.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.32F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -8.63F, -3.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.43F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -6.5525F, -1.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.3475F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -8.5525F, -1.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.4525F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -6.525F, 0.25F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -8.475F, 0.725F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -6.525F, 2.25F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -8.475F, 2.725F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -6.525F, 4.25F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -8.475F, 4.725F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -6.525F, 6.25F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -8.475F, 6.725F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F)),
                PartPose.offset(0.0F, 17.2F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 36).addBox(-3.5F, -3.6F, -6.0F, 7.0F, 7.0F, 8.0F, new CubeDeformation(-0.25F, -0.15F, -0.35F))
                        .texOffs(64, 51).addBox(-3.0F, -4.4F, -5.2F, 6.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                        .texOffs(120, 64).addBox(-0.5F, -5.825F, -4.75F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -7.775F, -4.275F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -5.935F, -2.95F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.265F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -8.085F, -2.475F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.385F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -5.935F, -1.15F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.05F, -0.215F, -0.1F))
                        .texOffs(118, 73).addBox(-0.5F, -8.085F, -0.675F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.09F, -0.335F, -0.425F))
                        .texOffs(120, 64).addBox(-0.5F, -5.88F, 0.65F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.05F, -0.27F, -0.1F))
                        .texOffs(118, 73).addBox(-0.5F, -7.93F, 1.125F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.09F, -0.38F, -0.425F)),
                PartPose.offsetAndRotation(0.0F, -1.5F, -8.6F, -0.16F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 51).addBox(-3.0F, -3.4F, -7.0F, 6.0F, 5.0F, 8.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(12, 64).addBox(-2.5F, -4.2F, -5.6F, 5.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(46, 64).addBox(-2.5F, -2.5F, -9.4F, 5.0F, 4.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(26, 73).addBox(-2.0F, -3.3F, -9.2F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -5.6F, 0.12F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(90, 51).addBox(-3.0F, 0.05F, -6.4F, 6.0F, 2.0F, 7.0F, new CubeDeformation(-0.3F, -0.05F, -0.2F))
                        .texOffs(10, 73).addBox(-2.5F, -0.15F, -8.6F, 5.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, 0.05F)),
                PartPose.offset(0.0F, 1.0F, -0.4F));
        // The flap under its chin that it shows off with.
        jaw.addOrReplaceChild("dewlap", CubeListBuilder.create()
                        .texOffs(50, 51).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 6.0F, new CubeDeformation(0.05F))
                        .texOffs(0, 73).addBox(-0.5F, 4.4F, 0.9F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 1.6F, -5.6F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The great round scale on its cheek.
            head.addOrReplaceChild(side + "cheek", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 64).addBox(left ? -0.3F : -0.7F, -1.25F, -1.8F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.05F, -0.2F)),
                    PartPose.offset(3.0F * out, 0.2F, -1.6F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(68, 73).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.45F, 0.0F, -0.4F))
                            .texOffs(0, 79).addBox(-1.0F, -1.7F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.2F, -0.15F, 0.0F)),
                    PartPose.offset(3.0F * out, -1.7F, -4.2F));
        }
        head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(10, 79).addBox(-0.5F, -1.085F, -1.95F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.315F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -2.235F, -1.475F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.335F, -0.475F))
                        .texOffs(10, 79).addBox(-0.5F, -1.36F, 0.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.04F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -3.01F, 0.525F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.11F, -0.475F)),
                PartPose.offset(0.0F, -3.4F, -1.0F));
        // More than half of it is tail.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(72, 19).addBox(-2.5F, -3.0F, -0.75F, 5.0F, 6.0F, 10.0F, new CubeDeformation(0.0F, -0.1F, -0.25F))
                        .texOffs(0, 19).addBox(-2.0F, -3.5F, -0.8F, 4.0F, 7.0F, 10.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                        .texOffs(120, 64).addBox(-0.5F, -5.225F, 0.85F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.375F, -0.15F))
                        .texOffs(118, 73).addBox(-0.5F, -7.175F, 1.325F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.14F, -0.475F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -5.17F, 2.85F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.43F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -6.52F, 3.325F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.02F, -0.475F))
                        .texOffs(120, 64).addBox(-0.5F, -5.115F, 4.85F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.485F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -6.365F, 5.325F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.065F, -0.475F))
                        .texOffs(10, 79).addBox(-0.5F, -4.56F, 6.85F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.04F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -6.21F, 7.325F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.11F, -0.475F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, 8.4F, -0.12F, 0.0F, 0.0F));
        PartDefinition tail1 = tail.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(30, 36).addBox(-2.0F, -2.5F, -0.75F, 4.0F, 5.0F, 10.0F, new CubeDeformation(-0.1F, 0.0F, -0.25F))
                        .texOffs(102, 19).addBox(-1.5F, -3.0F, -0.8F, 3.0F, 6.0F, 10.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F))
                        .texOffs(10, 79).addBox(-0.5F, -4.105F, 0.85F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.095F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -5.655F, 1.325F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.155F, -0.475F))
                        .texOffs(10, 79).addBox(-0.5F, -4.0775F, 3.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.1225F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -5.5775F, 3.525F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.1775F, -0.475F))
                        .texOffs(10, 79).addBox(-0.5F, -4.05F, 5.45F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.15F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -5.5F, 5.925F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.2F, -0.475F))
                        .texOffs(10, 79).addBox(-0.5F, -3.995F, 7.45F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.205F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -5.345F, 7.925F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.245F, -0.475F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 8.7F, -0.08F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(58, 36).addBox(-1.5F, -2.5F, -0.75F, 3.0F, 5.0F, 10.0F, new CubeDeformation(-0.1F, -0.3F, -0.25F))
                        .texOffs(10, 79).addBox(-0.5F, -3.6125F, 1.05F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.2875F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -4.8125F, 1.525F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.3125F, -0.475F))
                        .texOffs(10, 79).addBox(-0.5F, -3.585F, 3.65F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.315F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -4.735F, 4.125F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.335F, -0.475F))
                        .texOffs(10, 79).addBox(-0.5F, -3.53F, 6.25F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.37F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -4.58F, 6.725F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.38F, -0.475F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 8.7F, 0.02F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(84, 36).addBox(-1.0F, -2.0F, -0.75F, 2.0F, 4.0F, 10.0F, new CubeDeformation(0.0F, -0.2F, -0.25F))
                        .texOffs(10, 79).addBox(-0.5F, -3.0475F, 1.35F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.4525F, -0.15F))
                        .texOffs(16, 79).addBox(-0.5F, -3.9475F, 1.825F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, -0.4475F, -0.475F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 8.7F, 0.08F, 0.0F, 0.0F));
        tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(28, 51).addBox(-1.0F, -1.5F, -0.75F, 2.0F, 3.0F, 9.0F, new CubeDeformation(-0.35F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 8.7F, 0.08F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its legs stick out sideways and bend down at the elbow and the knee.
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left),
                    PartPose.offset(3.9F * out, 0.6F, -5.8F));
            PartDefinition frontUpper = frontLeg.addOrReplaceChild(side + "front_upper", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 51).addBox(-1.5F, -1.2F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.25F, -0.35F * out, -0.95F * out));
            PartDefinition frontLower = frontUpper.addOrReplaceChild(side + "front_lower", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 64).addBox(-1.5F, -0.75F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.45F, -0.15F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, 4.3F, 0.0F, -0.55F, 0.0F, 0.85F * out));
            frontLower.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 73).addBox(-2.0F, -0.725F, -1.0F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.425F, -0.3F))
                            .texOffs(78, 73).addBox(left ? 0.69F : -1.69F, -0.05F, -2.8F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.14F, -0.05F, -0.25F))
                            .texOffs(88, 73).addBox(left ? -0.26F : -0.74F, -0.03F, -3.3F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.14F, -0.05F, -0.25F))
                            .texOffs(98, 73).addBox(left ? -1.21F : 0.21F, -0.01F, -3.2F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.19F, -0.1F, -0.3F))
                            .texOffs(108, 73).addBox(left ? -2.16F : 1.16F, 0.01F, -2.7F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.19F, -0.1F, -0.3F))
                            .texOffs(124, 0).addBox(left ? 0.69F : -1.69F, 0.05F, -3.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 2).addBox(left ? -0.26F : -0.74F, 0.05F, -3.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 4).addBox(left ? -1.21F : 0.21F, 0.05F, -3.8F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 6).addBox(left ? -2.16F : 1.16F, 0.05F, -3.3F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 3.4F, -0.1F, 0.677F, -0.047F * out, -0.001F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left),
                    PartPose.offset(3.8F * out, 0.8F, 6.2F));
            PartDefinition hindUpper = hindLeg.addOrReplaceChild(side + "hind_upper", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 36).addBox(-2.0F, -1.45F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, -0.05F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.5F, 0.1F * out, -1.15F * out));
            PartDefinition hindLower = hindUpper.addOrReplaceChild(side + "hind_lower", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 64).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 4.9F, 0.0F, 0.75F, 0.0F, 1.0F * out));
            hindLower.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 73).addBox(-2.0F, -0.725F, -1.0F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.425F, -0.3F))
                            .texOffs(72, 64).addBox(left ? 0.69F : -1.69F, -0.05F, -3.825F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.14F, -0.05F, -0.155F))
                            .texOffs(84, 64).addBox(left ? -0.26F : -0.74F, -0.03F, -4.325F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.14F, -0.05F, -0.155F))
                            .texOffs(96, 64).addBox(left ? -1.21F : 0.21F, -0.01F, -4.225F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.19F, -0.1F, -0.205F))
                            .texOffs(108, 64).addBox(left ? -2.16F : 1.16F, 0.01F, -3.725F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.19F, -0.1F, -0.205F))
                            .texOffs(124, 8).addBox(left ? 0.69F : -1.69F, 0.05F, -4.835F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 10).addBox(left ? -0.26F : -0.74F, 0.05F, -5.335F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 12).addBox(left ? -1.21F : 0.21F, 0.05F, -5.235F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F))
                            .texOffs(124, 14).addBox(left ? -2.16F : 1.16F, 0.05F, -4.735F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.29F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 3.9F, -0.1F, -0.839F, -0.668F * out, 0.792F * out));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }
}
