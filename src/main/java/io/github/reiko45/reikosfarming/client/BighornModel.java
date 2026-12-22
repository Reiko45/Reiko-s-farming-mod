package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.tilt;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crag.BighornEntity;
import javax.annotation.Nullable;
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
 * A bighorn sheep: a stocky brown sheep with a white muzzle, belly and rump. A ram carries great ridged horns that curl right round
 * past his cheeks, and an ewe two short spikes. A ram in a fight glares, rears up and charges with his head down.
 */
public class BighornModel extends HierarchicalModel<BighornEntity> {
    public static final ModelLayerLocation RAM = new ModelLayerLocation(ReikosFarming.id("bighorn_sheep"), "ram");
    public static final ModelLayerLocation EWE = new ModelLayerLocation(ReikosFarming.id("bighorn_sheep"), "ewe");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.72F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    /** The last of a ram's horns, that a broken tip leaves off. Null for an ewe. */
    @Nullable
    private final ModelPart rightTip;
    @Nullable
    private final ModelPart leftTip;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public BighornModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightTip = head.hasChild("right_horn") ? tip(head, "right_") : null;
        this.leftTip = head.hasChild("left_horn") ? tip(head, "left_") : null;
    }

    /** Follows a horn round to its last curl but one. */
    private static ModelPart tip(ModelPart head, String side) {
        ModelPart horn = head.getChild(side + "horn");
        for (int i = 1; i <= 6; i++) {
            horn = horn.getChild(side + "horn" + i);
        }
        return horn;
    }

    /** A ram, 128x96. */
    public static LayerDefinition createRamLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -6.0F, -10.0F, 11.0F, 12.0F, 20.0F)
                        .texOffs(62, 0).addBox(-6.0F, -6.6F, -11.5F, 12.0F, 13.0F, 9.0F)
                        .texOffs(0, 32).addBox(-6.0F, -6.3F, 3.0F, 12.0F, 11.0F, 8.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 51).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.5F, 11.0F, 0.2F, 0.0F, 0.0F));
        PartDefinition neck = parts.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(62, 22).addBox(-3.5F, -11.0F, -4.0F, 7.0F, 14.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, -9.0F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(92, 22).addBox(-3.5F, -4.5F, -6.0F, 7.0F, 7.0F, 8.0F)
                        .texOffs(92, 37).addBox(-2.5F, -2.0F, -11.0F, 5.0F, 5.0F, 5.0F)
                        .texOffs(112, 47).addBox(-2.0F, 1.5F, -6.5F, 4.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -10.0F, -0.5F, -0.62F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 51).addBox(left ? 0.0F : -4.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(3.4F * out, -1.6F, 0.6F, 0.1F, -0.35F * out, -0.15F * out));
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 44).addBox(left ? -2.1F : -2.9F, -2.5F, -1.5F, 5.0F, 5.0F, 4.0F),
                    PartPose.offsetAndRotation(2.7F * out, -5.0F, -1.2F, 0.8F, 0.12F * out, 0.0F));
            PartDefinition horn1 = horn.addOrReplaceChild(side + "horn1", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 44).addBox(-2.5F, -2.5F, -0.6F, 5.0F, 5.0F, 4.0F),
                    PartPose.offsetAndRotation(0.55F * out, 0.0F, 3.0F, -0.62F, 0.05F * out, 0.0F));
            PartDefinition horn2 = horn1.addOrReplaceChild(side + "horn2", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 47).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 4.0F),
                    PartPose.offsetAndRotation(0.55F * out, 0.0F, 3.0F, -0.62F, 0.05F * out, 0.0F));
            PartDefinition horn3 = horn2.addOrReplaceChild(side + "horn3", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 47).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 4.0F),
                    PartPose.offsetAndRotation(0.55F * out, 0.0F, 3.0F, -0.62F, 0.05F * out, 0.0F));
            PartDefinition horn4 = horn3.addOrReplaceChild(side + "horn4", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 47).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 4.0F),
                    PartPose.offsetAndRotation(0.55F * out, 0.0F, 3.0F, -0.62F, 0.05F * out, 0.0F));
            PartDefinition horn5 = horn4.addOrReplaceChild(side + "horn5", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 47).addBox(-1.5F, -1.5F, -0.6F, 3.0F, 3.0F, 4.0F),
                    PartPose.offsetAndRotation(0.55F * out, 0.0F, 3.0F, -0.62F, 0.05F * out, 0.0F));
            PartDefinition horn6 = horn5.addOrReplaceChild(side + "horn6", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 47).addBox(-1.5F, -1.5F, -0.6F, 3.0F, 3.0F, 4.0F),
                    PartPose.offsetAndRotation(0.55F * out, 0.0F, 3.0F, -0.62F, 0.05F * out, 0.0F));
            PartDefinition horn7 = horn6.addOrReplaceChild(side + "horn7", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 45).addBox(-1.0F, -1.0F, -0.6F, 2.0F, 2.0F, 4.0F),
                    PartPose.offsetAndRotation(0.55F * out, 0.0F, 3.0F, -0.62F, 0.05F * out, 0.0F));
            horn7.addOrReplaceChild(side + "horn8", CubeListBuilder.create().mirror(left)
                            .texOffs(6, 51).addBox(-0.5F, -0.5F, -0.6F, 1.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(0.55F * out, 0.0F, 3.0F, -0.62F, 0.05F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 37).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F)
                            .texOffs(52, 44).addBox(-1.5F, 6.0F, -1.5F, 3.0F, 7.0F, 3.0F),
                    PartPose.offset(3.6F * out, 11.0F, -7.0F));
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 0).addBox(left ? -2.6F : -2.4F, -4.0F, -3.5F, 5.0F, 9.0F, 7.0F, new CubeDeformation(0.08F))
                            .texOffs(40, 32).addBox(-1.5F, 4.5F, 0.2F, 3.0F, 10.0F, 3.0F),
                    PartPose.offset(3.6F * out, 10.0F, 7.5F));
        }
        return LayerDefinition.create(mesh, 128, 96);
    }

    /** An ewe, or a lamb of either sort, 128x96. */
    public static LayerDefinition createEweLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -6.0F, -10.0F, 11.0F, 12.0F, 20.0F)
                        .texOffs(62, 0).addBox(-6.0F, -6.6F, -11.5F, 12.0F, 13.0F, 9.0F)
                        .texOffs(0, 32).addBox(-6.0F, -6.3F, 3.0F, 12.0F, 11.0F, 8.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(80, 44).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.5F, 11.0F, 0.2F, 0.0F, 0.0F));
        PartDefinition neck = parts.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(62, 22).addBox(-3.5F, -11.0F, -4.0F, 7.0F, 14.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, -9.0F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(92, 22).addBox(-3.5F, -4.5F, -6.0F, 7.0F, 7.0F, 8.0F)
                        .texOffs(92, 37).addBox(-2.5F, -2.0F, -11.0F, 5.0F, 5.0F, 5.0F)
                        .texOffs(64, 44).addBox(-2.0F, 1.5F, -6.5F, 4.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -10.0F, -0.5F, -0.62F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 47).addBox(left ? 0.0F : -4.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(3.4F * out, -1.6F, 0.6F, 0.1F, -0.35F * out, -0.15F * out));
            PartDefinition spike = head.addOrReplaceChild(side + "spike", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 45).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F),
                    PartPose.offsetAndRotation(1.8F * out, -4.0F, -0.5F, 0.55F, 0.15F * out, 0.0F));
            spike.addOrReplaceChild(side + "spike_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 47).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.6F, -0.3F, 0.0F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 37).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F)
                            .texOffs(52, 44).addBox(-1.5F, 6.0F, -1.5F, 3.0F, 7.0F, 3.0F),
                    PartPose.offset(3.6F * out, 11.0F, -7.0F));
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 0).addBox(left ? -2.6F : -2.4F, -4.0F, -3.5F, 5.0F, 9.0F, 7.0F, new CubeDeformation(0.08F))
                            .texOffs(40, 32).addBox(-1.5F, 4.5F, 0.2F, 3.0F, 10.0F, 3.0F),
                    PartPose.offset(3.6F * out, 10.0F, 7.5F));
        }
        return LayerDefinition.create(mesh, 128, 96);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BighornEntity sheep, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.2F;
            head.yScale = 1.2F;
            head.zScale = 1.2F;
        }
        if (rightTip != null && leftTip != null) {
            rightTip.visible = !sheep.isBroomed();
            leftTip.visible = !sheep.isBroomed();
        }
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot += headPitch * Mth.DEG_TO_RAD;
        if (sheep.isLeaping()) {
            tilt(body, 14.0F, 8.0F, -0.3F);
            tilt(neck, 14.0F, 8.0F, -0.3F);
            rightFrontLeg.y -= 4.0F;
            leftFrontLeg.y -= 4.0F;
            rightFrontLeg.xRot = -1.1F;
            leftFrontLeg.xRot = -0.9F;
            rightHindLeg.xRot = 0.8F;
            leftHindLeg.xRot = 0.95F;
            return;
        }
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, limbSwingAmount, 0.6662F, 1.2F);
        float ticks = sheep.getActionTicks() + (ageInTicks - sheep.tickCount);
        switch (sheep.getAction()) {
            case GLARING -> {
                // Head low and eyes on his rival, scraping at the ground.
                float down = ModelPoses.ease(ticks, 8.0F);
                neck.xRot += 0.45F * down;
                head.xRot += 0.15F * down;
                rightFrontLeg.xRot = -Math.max(0.0F, Mth.sin(ticks * 0.35F)) * 0.7F;
            }
            case REARING -> {
                float up = ModelPoses.ease(ticks, 9.0F);
                for (ModelPart part : new ModelPart[] {body, neck, rightFrontLeg, leftFrontLeg}) {
                    tilt(part, 14.0F, 8.0F, -0.85F * up);
                }
                neck.xRot += 0.5F * up;
                head.xRot += 0.45F * up;
                rightFrontLeg.xRot -= 0.35F * up;
                leftFrontLeg.xRot += 0.1F * up;
                rightHindLeg.xRot = -0.12F * up;
                leftHindLeg.xRot = 0.16F * up;
            }
            case CHARGING -> {
                neck.xRot += 0.75F;
                head.xRot += 0.1F;
            }
            case RECOILING -> {
                // His head flung back, then a shake to clear it.
                float fling = 1.0F - ModelPoses.ease(ticks, 14.0F);
                neck.xRot -= 0.35F * fling;
                head.zRot = Mth.sin(ticks * 1.1F) * 0.25F * (1.0F - fling) * (1.0F - ModelPoses.ease(ticks - 14.0F, 16.0F));
            }
            default -> {
            }
        }
    }
}
