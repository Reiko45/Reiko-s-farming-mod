package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.hedgehog.HedgehogEntity;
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
 * A hedgehog: a low, round body under a mantle of spines (its ragged edge cut out of the texture, so it bristles), a pointed
 * face with a long snout and a shiny black nose, little round ears, and short legs mostly hidden under the spines. It
 * trundles along with its body rocking, puts its nose down to snuffle, and rolls up into a round ball of spines with its face
 * and feet tucked away (loosely, asleep). Texture 64x32.
 */
public class HedgehogModel extends HierarchicalModel<HedgehogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("hedgehog"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public HedgehogModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        // The body itself: furry flanks and belly showing under the spines.
                        .texOffs(0, 0).addBox(-3.5F, -2.5F, -4.0F, 7.0F, 5.0F, 8.0F)
                        // The mantle of spines over its back and sides, ragged along its lower edge.
                        .texOffs(0, 13).addBox(-4.0F, -3.5F, -4.5F, 8.0F, 4.0F, 9.0F),
                PartPose.offset(0.0F, 20.5F, 0.5F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-2.0F, -2.0F, -3.0F, 4.0F, 4.0F, 3.0F)
                        // The long, tapering snout, and its shiny black nose.
                        .texOffs(34, 7).addBox(-1.0F, 0.0F, -5.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(42, 7).addBox(-0.5F, 0.4F, -5.6F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 0.5F, -4.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(46, 7).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(-1.6F, -1.8F, -1.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(46, 7).mirror().addBox(-0.5F, -1.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(1.6F, -1.8F, -1.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(48, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(48, 0).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F);
        body.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.0F, 1.5F, 2.5F));
        body.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.0F, 1.5F, 2.5F));
        body.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.0F, 1.5F, -2.5F));
        body.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.0F, 1.5F, -2.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(HedgehogEntity hedgehog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        float curl = hedgehog.getCurl(partialTick);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F * (1.0F - curl);
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.4F * (1.0F - curl);

        // A short-legged trundle, the round body rocking from side to side.
        float stride = limbSwing * 1.8F;
        float swing = 1.2F * Math.min(1.0F, limbSwingAmount) * (1.0F - curl);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        body.zRot = Mth.sin(stride) * 0.06F * Math.min(1.0F, limbSwingAmount) * (1.0F - curl);

        float snuffle = hedgehog.getSnuffle(partialTick);
        if (snuffle > 0.0F) {
            // Nose down in the grass, twitching from side to side.
            head.xRot = 0.45F * snuffle;
            head.yRot += Mth.sin(ageInTicks * 2.4F) * 0.12F * snuffle;
            head.y += 0.4F * snuffle;
        } else if (curl < 0.5F) {
            // The nose never quite stops: a little twitch now and then.
            head.xRot += Mth.sin(ageInTicks * 1.7F) * 0.03F;
        }

        if (curl > 0.0F) {
            // Rolled up: the face tucked down and in, the feet drawn up, the spines pulled round into a ball.
            head.xRot += 1.3F * curl;
            head.z += 2.4F * curl;
            head.y += 0.8F * curl;
            body.xRot = 0.2F * curl;
            body.xScale = 1.0F + 0.06F * curl;
            body.yScale = 1.0F + 0.32F * curl;
            body.zScale = 1.0F - 0.22F * curl;
            body.y += 0.4F * curl;
            boolean feet = curl < 0.5F;
            rightHindLeg.visible = feet;
            leftHindLeg.visible = feet;
            rightFrontLeg.visible = feet;
            leftFrontLeg.visible = feet;
            head.visible = curl < 0.95F;
        }

        if (young) {
            // A hoglet: a bigger head on a little body, its spines still soft.
            head.xScale = 1.2F;
            head.yScale = 1.2F;
            head.zScale = 1.2F;
        }
    }
}
