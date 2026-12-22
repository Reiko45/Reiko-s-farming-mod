package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.predator.BobcatEntity;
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
 * A bobcat: a spotted, short-backed cat, higher behind than in front, with tufted ears, a ruff of whiskers down each cheek and
 * the bobbed tail it's named for. It creeps belly to the ground when it stalks, stretches right out as it clears a fence, and
 * sleeps with its paws tucked under. Texture 64x64.
 */
public class BobcatModel extends HierarchicalModel<BobcatEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("bobcat"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public BobcatModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = body.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-3.0F, -3.0F, -6.0F, 6.0F, 6.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 13.5F, 0.0F, 0.06F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(24, 36).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 5.8F, 0.35F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 5.0F, 5.0F)
                        .texOffs(0, 10).addBox(-1.5F, 0.0F, -5.2F, 3.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 11.0F, -6.0F));
        head.addOrReplaceChild("right_ear", ear(false), PartPose.offsetAndRotation(-2.0F, -3.0F, -1.0F, 0.0F, 0.0F, -0.2F));
        head.addOrReplaceChild("left_ear", ear(true), PartPose.offsetAndRotation(2.0F, -3.0F, -1.0F, 0.0F, 0.0F, 0.2F));
        head.addOrReplaceChild("right_ruff", CubeListBuilder.create().texOffs(32, 0).addBox(-1.0F, -1.5F, -0.5F, 2.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(-3.2F, 0.0F, -1.0F, 0.0F, 0.0F, 0.18F));
        head.addOrReplaceChild("left_ruff", CubeListBuilder.create().texOffs(32, 0).mirror()
                .addBox(-1.0F, -1.5F, -0.5F, 2.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(3.2F, 0.0F, -1.0F, 0.0F, 0.0F, -0.18F));
        parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F), PartPose.offset(-1.8F, 16.0F, -4.4F));
        parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create().mirror()
                .texOffs(0, 36).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F), PartPose.offset(1.8F, 16.0F, -4.4F));
        // The hind legs are longer, which is what makes a bobcat stand high behind.
        parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(8, 36).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 10.0F, 3.0F), PartPose.offset(-2.1F, 14.0F, 4.4F));
        parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().mirror()
                .texOffs(8, 36).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 10.0F, 3.0F), PartPose.offset(2.1F, 14.0F, 4.4F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** An ear with its tuft of black hair, a pixel wide and no thicker than a hair. */
    private static CubeListBuilder ear(boolean mirror) {
        return CubeListBuilder.create().mirror(mirror)
                .texOffs(24, 0).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F)
                .texOffs(24, 3).addBox(-0.5F, -4.0F, 0.0F, 1.0F, 2.0F, 0.0F);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BobcatEntity bobcat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
        ModelPart[] legs = {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg};
        if (bobcat.isAsleep()) {
            // Down on its chest with its paws tucked under.
            body.y += 7.4F;
            head.y += 9.4F;
            head.z += 0.5F;
            head.xRot = 0.2F;
            head.yRot = -0.6F;
            for (ModelPart leg : legs) {
                leg.visible = false;
            }
            return;
        }
        for (ModelPart leg : legs) {
            leg.visible = true;
        }

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        tail.xRot += Mth.sin(ageInTicks * 0.12F) * 0.08F;
        if (bobcat.isLeaping()) {
            // At full stretch over the rails.
            body.xRot = -0.3F;
            head.y -= 1.5F;
            rightFrontLeg.xRot = -1.3F;
            leftFrontLeg.xRot = -1.2F;
            rightHindLeg.xRot = 1.2F;
            leftHindLeg.xRot = 1.1F;
            return;
        }
        float amount = Math.min(1.0F, limbSwingAmount);
        float stride = limbSwing * 0.9F;
        rightHindLeg.xRot = Mth.cos(stride) * 1.1F * amount;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * 1.1F * amount;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 1.1F * amount;
        leftFrontLeg.xRot = Mth.cos(stride) * 1.1F * amount;

        if (bobcat.isStalking()) {
            // Creeping, belly to the ground, the stub of its tail twitching.
            body.y += 3.2F;
            head.y += 4.8F;
            head.z -= 0.8F;
            rightEar.xRot = -0.3F;
            leftEar.xRot = -0.3F;
            // Its legs drawn up under it, their tops lost in its fur, taking short steps.
            for (ModelPart leg : legs) {
                leg.xRot *= 0.4F;
                leg.xScale = 0.96F;
            }
            rightFrontLeg.xRot -= 0.3F;
            leftFrontLeg.xRot -= 0.1F;
            rightHindLeg.xRot += 0.12F;
            leftHindLeg.xRot += 0.25F;
            tail.yRot = Mth.sin(ageInTicks * 0.9F) * 0.4F;
        }
    }
}
