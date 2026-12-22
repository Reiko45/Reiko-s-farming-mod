package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.heron.HeronEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A heron: a lean body on two long legs, a long neck in two joints, a dagger of a bill and a plume at the back of its head. It
 * stalks with its neck stretched out over the water, strikes down in a flash, tips its head back to swallow, and sleeps hunched up
 * on one leg. In the air its neck is folded back, its legs trail out behind, and its broad wings (flat planes, hidden while they're
 * folded) beat slowly. Texture 64x64.
 */
public class HeronModel extends HierarchicalModel<HeronEntity> implements MouthItemLayer.Mouth<HeronEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("heron"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart lowerNeck;
    private final ModelPart upperNeck;
    private final ModelPart head;
    private final ModelPart plume;
    private final ModelPart rightFolded;
    private final ModelPart leftFolded;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightTip;
    private final ModelPart leftTip;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public HeronModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.lowerNeck = body.getChild("lower_neck");
        this.upperNeck = lowerNeck.getChild("upper_neck");
        this.head = upperNeck.getChild("head");
        this.plume = head.getChild("plume");
        this.rightFolded = body.getChild("right_folded_wing");
        this.leftFolded = body.getChild("left_folded_wing");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.rightTip = rightWing.getChild("tip");
        this.leftTip = leftWing.getChild("tip");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.0F, -4.5F, 5.0F, 4.0F, 9.0F)
                        .texOffs(30, 0).addBox(-2.0F, -1.5F, 4.5F, 4.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition lowerNeck = body.addOrReplaceChild("lower_neck", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -0.3F, -4.0F, 0.45F, 0.0F, 0.0F));
        PartDefinition upperNeck = lowerNeck.addOrReplaceChild("upper_neck", CubeListBuilder.create()
                        .texOffs(8, 15).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, -0.65F, 0.0F, 0.0F));
        PartDefinition head = upperNeck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(16, 15).addBox(-1.5F, -2.5F, -2.5F, 3.0F, 3.0F, 4.0F)
                        .texOffs(30, 15).addBox(-0.5F, -1.5F, -8.5F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, 0.2F, 0.0F, 0.0F));
        head.addOrReplaceChild("plume", CubeListBuilder.create().texOffs(44, 15).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 0.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -2.2F, 1.4F, -0.35F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_folded_wing", CubeListBuilder.create().texOffs(0, 30).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 4.0F, 10.0F),
                PartPose.offsetAndRotation(-2.4F, -2.3F, -3.8F, -0.08F, 0.0F, 0.0F));
        body.addOrReplaceChild("left_folded_wing", CubeListBuilder.create().texOffs(0, 30).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 4.0F, 10.0F),
                PartPose.offsetAndRotation(2.4F, -2.3F, -3.8F, -0.08F, 0.0F, 0.0F));
        PartDefinition rightWing = body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-10.0F, 0.0F, 0.0F, 10.0F, 0.0F, 8.0F), PartPose.offset(-2.3F, -1.8F, -3.8F));
        rightWing.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-9.0F, 0.0F, 0.0F, 9.0F, 0.0F, 7.0F), PartPose.offset(-10.0F, 0.0F, 0.0F));
        PartDefinition leftWing = body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(0, 44).mirror().addBox(0.0F, 0.0F, 0.0F, 10.0F, 0.0F, 8.0F), PartPose.offset(2.3F, -1.8F, -3.8F));
        leftWing.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(0, 52).mirror().addBox(0.0F, 0.0F, 0.0F, 9.0F, 0.0F, 7.0F), PartPose.offset(10.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(44, 22).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 14.0F, 1.0F)
                        .texOffs(48, 22).addBox(-1.5F, 13.9F, -2.5F, 3.0F, 0.0F, 4.0F),
                PartPose.offset(-1.3F, 10.0F, 0.8F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(44, 22).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 14.0F, 1.0F)
                        .texOffs(48, 22).mirror().addBox(-1.5F, 13.9F, -2.5F, 3.0F, 0.0F, 4.0F),
                PartPose.offset(1.3F, 10.0F, 0.8F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(HeronEntity heron, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(HeronEntity heron, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves visibility alone, so set it every time.
        float spread = heron.isBaby() ? 0.0F : heron.spread(partialTick);
        boolean open = spread > 0.05F;
        rightWing.visible = open;
        leftWing.visible = open;
        rightFolded.visible = !open;
        leftFolded.visible = !open;
        leftLeg.visible = true;
        plume.visible = !heron.isBaby() && heron.getKind() != HeronEntity.Kind.GREAT_EGRET;

        if (open) {
            fly(spread, ageInTicks);
            return;
        }
        float moving = Math.min(1.0F, limbSwingAmount * 1.6F);
        rightLeg.xRot = Mth.cos(limbSwing * 0.7F) * 0.9F * moving;
        leftLeg.xRot = Mth.cos(limbSwing * 0.7F + Mth.PI) * 0.9F * moving;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        lowerNeck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.2F;
        // Its head nods back and forth with each step.
        lowerNeck.xRot += Mth.sin(limbSwing * 1.4F) * 0.18F * moving;
        upperNeck.xRot -= Mth.sin(limbSwing * 1.4F) * 0.18F * moving;
        float ticks = heron.actionTicks(partialTick);
        switch (heron.getAction()) {
            case STALKING -> {
                // Leaning out over the water, neck stretched, bill down, quite still.
                float lean = Mth.clamp(ticks / 20.0F, 0.0F, 1.0F);
                neck(lean, 1.15F, -0.2F, -0.35F);
                body.xRot = 0.12F * lean;
            }
            case STRIKING -> {
                float strike = Mth.sin(Mth.clamp(ticks / HeronEntity.STRIKE_TIME, 0.0F, 1.0F) * Mth.PI);
                neck(1.0F, 1.15F + 0.9F * strike, -0.2F + 0.5F * strike, -0.35F - 0.7F * strike);
                body.xRot = 0.12F + 0.4F * strike;
            }
            case SWALLOWING -> {
                // Bill up, gulping.
                float gulp = Mth.sin(ticks * 0.6F) * 0.12F;
                neck(Mth.clamp(ticks / 6.0F, 0.0F, 1.0F), 0.3F + gulp, -0.4F - gulp, -0.9F);
            }
            case ROOSTING -> {
                // Hunched on one leg, its neck folded down on its shoulders.
                leftLeg.visible = false;
                body.xRot = -0.25F;
                neck(1.0F, -0.75F, 1.9F, -0.75F);
                lowerNeck.y += 1.5F;
                body.yScale = 1.0F + Mth.sin(ageInTicks * 0.07F) * 0.02F;
            }
            default -> head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;
        }
    }

    /** Bends its neck and head to these angles, {@code amount} of the way from how they were. */
    private void neck(float amount, float lower, float upper, float headTilt) {
        lowerNeck.xRot = Mth.lerp(amount, lowerNeck.xRot, lower);
        upperNeck.xRot = Mth.lerp(amount, upperNeck.xRot, upper);
        head.xRot = Mth.lerp(amount, head.xRot, headTilt);
    }

    private void fly(float spread, float ageInTicks) {
        float beat = Mth.sin(ageInTicks * 0.38F);
        float lag = Mth.sin(ageInTicks * 0.38F - 0.9F);
        neck(spread, -0.7F, 2.25F, -1.5F);
        rightWing.xScale = 0.3F + 0.7F * spread;
        leftWing.xScale = rightWing.xScale;
        rightWing.zRot = 0.1F + beat * 0.5F;
        leftWing.zRot = -rightWing.zRot;
        rightTip.zRot = lag * 0.35F - 0.1F;
        leftTip.zRot = -rightTip.zRot;
        body.y += -beat * 0.6F;
        rightLeg.xRot = 1.5F * spread;
        leftLeg.xRot = 1.5F * spread;
        rightLeg.z += 2.0F * spread;
        leftLeg.z += 2.0F * spread;
    }

    @Override
    public void translateToMouth(HeronEntity heron, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        lowerNeck.translateAndRotate(pose);
        upperNeck.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, -0.5F / 16.0F, -7.0F / 16.0F);
    }
}
