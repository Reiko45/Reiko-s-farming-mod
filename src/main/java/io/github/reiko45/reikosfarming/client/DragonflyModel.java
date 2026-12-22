package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gardenbug.DragonflyEntity;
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
 * A dragonfly: a pair of huge eyes on a stout body with a long thin tail behind, and four long clear wings held straight out. The
 * front pair and the back pair beat one after the other. Texture 64x64.
 */
public class DragonflyModel extends HierarchicalModel<DragonflyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("dragonfly"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.4F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailEnd;
    private final ModelPart rightFrontWing;
    private final ModelPart leftFrontWing;
    private final ModelPart rightHindWing;
    private final ModelPart leftHindWing;

    public DragonflyModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.tailEnd = tail.getChild("tail_end");
        this.rightFrontWing = root.getChild("right_front_wing");
        this.leftFrontWing = root.getChild("left_front_wing");
        this.rightHindWing = root.getChild("right_hind_wing");
        this.leftHindWing = root.getChild("left_hind_wing");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A thick chest, two great eyes, and a long thin tail in rings.
        parts.addOrReplaceChild("thorax", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.4F, -0.4F, 5.0F, 5.0F, 6.0F)
                        .texOffs(46, 11).addBox(-2.0F, -3.2F, 0.1F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 17.0F, -4.0F, -0.1F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 11).addBox(-2.0F, -1.7F, -2.7F, 4.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.1F)),
                PartPose.offset(0.0F, 17.0F, -4.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 11).addBox(left ? -1.9F : -2.1F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.3F)),
                    PartPose.offset(1.9F * out, -0.6F, -1.3F));
        }
        PartDefinition tail = parts.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(16, 11).addBox(-2.0F, -1.4F, 0.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(22, 0).addBox(-1.5F, -1.3F, 3.8F, 3.0F, 3.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 16.8F, 1.4F, -0.04F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(42, 0).addBox(-1.5F, -1.3F, 0.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.45F, -0.4F, 0.0F))
                        .texOffs(46, 19).addBox(-1.5F, -1.3F, 5.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(58, 19).addBox(-1.3F, -0.5F, 7.8F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(58, 22).addBox(0.3F, -0.5F, 7.8F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 10.6F, 0.04F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Four long clear wings, veined, with a dark mark near each tip.
            parts.addOrReplaceChild(side + "front_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 25).addBox(left ? 0.0F : -18.0F, 0.0F, -2.0F, 18.0F, 0.0F, 5.0F),
                    PartPose.offsetAndRotation(1.6F * out, 13.9F, -2.4F, 0.0F, -0.12F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "hind_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 19).addBox(left ? 0.0F : -17.0F, 0.0F, -2.0F, 17.0F, 0.0F, 6.0F),
                    PartPose.offsetAndRotation(1.6F * out, 14.1F, 0.2F, 0.0F, 0.14F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 25).addBox(left ? -0.3F : -3.7F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.8F * out, 19.2F, -3.4F, 0.0F, 0.6F * out, 1.0F * out));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 27).addBox(left ? -0.6F : -3.4F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(3.4F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.9F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition middleLeg = parts.addOrReplaceChild(side + "middle_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 25).addBox(left ? -0.3F : -3.7F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.8F * out, 19.2F, -2.0F, 0.0F, 0.1F * out, 1.0F * out));
            middleLeg.addOrReplaceChild(side + "middle_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 27).addBox(left ? -0.6F : -3.4F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(3.4F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.9F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 25).addBox(left ? -0.3F : -3.7F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.8F * out, 19.2F, -0.6F, 0.0F, -0.5F * out, 1.0F * out));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 27).addBox(left ? -0.6F : -3.4F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(3.4F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.9F * out));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(DragonflyEntity dragonfly, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        if (dragonfly.isSettled()) {
            // Wings out in the sun, dipped a little forward now and then.
            float dip = 0.12F + Math.max(0.0F, Mth.sin(ageInTicks * 0.04F + dragonfly.getId())) * 0.2F;
            wings(-dip, -dip, 0.15F);
            tail.xRot += Mth.sin(ageInTicks * 0.05F) * 0.05F;
            return;
        }
        float beat = ageInTicks * 2.2F;
        wings(Mth.sin(beat) * 0.6F, Mth.sin(beat + 2.4F) * 0.6F, 0.0F);
        tail.xRot += Mth.sin(ageInTicks * 0.3F) * 0.06F - 0.06F;
        tailEnd.xRot += Mth.sin(ageInTicks * 0.3F - 0.8F) * 0.1F;
    }

    private void wings(float front, float hind, float forward) {
        rightFrontWing.zRot = front;
        leftFrontWing.zRot = -front;
        rightHindWing.zRot = hind;
        leftHindWing.zRot = -hind;
        rightFrontWing.yRot -= forward;
        leftFrontWing.yRot += forward;
    }
}
