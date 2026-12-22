package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.highland.ChinchillaEntity;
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
 * A chinchilla: a ball of plush with great round ears, whiskers as long as itself and a bushy tail that curls up behind. It sits up and works its
 * nose; bounds along on its hind legs, stretched out going up and bunched up coming down; sleeps in a heap with its tail round it; and
 * rolls over and over in a dust bath. Texture 128x64.
 */
public class ChinchillaModel extends HierarchicalModel<ChinchillaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("chinchilla"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.42F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightWhiskers;
    private final ModelPart leftWhiskers;
    private final ModelPart jaw;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart rightFoot;
    private final ModelPart leftLeg;
    private final ModelPart leftFoot;
    private final ModelPart tail;
    private final ModelPart tailTip;

    public ChinchillaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightWhiskers = head.getChild("right_whiskers");
        this.leftWhiskers = head.getChild("left_whiskers");
        this.jaw = head.getChild("jaw");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
        this.rightLeg = body.getChild("right_leg");
        this.rightFoot = rightLeg.getChild("right_foot");
        this.leftLeg = body.getChild("left_leg");
        this.leftFoot = leftLeg.getChild("left_foot");
        this.tail = body.getChild("tail");
        this.tailTip = tail.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -6.0F, -4.4F, 10.0F, 11.0F, 10.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(42, 21).addBox(-4.0F, -7.1F, -3.2F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(0, 21).addBox(-4.0F, -4.6F, -6.4F, 8.0F, 9.0F, 3.0F)
                        .texOffs(22, 21).addBox(-4.0F, -4.6F, 4.8F, 8.0F, 9.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(0.0F, 17.8F, 1.6F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-4.0F, -4.1F, -5.2F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F))
                        .texOffs(0, 33).addBox(-3.5F, -4.8F, -4.2F, 7.0F, 2.0F, 6.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(26, 33).addBox(-2.5F, -0.4F, -7.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, -5.0F, 0.05F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 21).addBox(left ? -2.8F : -3.2F, -5.2F, -0.45F, 6.0F, 6.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.05F))
                            .texOffs(62, 16).addBox(left ? -1.8F : -2.2F, -5.6F, -0.45F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.07F, 0.07F, 0.02F)),
                    PartPose.offsetAndRotation(2.9F * out, -3.0F, 0.8F, -0.12F, -0.42F * out, 0.5F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Three long whiskers a side.
            PartDefinition whiskers = head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 14).addBox(left ? 0.0F : -7.0F, -0.39F, -0.39F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.39F, -0.39F)),
                    PartPose.offsetAndRotation(1.9F * out, 1.2F, -5.8F, 0.0F, -0.5F * out, 0.0F));
            whiskers.addOrReplaceChild(side + "whisker_up", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 14).addBox(left ? -0.3F : -6.7F, -0.39F, -0.39F, 7.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.39F, -0.39F)),
                    PartPose.offsetAndRotation(0.0F, -0.3F, 0.0F, 0.0F, -0.1F * out, -0.32F * out));
            whiskers.addOrReplaceChild(side + "whisker_down", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 14).addBox(left ? -0.3F : -6.7F, -0.39F, -0.39F, 7.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.39F, -0.39F)),
                    PartPose.offsetAndRotation(0.0F, 0.4F, 0.0F, 0.0F, 0.1F * out, 0.32F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(40, 16).addBox(-1.5F, -0.8F, -1.7F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 2.6F, -5.2F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = body.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 33).addBox(-1.0F, -1.1F, -1.6F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.07F, -0.23F, -0.33F)),
                    PartPose.offset(2.7F * out, 2.4F, -4.8F));
            arm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 16).addBox(-1.0F, -0.4F, -1.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F)),
                    PartPose.offset(0.0F, 2.4F, -0.2F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The big hind legs it bounds on.
            PartDefinition leg = body.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 0).addBox(left ? -1.7F : -2.3F, -3.8F, -3.8F, 4.0F, 7.0F, 7.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F)),
                    PartPose.offset(3.8F * out, 2.4F, 2.4F));
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 21).addBox(-1.5F, -0.4F, -5.5F, 3.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                    PartPose.offset(0.2F * out, 2.8F, 0.4F));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(74, 21).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, 5.4F, 0.55F, 0.0F, 0.0F));
        // The brush at the end of its tail, carried up in a curl.
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-2.5F, -2.5F, -0.7F, 5.0F, 5.0F, 8.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                        .texOffs(52, 33).addBox(-2.0F, -1.9F, 6.4F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.5F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ChinchillaEntity chinchilla, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale and visibility alone.
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        // One that has slipped its fur is a good deal thinner for it.
        float plump = chinchilla.isFurry() || young ? 1.0F : 0.86F;
        body.xScale = plump;
        body.yScale = plump;
        float age = ageInTicks + chinchilla.getId() * 13.0F;
        float sniff = Mth.sin(age * 0.9F) * Math.max(0.0F, Mth.sin(age * 0.06F));
        for (ModelPart whisker : new ModelPart[] {rightWhiskers, leftWhiskers}) {
            whisker.xRot += sniff * 0.12F;
            whisker.zRot += sniff * 0.06F;
        }
        if (chinchilla.isBathing()) {
            roll(ageInTicks);
            return;
        }
        if (chinchilla.isAsleep()) {
            sleep(age);
            return;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        rightEar.zRot += Mth.sin(age * 0.05F) * 0.1F;
        leftEar.zRot -= Mth.sin(age * 0.043F + 1.0F) * 0.1F;
        tailTip.yRot = Mth.sin(age * 0.07F) * 0.18F;
        float bound = chinchilla.bound();
        float moving = Math.min(1.0F, limbSwingAmount * 1.4F);
        if (bound != 0.0F) {
            // Stretched out on the way up, and its feet reaching for the ground on the way down.
            body.xRot = -0.5F * bound;
            rightLeg.xRot = 0.9F * bound;
            leftLeg.xRot = 0.9F * bound;
            rightFoot.xRot = 0.7F * Math.max(0.0F, bound);
            leftFoot.xRot = 0.7F * Math.max(0.0F, bound);
            rightArm.xRot = -0.8F * bound;
            leftArm.xRot = -0.8F * bound;
            tail.xRot -= 0.3F * bound;
            rightEar.xRot += 0.35F * Math.abs(bound);
            leftEar.xRot += 0.35F * Math.abs(bound);
            return;
        }
        float hop = Mth.sin(limbSwing * 1.7F);
        body.xRot = hop * 0.16F * moving;
        body.y -= Math.max(0.0F, hop) * 1.6F * moving;
        rightLeg.xRot = -hop * 0.5F * moving;
        leftLeg.xRot = rightLeg.xRot;
        rightArm.xRot = hop * 0.6F * moving;
        leftArm.xRot = rightArm.xRot;
        // Now and then it sits up, with its hands held in front of it.
        float up = Mth.clamp(Mth.sin(age * 0.017F) * 4.0F - 1.8F, 0.0F, 1.0F) * (1.0F - Math.min(1.0F, moving * 6.0F));
        body.xRot -= 0.35F * up;
        body.y -= 0.6F * up;
        body.z += 0.6F * up;
        head.xRot += 0.35F * up;
        rightLeg.xRot += 0.35F * up;
        leftLeg.xRot += 0.35F * up;
        rightArm.xRot -= (0.7F + sniff * 0.2F) * up;
        leftArm.xRot -= (0.7F - sniff * 0.2F) * up;
        tail.xRot += 0.3F * up;
        jaw.xRot = Math.max(0.0F, Mth.sin(age * 0.8F)) * 0.2F * up;
    }

    /** Over and over in the dust, with everything kicking. */
    private void roll(float age) {
        float spin = age * 0.42F;
        body.zRot = spin;
        body.y += 0.4F;
        body.x = Mth.sin(spin * 0.5F) * 2.5F;
        float kick = Mth.sin(age * 1.3F) * 0.5F;
        rightLeg.xRot = kick;
        leftLeg.xRot = -kick;
        rightArm.xRot = -0.4F - kick;
        leftArm.xRot = -0.4F + kick;
        rightEar.xRot += 0.5F;
        leftEar.xRot += 0.5F;
        tail.yRot = Mth.sin(age * 0.6F) * 0.5F;
    }

    private void sleep(float age) {
        float breath = 1.0F + Mth.sin(age * 0.08F) * 0.015F;
        body.xScale *= breath;
        body.yScale *= breath;
        head.y += 2.4F;
        head.z += 1.4F;
        head.xRot = 0.5F;
        rightEar.xRot += 0.6F;
        leftEar.xRot += 0.6F;
        tail.yRot = 1.1F;
        tail.xRot = 0.1F;
        tailTip.yRot = 1.3F;
        tailTip.xRot = 0.0F;
    }
}
