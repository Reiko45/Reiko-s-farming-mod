package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.downunder.TasmanianDevilEntity;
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
 * A Tasmanian devil: a small black barrel with a white bar on its chest, an enormous head, thin pink ears and jaws that open wider than
 * seems right. It lopes with its back end bouncing, eats with both feet on its dinner, sleeps in a heap with its nose under its paw, and
 * when it's really cross it goes round and round. Texture 128x64.
 */
public class TasmanianDevilModel extends HierarchicalModel<TasmanianDevilEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("tasmanian_devil"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.5F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart jaw;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontPaw;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontPaw;
    private final ModelPart rightHindLeg;
    private final ModelPart rightHindPaw;
    private final ModelPart leftHindLeg;
    private final ModelPart leftHindPaw;
    private final ModelPart tail;
    private final ModelPart tailTip;

    public TasmanianDevilModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.jaw = head.getChild("jaw");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.rightFrontPaw = rightFrontLeg.getChild("right_front_paw");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.leftFrontPaw = leftFrontLeg.getChild("left_front_paw");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.rightHindPaw = rightHindLeg.getChild("right_hind_paw");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.leftHindPaw = leftHindLeg.getChild("left_hind_paw");
        this.tail = body.getChild("tail");
        this.tailTip = tail.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A stocky black body with a white flash across the rump.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -4.7F, -7.4F, 9.0F, 9.0F, 8.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(76, 0).addBox(-4.0F, -4.3F, 0.1F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F))
                        .texOffs(34, 0).addBox(-3.5F, -5.4F, -6.8F, 7.0F, 2.0F, 14.0F, new CubeDeformation(-0.3F, -0.4F, -0.2F))
                        .texOffs(30, 17).addBox(-3.5F, 3.55F, -6.0F, 7.0F, 1.0F, 12.0F, new CubeDeformation(-0.3F, -0.05F, 0.0F)),
                PartPose.offset(0.0F, 16.2F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(68, 17).addBox(-4.0F, -3.5F, -2.8F, 8.0F, 7.0F, 4.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, -0.6F, -6.6F));
        // Its head is a quarter of it, and most of that is jaw.
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-4.0F, -4.1F, -6.0F, 8.0F, 7.0F, 7.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(86, 31).addBox(-3.5F, -4.4F, -5.3F, 7.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(0, 31).addBox(-4.5F, -1.2F, -4.2F, 9.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(108, 17).addBox(-2.5F, -1.4F, -10.3F, 5.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F))
                        .texOffs(60, 40).addBox(-2.0F, -2.0F, -9.8F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(92, 40).addBox(-1.5F, -2.15F, -10.8F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.35F, -0.25F, 0.0F))
                        .texOffs(122, 43).addBox(-2.35F, 1.35F, -10.15F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.15F, -0.15F))
                        .texOffs(0, 47).addBox(1.35F, 1.35F, -10.15F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.15F, -0.15F))
                        .texOffs(116, 25).addBox(-2.5F, 1.375F, -8.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.125F, -0.15F))
                        .texOffs(120, 25).addBox(1.5F, 1.375F, -8.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.125F, -0.15F))
                        .texOffs(124, 25).addBox(-2.5F, 1.375F, -7.85F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.125F, -0.15F))
                        .texOffs(68, 28).addBox(1.5F, 1.375F, -7.85F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.125F, -0.15F))
                        .texOffs(72, 28).addBox(-2.5F, 1.375F, -6.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.125F, -0.15F))
                        .texOffs(76, 28).addBox(1.5F, 1.375F, -6.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.125F, -0.15F))
                        .texOffs(80, 28).addBox(-1.27F, 1.3F, -10.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.32F, -0.2F, -0.3F))
                        .texOffs(84, 28).addBox(-0.75F, 1.3F, -10.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.32F, -0.2F, -0.3F))
                        .texOffs(88, 28).addBox(-0.23F, 1.3F, -10.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.32F, -0.2F, -0.3F))
                        .texOffs(92, 28).addBox(0.29F, 1.3F, -10.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.32F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -7.4F, 0.1F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Big thin ears, pink where the light comes through them.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 11).addBox(-2.0F, -2.55F, -0.5F, 4.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F, -0.05F, 0.0F))
                            .texOffs(108, 25).addBox(-1.5F, -3.35F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.08F)),
                    PartPose.offsetAndRotation(2.9F * out, -3.7F, -1.8F, 0.0F, -0.3F * out, 0.35F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 40).addBox(left ? 0.0F : -3.4F, -1.4F, 0.0F, 3.4F, 3.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, 0.2F, -8.4F, 0.0F, -0.5F * out, 0.0F));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-3.0F, -0.15F, -4.3F, 6.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.15F, -0.3F))
                        .texOffs(22, 40).addBox(-2.5F, -0.28F, -8.4F, 5.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.15F, 0.15F))
                        .texOffs(4, 47).addBox(-1.95F, -1.55F, -8.4F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.3F, -0.2F))
                        .texOffs(8, 47).addBox(0.95F, -1.55F, -8.4F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.3F, -0.2F))
                        .texOffs(96, 28).addBox(-2.15F, -0.75F, -7.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.15F, -0.15F))
                        .texOffs(100, 28).addBox(1.15F, -0.75F, -7.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.15F, -0.15F))
                        .texOffs(104, 28).addBox(-2.15F, -0.75F, -6.25F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.15F, -0.15F))
                        .texOffs(108, 28).addBox(1.15F, -0.75F, -6.25F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.15F, -0.15F))
                        .texOffs(112, 28).addBox(-2.15F, -0.75F, -5.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.15F, -0.15F))
                        .texOffs(116, 28).addBox(1.15F, -0.75F, -5.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.15F, -0.15F))
                        .texOffs(42, 40).addBox(-1.5F, -0.6F, -7.6F, 3.0F, 1.0F, 6.0F, new CubeDeformation(-0.4F, -0.25F, 0.0F)),
                PartPose.offset(0.0F, 1.6F, -1.6F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its front legs are the longer pair: it goes along like a seesaw.
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 17).addBox(-2.0F, -2.3F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F))
                            .texOffs(62, 31).addBox(-1.5F, 2.7F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(3.2F * out, 0.6F, -4.6F, 0.0F, 0.0F, -0.06F * out));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 31).addBox(-1.5F, -0.65F, -2.6F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.25F, -0.3F))
                            .texOffs(108, 40).addBox(left ? 0.57F : -1.57F, 0.25F, -3.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F, -0.2F, -0.4F))
                            .texOffs(114, 40).addBox(left ? -0.15F : -0.85F, 0.25F, -3.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F, -0.2F, -0.4F))
                            .texOffs(120, 40).addBox(left ? -0.87F : -0.13F, 0.25F, -3.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F, -0.2F, -0.4F))
                            .texOffs(92, 43).addBox(left ? -1.59F : 0.59F, 0.25F, -3.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F, -0.2F, -0.4F)),
                    PartPose.offset(0.0F, 6.6F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 0).addBox(left ? -1.9F : -2.1F, -2.7F, -2.5F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F))
                            .texOffs(74, 31).addBox(-1.5F, 2.3F, -0.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.25F)),
                    PartPose.offset(2.9F * out, 1.0F, 5.4F));
            hindLeg.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 40).addBox(-1.5F, -0.65F, -2.6F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.25F, -0.3F))
                            .texOffs(98, 43).addBox(left ? 0.57F : -1.57F, 0.25F, -3.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F, -0.2F, -0.4F))
                            .texOffs(104, 43).addBox(left ? -0.15F : -0.85F, 0.25F, -3.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F, -0.2F, -0.4F))
                            .texOffs(110, 43).addBox(left ? -0.87F : -0.13F, 0.25F, -3.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F, -0.2F, -0.4F))
                            .texOffs(116, 43).addBox(left ? -1.59F : 0.59F, 0.25F, -3.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F, -0.2F, -0.4F)),
                    PartPose.offset(0.0F, 6.2F, 0.6F));
        }
        // A fat tail is a well-fed devil.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(28, 31).addBox(-2.0F, -1.5F, -0.6F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 7.6F, -0.55F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(46, 31).addBox(-1.5F, -1.5F, -0.4F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.35F, -0.4F))
                        .texOffs(108, 11).addBox(-1.0F, -1.0F, 3.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 3.9F, 0.12F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(TasmanianDevilEntity devil, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.2F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float partialTick = ageInTicks - devil.tickCount;
        if (devil.isAsleep()) {
            // Flat on its belly, its nose tucked round beside its feet.
            body.y += 3.7F;
            body.yScale = 1.0F + Mth.sin(ageInTicks * 0.06F) * 0.02F;
            head.x += 1.2F;
            head.y += 2.0F;
            head.xRot += 0.25F;
            head.yRot = -0.55F;
            tail.yRot = 0.9F;
            tail.xRot += 0.25F;
            tailTip.yRot = 0.6F;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg}) {
                leg.y += 1.6F;
                leg.xRot = -1.45F;
            }
            for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg}) {
                leg.y += 0.6F;
                leg.xRot = -1.3F;
            }
            for (ModelPart paw : new ModelPart[] {rightFrontPaw, leftFrontPaw, rightHindPaw, leftHindPaw}) {
                paw.xRot = 1.2F;
            }
            return;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.8F;
        // The hind legs go nearly together, and its rump goes up and down with them.
        float amount = Math.min(1.0F, limbSwingAmount * 1.3F);
        float stride = limbSwing * 1.1F;
        rightHindLeg.xRot = Mth.cos(stride) * 0.95F * amount;
        leftHindLeg.xRot = Mth.cos(stride + 0.7F) * 0.95F * amount;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 0.85F * amount;
        leftFrontLeg.xRot = Mth.cos(stride + Mth.PI + 0.7F) * 0.85F * amount;
        body.xRot = Mth.sin(stride) * 0.09F * amount;
        tail.yRot = Mth.sin(ageInTicks * 0.08F) * 0.12F;
        if (devil.isEating()) {
            // Head down, tearing at it.
            head.y += 3.6F;
            head.xRot += 0.55F + Mth.sin(ageInTicks * 0.8F) * 0.12F;
            head.zRot = Mth.sin(ageInTicks * 0.4F) * 0.15F;
            jaw.xRot = 0.25F + Mth.sin(ageInTicks * 0.8F) * 0.25F;
        }
        float gape = devil.getGape(partialTick);
        if (gape > 0.0F) {
            jaw.xRot = gape * (1.0F + Mth.sin(ageInTicks * 1.6F) * 0.06F);
            head.xRot -= 0.35F * gape;
            rightEar.xRot -= 0.5F * gape;
            leftEar.xRot -= 0.5F * gape;
        }
        root.yRot += devil.getSpin(partialTick) * Mth.DEG_TO_RAD;
    }
}
