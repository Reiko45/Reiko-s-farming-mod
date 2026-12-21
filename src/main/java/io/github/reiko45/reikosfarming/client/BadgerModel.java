package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.BadgerEntity;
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
 * A badger: a long, low, broad body on short black legs, grizzled grey above and black beneath, a striped wedge of a face
 * with a pig-like nose, little white-tipped ears and a short stubby tail. It shuffles along low to the ground, puts its nose
 * down and scratches at the earth with its forepaws to snuffle, and sleeps flat on its belly, head turned back along its side
 * and tail tucked round. Texture 64x32.
 */
public class BadgerModel extends HierarchicalModel<BadgerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("badger"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public BadgerModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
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
                        .texOffs(0, 0).addBox(-3.5F, -3.0F, -6.0F, 7.0F, 6.0F, 12.0F),
                // Low slung: the short legs reach a little way up inside the body.
                PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 4.0F, 4.0F)
                        // The tapering snout, and its broad, pig-like nose.
                        .texOffs(38, 8).addBox(-1.5F, -0.5F, -7.0F, 3.0F, 2.0F, 3.0F)
                        .texOffs(50, 8).addBox(-1.0F, -0.2F, -7.6F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -0.5F, -6.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(56, 0).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(-2.2F, -2.0F, -1.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(56, 0).mirror().addBox(-1.0F, -1.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(2.2F, -2.0F, -1.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(10, 18).addBox(-1.0F, -0.5F, 0.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 6.0F, -0.35F, 0.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 18).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F);
        parts.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.2F, 20.0F, 4.5F));
        parts.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.2F, 20.0F, 4.5F));
        parts.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.2F, 20.0F, -4.0F));
        parts.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.2F, 20.0F, -4.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BadgerEntity badger, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        rightHindLeg.visible = true;
        leftHindLeg.visible = true;
        rightFrontLeg.visible = true;
        leftFrontLeg.visible = true;
        float partialTick = Mth.frac(ageInTicks);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;

        if (badger.isAsleep()) {
            // Flat on its belly, legs tucked under, its head laid down and turned back along its side, tail curled round to
            // meet it; breathing slowly.
            body.y = 21.0F;
            head.y += 0.6F;
            head.yRot = 0.75F;
            head.xRot = 0.3F;
            head.zRot = 0.12F;
            tail.yRot = 0.9F;
            float breath = 1.0F + Mth.sin(ageInTicks * 0.08F) * 0.02F;
            body.xScale = breath;
            body.yScale = breath;
            rightHindLeg.visible = false;
            leftHindLeg.visible = false;
            rightFrontLeg.visible = false;
            leftFrontLeg.visible = false;
            return;
        }

        // A low, rolling shuffle on its short legs.
        float stride = limbSwing * 1.4F;
        float swing = 1.0F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        body.zRot = Mth.sin(stride) * 0.05F * Math.min(1.0F, limbSwingAmount);
        tail.yRot = Mth.sin(stride) * 0.25F * Math.min(1.0F, limbSwingAmount);

        float snuffle = badger.getSnuffle(partialTick);
        if (snuffle > 0.0F) {
            // Nose down in the turf, scratching at it with the forepaws in turn.
            head.xRot = 0.55F * snuffle;
            head.y += 0.6F * snuffle;
            head.yRot += Mth.sin(ageInTicks * 2.0F) * 0.1F * snuffle;
            body.xRot = 0.1F * snuffle;
            float scratch = Mth.sin(ageInTicks * 1.6F) * 0.7F * snuffle;
            rightFrontLeg.xRot = -0.4F * snuffle + scratch;
            leftFrontLeg.xRot = -0.4F * snuffle - scratch;
        }

        if (young) {
            // A cub: a big head on a little body.
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }
}
