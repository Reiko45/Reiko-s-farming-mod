package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.desert.TortoiseEntity;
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
 * A tortoise: a tall domed shell of knobbly plates on four stumpy, scaly legs. Shut up in its shell, it's a box with its forearms
 * across the door.
 */
public class TortoiseModel extends HierarchicalModel<TortoiseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("tortoise"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.62F;

    private final ModelPart root;
    private final ModelPart shell;
    private final ModelPart tail;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public TortoiseModel(ModelPart root) {
        this.root = root;
        this.shell = root.getChild("shell");
        this.tail = shell.getChild("tail");
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition shell = parts.addOrReplaceChild("shell", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, 0.0F, -8.0F, 14.0F, 3.0F, 17.0F)
                        .texOffs(62, 0).addBox(-6.5F, -4.0F, -7.0F, 13.0F, 4.0F, 15.0F)
                        .texOffs(0, 20).addBox(-5.0F, -7.0F, -5.0F, 10.0F, 3.0F, 11.0F)
                        .texOffs(58, 35).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 1.0F, 7.0F)
                        .texOffs(62, 19).addBox(-5.5F, 3.0F, -7.0F, 11.0F, 1.0F, 15.0F),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        shell.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(118, 5).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, 8.5F, -0.5F, 0.0F, 0.0F));
        PartDefinition neck = parts.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(20, 34).addBox(-1.5F, -1.5F, -5.0F, 3.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 18.0F, -6.5F));
        neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-2.5F, -2.5F, -4.0F, 5.0F, 4.0F, 5.0F)
                        .texOffs(118, 0).addBox(-1.5F, -1.5F, -5.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.06F)),
                PartPose.offset(0.0F, -0.6F, -4.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 20).addBox(left ? -1.8F : -2.2F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F)
                            .texOffs(118, 10).addBox(left ? -1.8F : -2.2F, 5.0F, -3.0F, 4.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(5.4F * out, 18.0F, -5.5F, 0.0F, -0.45F * out, 0.0F));
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 30).addBox(left ? -1.8F : -2.2F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F)
                            .texOffs(118, 12).addBox(left ? -1.8F : -2.2F, 5.0F, -3.0F, 4.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(5.2F * out, 18.0F, 5.5F, 0.0F, 0.35F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(TortoiseEntity tortoise, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            neck.xScale = 1.2F;
            neck.yScale = 1.2F;
            neck.zScale = 1.2F;
        }
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, limbSwingAmount * 3.0F, 1.6F, 0.55F);
        shell.zRot = Mth.cos(limbSwing * 1.6F) * 0.05F * Math.min(1.0F, limbSwingAmount * 3.0F);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.3F;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (tortoise.isEating()) {
            neck.xRot = 0.45F;
            head.xRot = -0.1F + Mth.sin(ageInTicks * 0.5F) * 0.2F;
        }
        float tucked = tortoise.getTucked(ageInTicks - tortoise.tickCount);
        if (tucked > 0.0F) {
            shell.y += 3.8F * tucked;
            neck.y += 2.4F * tucked;
            neck.z += 9.0F * tucked;
            neck.xRot *= 1.0F - tucked;
            neck.yRot *= 1.0F - tucked;
            head.yRot *= 1.0F - tucked;
            head.xRot *= 1.0F - tucked;
            tail.z -= 3.0F * tucked;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.y += 3.6F * tucked;
                leg.yScale = 1.0F - 0.6F * tucked;
                leg.xRot *= 1.0F - tucked;
            }
            // Its forearms folded across the way in.
            rightFrontLeg.x += 1.9F * tucked;
            leftFrontLeg.x -= 1.9F * tucked;
            rightFrontLeg.yRot += 0.5F * tucked;
            leftFrontLeg.yRot -= 0.5F * tucked;
            rightHindLeg.x += 1.4F * tucked;
            leftHindLeg.x -= 1.4F * tucked;
        }
    }
}
