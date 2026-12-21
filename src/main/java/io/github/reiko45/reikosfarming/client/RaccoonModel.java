package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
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
 * A raccoon: a stocky, round-backed body, a broad head with a black mask, a pointed snout and little rounded ears, short legs
 * with black hands, and a thick, ringed tail. It ambles with its back humped; rummaging or washing, it sits up on its haunches
 * with its hands busy in front of it; asleep it curls round with its nose in its tail. Texture 64x32.
 */
public class RaccoonModel extends HierarchicalModel<RaccoonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("raccoon"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public RaccoonModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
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
                .texOffs(0, 0).addBox(-3.5F, -3.0F, -5.5F, 7.0F, 6.0F, 11.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(8, 17).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F), PartPose.offsetAndRotation(0.0F, -1.5F, 5.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 5.0F, 4.0F)
                        // The pointed snout, its black nose painted on the tip.
                        .texOffs(36, 9).addBox(-1.5F, -0.5F, -6.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 15.5F, -5.5F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(48, 9).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offset(-2.0F, -3.0F, -1.5F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(48, 9).mirror().addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offset(2.0F, -3.0F, -1.5F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 17).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 17).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F);
        parts.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.2F, 20.0F, 3.8F));
        parts.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.2F, 20.0F, 3.8F));
        parts.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.2F, 20.0F, -3.8F));
        parts.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.2F, 20.0F, -3.8F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(RaccoonEntity raccoon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;

        if (raccoon.isAsleep()) {
            // Curled up: legs tucked under, the head down on its paws and the tail wrapped round.
            body.y += 2.5F;
            head.y += 4.0F;
            head.z += 0.5F;
            head.xRot = 0.35F;
            head.yRot = -0.35F;
            tail.yRot = -1.3F;
            tail.xRot = 0.1F;
            tail.y += 0.5F;
            for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
                leg.visible = false;
            }
            return;
        }

        // An ambling walk, the tail swinging.
        float stride = limbSwing * 1.4F;
        float swing = 1.1F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        tail.yRot = Mth.sin(stride * 0.5F) * 0.25F * Math.min(1.0F, limbSwingAmount) + Mth.sin(ageInTicks * 0.05F) * 0.06F;

        int busy = raccoon.getBusy();
        if (busy != RaccoonEntity.IDLE || raccoon.hasLoot()) {
            // Up on its haunches, the front of the body raised and the hands out in front, busy.
            float work = busy == RaccoonEntity.IDLE ? 0.0F : 1.0F;
            body.xRot = -0.55F;
            body.y += 0.5F;
            head.y -= 1.5F;
            head.z += 1.0F;
            head.xRot += 0.35F;
            float rub = Mth.sin(ageInTicks * (busy == RaccoonEntity.WASHING ? 0.9F : 0.6F)) * 0.35F * work;
            rightFrontLeg.y -= 2.2F;
            leftFrontLeg.y -= 2.2F;
            rightFrontLeg.z -= 1.0F;
            leftFrontLeg.z -= 1.0F;
            rightFrontLeg.xRot = -1.05F + rub;
            leftFrontLeg.xRot = -1.05F - rub;
            rightFrontLeg.zRot = 0.15F;
            leftFrontLeg.zRot = -0.15F;
            if (busy == RaccoonEntity.WASHING) {
                head.xRot += 0.25F; // watching its hands in the water
            }
            if (busy == RaccoonEntity.IDLE) {
                // Just carrying: the hands held together, walking on its hind legs a little.
                rightFrontLeg.xRot = -0.9F;
                leftFrontLeg.xRot = -0.9F;
                body.xRot = -0.3F;
            }
        }

        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }

    /** Moves {@code pose} to between its hands, where it holds what it has taken. */
    public void translateToHands(PoseStack pose) {
        pose.translate((rightFrontLeg.x + leftFrontLeg.x) / 32.0F, (rightFrontLeg.y + 4.0F) / 16.0F,
                (rightFrontLeg.z - 3.0F) / 16.0F);
    }
}
