package io.github.reiko45.reikosfarming.client;


import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtleEntity;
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
 * A pond turtle, shared by the painted turtle, the red-eared slider and the snapping turtle (their skins, and the snapper's
 * bigger head and long tail, tell them apart): a shell stepped up into a dome, a head on a neck that stretches out, four
 * stubby clawed legs and a short tail. The snapper's saw-toothed keels, hooked beak and long tail are there on all three,
 * but only its own skin has anything drawn on them.
 *
 * <p>Walking, its legs swing in turn; swimming, they paddle. Basking in the sun it lies with its plastron down on the log,
 * its neck stretched out and head raised, and its legs splayed out to the sides, the hind feet turned up to the warmth.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z.
 */
public class PondTurtleModel extends HierarchicalModel<PondTurtleEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pond_turtle"), "main");

    /** How far a basking turtle sinks down, its shell on the log: the height of its legs. */
    private static final float BASK_DROP = 1.5F;

    private final ModelPart root;
    private final ModelPart shell;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public PondTurtleModel(ModelPart root) {
        this.root = root;
        this.shell = root.getChild("shell");
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("shell", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.3333F, -1.7667F, -4.8333F, 6.6667F, 1.3333F, 9.6667F, new CubeDeformation(-0.0333F, -0.0167F, -0.0333F))
                        .texOffs(30, 11).addBox(-4.3333F, -1.7167F, -3.5F, 8.6667F, 1.3333F, 7.0F, new CubeDeformation(-0.0833F, -0.0167F, 0.05F))
                        .texOffs(33, 0).addBox(-3.0F, -0.65F, -4.1667F, 6.0F, 1.0F, 8.3333F, new CubeDeformation(0.0F, -0.05F, -0.0667F))
                        .texOffs(0, 11).addBox(-3.5F, -2.45F, -3.8333F, 7.0F, 1.0F, 7.6667F, new CubeDeformation(-0.1F, -0.05F, -0.0333F))
                        .texOffs(12, 20).addBox(-2.8333F, -3.05F, -3.0F, 5.6667F, 1.0F, 6.0F, new CubeDeformation(-0.0333F, -0.1F, 0.0F))
                        .texOffs(32, 28).addBox(-1.8333F, -3.3833F, -2.0F, 3.6667F, 0.6667F, 4.0F, new CubeDeformation(-0.0333F, -0.0333F, 0.0F))
                        .texOffs(0, 20).addBox(0.0F, -4.1F, -2.8F, 0.0F, 1.2F, 6.0F, SIDE_FACE)
                        .texOffs(36, 20).addBox(-1.9F, -3.7F, -2.4F, 0.0F, 1.0F, 5.4F, SIDE_FACE)
                        .texOffs(48, 20).addBox(1.9F, -3.7F, -2.4F, 0.0F, 1.0F, 5.4F, SIDE_FACE)
                        .texOffs(33, 10).addBox(-3.0F, -1.5F, 4.6F, 6.0F, 0.0F, 1.0F, FLAT_FACE),
                PartPose.offset(0.0F, 22.5F, 0.0F));
        parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(22, 28).addBox(-1.0F, -0.85F, -1.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.1F, -0.05F, -0.0F))
                        .texOffs(10, 28).addBox(-1.5F, -1.2167F, -3.7833F, 3.0F, 2.3333F, 2.6667F, new CubeDeformation(-0.05F, 0.0333F, 0.0167F))
                        .texOffs(40, 34).addBox(-1.0F, -1.4833F, -3.4F, 2.0F, 0.6667F, 2.0F, new CubeDeformation(0.0F, -0.1333F, -0.1F))
                        .texOffs(57, 28).addBox(-1.0F, -1.0F, -4.4F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.15F, 0.0F))
                        .texOffs(60, 24).addBox(-0.6667F, -1.0333F, -4.5833F, 1.3333F, 0.6667F, 0.6667F, new CubeDeformation(-0.1167F, -0.0833F, -0.0833F))
                        .texOffs(60, 20).addBox(-0.5F, -0.1F, -4.7833F, 1.0F, 1.0F, 0.6667F, new CubeDeformation(-0.15F, -0.1F, -0.1333F)),
                PartPose.offset(0.0F, 21.5F, -3.5F));
        PartDefinition tail = parts.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(48, 34).addBox(-0.5F, -0.45F, -0.5333F, 1.0F, 1.0F, 1.6667F, new CubeDeformation(-0.05F, -0.05F, -0.1333F))
                        .texOffs(60, 22).addBox(-0.3333F, -0.2833F, 0.9F, 0.6667F, 0.6667F, 1.0F, new CubeDeformation(-0.0533F, -0.0333F, 0.0F)),
                PartPose.offset(0.0F, 22.0F, 4.3F));
        tail.addOrReplaceChild("long_tail", CubeListBuilder.create()
                        .texOffs(48, 28).addBox(-0.8333F, -0.7333F, -0.5333F, 1.6667F, 1.6667F, 2.6667F, new CubeDeformation(-0.1333F))
                        .texOffs(34, 34).addBox(-0.5F, -0.4F, 1.8F, 1.0F, 1.0F, 2.0F)
                        .texOffs(54, 34).addBox(-0.3333F, -0.2583F, 3.5F, 0.6667F, 0.6667F, 2.0F, new CubeDeformation(-0.0333F, -0.0083F, -0.1F))
                        .texOffs(0, 28).addBox(0.0F, -1.3F, 0.0F, 0.0F, 1.0F, 4.6F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.12F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 34).addBox(left ? -0.95F : -1.05F, -0.8333F, -1.0F, 2.0F, 1.6667F, 2.0F, new CubeDeformation(-0.05F, -0.0333F, -0.1F))
                            .texOffs(16, 34).addBox(left ? -0.95F : -1.05F, 0.55F, -1.3167F, 2.0F, 1.0F, 2.3333F, new CubeDeformation(0.0F, 0.05F, -0.0167F))
                            .texOffs(62, 0).addBox(left ? 0.5833F : -0.9167F, 0.9167F, -1.6583F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.0583F))
                            .texOffs(62, 2).addBox(left ? 0.0833F : -0.4167F, 0.9167F, -1.6583F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.0583F))
                            .texOffs(62, 4).addBox(left ? -0.4167F : 0.0833F, 0.9167F, -1.6583F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.0583F))
                            .texOffs(62, 6).addBox(left ? -0.9167F : 0.5833F, 0.9167F, -1.6583F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.0583F)),
                    PartPose.offset(3.3F * out, 22.5F, -3.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 34).addBox(left ? -0.95F : -1.05F, -0.8333F, -1.0F, 2.0F, 1.6667F, 2.0F, new CubeDeformation(-0.05F, -0.0333F, -0.1F))
                            .texOffs(25, 34).addBox(left ? -0.95F : -1.05F, 0.55F, -1.3167F, 2.0F, 1.0F, 2.3333F, new CubeDeformation(0.0F, 0.05F, -0.0167F))
                            .texOffs(62, 8).addBox(left ? 0.5833F : -0.9167F, 0.9167F, -1.6583F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.0583F))
                            .texOffs(62, 11).addBox(left ? 0.0833F : -0.4167F, 0.9167F, -1.6583F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.0583F))
                            .texOffs(62, 13).addBox(left ? -0.4167F : 0.0833F, 0.9167F, -1.6583F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.0583F))
                            .texOffs(62, 15).addBox(left ? -0.9167F : 0.5833F, 0.9167F, -1.6583F, 0.3333F, 0.6667F, 0.6667F,
                                    new CubeDeformation(-0.0167F, -0.1333F, -0.0583F)),
                    PartPose.offset(3.3F * out, 22.5F, 3.0F));
        }
        return LayerDefinition.create(mesh, 64, 40);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PondTurtleEntity turtle, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean snapper = turtle.isSnapper();
        // A snapper's big head.
        float headSize = snapper ? 1.3F : 1.0F;
        head.xScale = headSize;
        head.yScale = headSize;
        head.zScale = headSize;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (turtle.isBasking()) {
            // Down on the log: neck stretched out and head up, legs splayed wide, the hind feet turned up to the sun.
            for (ModelPart part : new ModelPart[] {shell, head, tail, rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                part.y += BASK_DROP;
            }
            head.z -= 1.2F;
            head.xRot = -0.3F + Mth.sin(ageInTicks * 0.02F) * 0.05F;
            head.yRot *= 0.4F;
            rightFrontLeg.zRot = 1.25F;
            leftFrontLeg.zRot = -1.25F;
            rightFrontLeg.yRot = 0.4F;
            leftFrontLeg.yRot = -0.4F;
            rightHindLeg.zRot = 1.1F;
            leftHindLeg.zRot = -1.1F;
            rightHindLeg.yRot = -0.7F;
            leftHindLeg.yRot = 0.7F;
            rightHindLeg.xRot = 0.6F;
            leftHindLeg.xRot = 0.6F;
            tail.xRot = 0.1F;
            return;
        }
        if (turtle.isInWater()) {
            // Paddling: the front legs sweep back in long strokes, the hind legs kick; the head reaching ahead.
            float stroke = Mth.cos(ageInTicks * 0.3F) * 0.8F;
            rightFrontLeg.yRot = stroke;
            leftFrontLeg.yRot = -stroke;
            rightFrontLeg.zRot = 0.6F;
            leftFrontLeg.zRot = -0.6F;
            rightHindLeg.xRot = -stroke;
            leftHindLeg.xRot = stroke;
            head.z -= 0.6F;
            return;
        }
        // Walking: a slow plod, diagonal legs together, the head nodding a little.
        float swing = Mth.cos(limbSwing * 1.2F) * 0.9F * limbSwingAmount;
        rightFrontLeg.xRot = swing;
        leftHindLeg.xRot = swing;
        leftFrontLeg.xRot = -swing;
        rightHindLeg.xRot = -swing;
        head.z -= 0.4F * limbSwingAmount;
    }
}
