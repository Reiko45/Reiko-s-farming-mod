package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.southwilds.PeccaryEntity;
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
 * A peccary: a small, high-backed, bristly thing on thin legs that's very nearly a pig, with a pale collar. It roots about with its nose, wallows in
 * mud, and when there's something to stand up to, puts up its bristles and clacks its tusks at it. Texture 128x64.
 */
public class PeccaryModel extends PartsModel<PeccaryEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("peccary"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.68F;

    private final Posture graze;
    private final Posture stand;
    private final Posture wallow;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart jaw;
    private final ModelPart snout;
    private final ModelPart mane;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontHoof;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontHoof;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public PeccaryModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.jaw = head.getChild("jaw");
        this.snout = head.getChild("snout");
        this.mane = body.getChild("mane");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.rightFrontHoof = rightFrontLeg.getChild("right_front_hoof");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.leftFrontHoof = leftFrontLeg.getChild("left_front_hoof");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.graze = new Posture(this).move("head", 0.0F, 2.6F, -0.2F, 0.62F, 0.0F, 0.0F).turn("body", 0.06F, 0.0F, 0.0F);
        this.stand = new Posture(this).move("head", 0.0F, 0.8F, 0.0F, 0.12F, 0.0F, 0.0F);
        this.wallow = new Posture(this).move("body", 0.0F, 6.4F, 0.0F, 0.0F, 0.0F, 0.18F).move("head", 0.0F, 0.4F, 0.0F, -0.1F, 0.0F, 0.0F)
                .move("front_leg", -0.8F, 6.6F, 0.0F, -1.25F, 0.3F, 0.0F).move("hind_leg", -0.8F, 6.6F, 0.0F, -1.3F, 0.25F, 0.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -5.6F, -7.9F, 10.0F, 11.0F, 9.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(38, 0).addBox(-4.5F, -5.0F, -0.0F, 9.0F, 10.0F, 9.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(104, 0).addBox(-4.0F, -4.5F, -9.3F, 8.0F, 9.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                        .texOffs(54, 20).addBox(-3.5F, -4.1F, 7.7F, 7.0F, 8.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                        .texOffs(74, 15).addBox(-1.5F, -5.5F, 5.8F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.365F, 0.035F, -0.165F)),
                PartPose.offset(0.0F, 11.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-4.0F, -4.3F, -4.3F, 8.0F, 8.0F, 7.0F, new CubeDeformation(-0.065F, -0.265F, -0.265F))
                        .texOffs(0, 31).addBox(-3.0F, -5.1F, -3.1F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -7.4F, 0.12F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 15).addBox(left ? -1.3F : -1.7F, -2.05F, -0.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.35F, 0.0F))
                            .texOffs(120, 12).addBox(left ? -0.8F : -1.2F, -2.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(3.0F * out, -3.6F, 0.2F, 0.1F, -0.35F * out, 0.3F * out));
        }
        // Straight tusks, and the lower pair run up against the upper: that is what it clacks.
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(72, 20).addBox(-2.0F, -0.35F, -5.4F, 4.0F, 2.0F, 7.0F, new CubeDeformation(-0.1F, -0.15F, 0.0F))
                        .texOffs(104, 12).addBox(-2.1F, -1.65F, -4.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.15F, -0.1F))
                        .texOffs(108, 12).addBox(1.1F, -1.65F, -4.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.15F, -0.1F)),
                PartPose.offset(0.0F, 2.3F, -3.0F));
        head.addOrReplaceChild("snout", CubeListBuilder.create()
                        .texOffs(94, 20).addBox(-2.5F, -2.6F, -3.4F, 5.0F, 5.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(112, 20).addBox(-2.0F, -1.8F, -6.8F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.03F, -0.23F, -0.13F))
                        .texOffs(58, 31).addBox(-2.0F, -2.1F, -7.9F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F))
                        .texOffs(112, 12).addBox(-2.3F, 1.2F, -6.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.1F))
                        .texOffs(116, 12).addBox(1.3F, 1.2F, -6.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 0.4F, -3.6F));
        // Bristles down its back, that stand up when it means it.
        body.addOrReplaceChild("mane", CubeListBuilder.create()
                        .texOffs(32, 20).addBox(-2.0F, -2.2F, -0.7F, 4.0F, 3.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                        .texOffs(24, 31).addBox(-1.5F, -1.5F, 5.8F, 3.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, -5.0F, -5.6F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(94, 15).addBox(-1.0F, -0.6F, -0.4F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, 9.2F, 0.5F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 20).addBox(left ? -1.95F : -2.05F, -2.5F, -1.95F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.45F, -0.3F, -0.15F))
                            .texOffs(42, 31).addBox(-1.0F, 3.6F, -0.9F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.05F)),
                    PartPose.offset(2.8F * out, 14.2F, -5.2F));
            frontLeg.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 31).addBox(-1.5F, -0.2F, -1.8F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                    PartPose.offset(0.0F, 8.2F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 20).addBox(left ? -1.95F : -2.05F, -2.5F, -1.95F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.45F, -0.3F, -0.15F))
                            .texOffs(50, 31).addBox(-1.0F, 3.6F, -0.9F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.05F)),
                    PartPose.offset(2.7F * out, 14.2F, 5.8F));
            hindLeg.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 31).addBox(-1.5F, -0.2F, -1.8F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                    PartPose.offset(0.0F, 8.2F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(PeccaryEntity peccary, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        float age = ageInTicks + peccary.getId() * 27.0F;
        float moving = Math.min(1.0F, limbSwingAmount);
        float wallowing = peccary.getWallow(partialTick);
        float up = 1.0F - wallowing;
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, moving * up, 1.0F, 0.95F);
        rightFrontHoof.xRot = Math.max(0.0F, Mth.sin(limbSwing + Mth.PI)) * 0.8F * moving * up;
        leftFrontHoof.xRot = Math.max(0.0F, Mth.sin(limbSwing)) * 0.8F * moving * up;
        body.y -= Math.abs(Mth.sin(limbSwing)) * 0.5F * moving * up;
        float rooting = peccary.getHeadDown(partialTick) * up;
        graze.apply(rooting);
        snout.xRot += Mth.sin(age * 0.6F) * 0.1F * (0.3F + rooting);
        jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.55F)) * 0.18F * rooting;
        // Every bristle on end, and its tusks going like castanets.
        float bristles = Math.max(peccary.getBristles(partialTick), peccary.getWarning(partialTick));
        stand.apply(bristles * up);
        mane.yScale = 1.0F + 1.1F * bristles;
        mane.xScale = 1.0F + 0.25F * bristles;
        if (peccary.isClacking()) {
            jaw.xRot += Math.abs(Mth.sin(age * 1.7F)) * 0.36F;
            head.zRot += Mth.sin(age * 0.9F) * 0.04F;
        }
        float blow = peccary.getBlow(partialTick);
        head.xRot += Mth.sin(blow * Mth.PI) * -0.7F;
        jaw.xRot += blow * 0.4F;
        wallow.apply(wallowing);
        float roll = Mth.sin(age * 0.16F) * 0.35F * wallowing;
        body.zRot += roll;
        rightFrontLeg.xRot += Mth.sin(age * 0.32F) * 0.3F * wallowing;
        leftHindLeg.xRot -= Mth.sin(age * 0.32F) * 0.3F * wallowing;
        rightEar.zRot += Math.max(0.0F, Mth.sin(age * 0.07F) - 0.8F) * 1.8F;
        leftEar.zRot -= Math.max(0.0F, Mth.sin(age * 0.061F + 2.0F) - 0.8F) * 1.8F;
        look(head, netHeadYaw * 0.7F * (1.0F - rooting) * up, headPitch * 0.6F * (1.0F - rooting) * up);
    }
}
