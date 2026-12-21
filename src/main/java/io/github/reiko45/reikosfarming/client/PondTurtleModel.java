package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtleEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A pond turtle, shared by the painted turtle, the red-eared slider and the snapping turtle (their textures, and the snapper's
 * bigger head and long tail, tell them apart): a low shell with a domed top, a head on a neck that stretches out, four stubby
 * clawed legs and a short tail.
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
        PartDefinition root = mesh.getRoot();
        // The shell: its rim (the plastron its underside), and the dome of the carapace on top.
        root.addOrReplaceChild("shell", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -2.0F, -4.5F, 8.0F, 2.0F, 9.0F)
                        .texOffs(0, 12).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 1.0F, 7.0F),
                PartPose.offset(0.0F, 22.5F, 0.0F));
        // The head, its neck reaching back under the front of the shell.
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(36, 0).addBox(-1.5F, -1.0F, -4.0F, 3.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 21.5F, -3.5F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(46, 8).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, 22.0F, 4.3F));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create().texOffs(36, 8).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(-3.3F, 22.5F, -3.0F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().texOffs(36, 8).mirror().addBox(-1.0F, -0.5F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(3.3F, 22.5F, -3.0F));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create().texOffs(36, 8).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(-3.3F, 22.5F, 3.0F));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().texOffs(36, 8).mirror().addBox(-1.0F, -0.5F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(3.3F, 22.5F, 3.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PondTurtleEntity turtle, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean snapper = turtle.isSnapper();
        // A snapper's big head, and its long tail with the saw-toothed ridge along it.
        float headSize = snapper ? 1.3F : 1.0F;
        head.xScale = headSize;
        head.yScale = headSize;
        head.zScale = headSize;
        tail.xScale = 1.0F;
        tail.yScale = 1.0F;
        tail.zScale = snapper ? 2.6F : 1.0F;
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
