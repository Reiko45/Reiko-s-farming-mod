package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cave.OlmEntity;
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
 * An olm: long and pale as a root, no eyes in its flat square snout, matchstick legs, and three red feathery gills on each side of its neck
 * that spread wide when it feels something it doesn't like. It swims like an eel. Texture 64x64.
 */
public class OlmModel extends HierarchicalModel<OlmEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("olm"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart waist;
    private final ModelPart[] tail = new ModelPart[3];
    private final ModelPart[] rightGills = new ModelPart[3];
    private final ModelPart[] leftGills = new ModelPart[3];
    private final ModelPart rightFront;
    private final ModelPart leftFront;
    private final ModelPart rightHind;
    private final ModelPart leftHind;

    public OlmModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.waist = body.getChild("waist");
        ModelPart part = waist;
        for (int i = 0; i < 3; i++) {
            part = part.getChild("tail_" + (i + 1));
            tail[i] = part;
            rightGills[i] = head.getChild("right_gill_" + i);
            leftGills[i] = head.getChild("left_gill_" + i);
        }
        this.rightFront = body.getChild("right_front_leg");
        this.leftFront = body.getChild("left_front_leg");
        this.rightHind = tail[0].getChild("right_hind_leg");
        this.leftHind = tail[0].getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -1.5F, -7.0F, 3.0F, 3.0F, 7.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 21.8F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-2.0F, -1.6F, -2.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F))
                        .texOffs(14, 19).addBox(-1.5F, -1.15F, -5.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.15F, -0.2F))
                        .texOffs(36, 19).addBox(-1.5F, -1.1F, -6.15F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.35F, -0.45F)),
                PartPose.offset(0.0F, 0.1F, -6.6F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(38, 10).addBox(-1.5F, -0.225F, -4.8F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.225F, -0.2F)),
                PartPose.offset(0.0F, 0.6F, -0.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition gill0 = head.addOrReplaceChild(side + "gill_0", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 25).addBox(left ? -0.6F : -3.4F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.3F * out, -0.4F, 0.1F, 0.0F, -0.55F * out, -0.75F * out));
            gill0.addOrReplaceChild(side + "gill_0_0", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 19).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.28F, 0.0F, -0.3F)),
                    PartPose.offset(1.0F * out, 0.0F, 0.0F));
            gill0.addOrReplaceChild(side + "gill_0_1", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 25).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.28F, -0.18F, -0.3F)),
                    PartPose.offset(1.75F * out, 0.0F, 0.0F));
            gill0.addOrReplaceChild(side + "gill_0_2", CubeListBuilder.create().mirror(left)
                            .texOffs(4, 25).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.28F, -0.36F, -0.3F)),
                    PartPose.offset(2.5F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition gill1 = head.addOrReplaceChild(side + "gill_1", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 25).addBox(left ? -0.6F : -3.4F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.3F * out, -0.4F, 0.7F, 0.0F, -0.55F * out, -0.3F * out));
            gill1.addOrReplaceChild(side + "gill_1_0", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 25).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.28F, 0.0F, -0.3F)),
                    PartPose.offset(1.0F * out, 0.0F, 0.0F));
            gill1.addOrReplaceChild(side + "gill_1_1", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 25).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.28F, -0.18F, -0.3F)),
                    PartPose.offset(1.75F * out, 0.0F, 0.0F));
            gill1.addOrReplaceChild(side + "gill_1_2", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 25).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.28F, -0.36F, -0.3F)),
                    PartPose.offset(2.5F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition gill2 = head.addOrReplaceChild(side + "gill_2", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 28).addBox(left ? -0.6F : -3.4F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.3F * out, -0.4F, 1.3F, 0.0F, -0.55F * out, 0.15F * out));
            gill2.addOrReplaceChild(side + "gill_2_0", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 25).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.28F, 0.0F, -0.3F)),
                    PartPose.offset(1.0F * out, 0.0F, 0.0F));
            gill2.addOrReplaceChild(side + "gill_2_1", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 25).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.28F, -0.18F, -0.3F)),
                    PartPose.offset(1.75F * out, 0.0F, 0.0F));
            gill2.addOrReplaceChild(side + "gill_2_2", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 25).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.28F, -0.36F, -0.3F)),
                    PartPose.offset(2.5F * out, 0.0F, 0.0F));
        }
        PartDefinition waist = body.addOrReplaceChild("waist", CubeListBuilder.create()
                        .texOffs(20, 0).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.15F, -0.245F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, -0.6F));
        PartDefinition tail1 = waist.addOrReplaceChild("tail_1", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-1.5F, -1.5F, -0.6F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.4F, -0.35F, -0.4F))
                        .texOffs(26, 19).addBox(-0.5F, -1.8F, 1.2F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.33F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail_2", CubeListBuilder.create()
                        .texOffs(24, 10).addBox(-1.0F, -1.0F, -0.2F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.25F, -0.05F, 0.0F))
                        .texOffs(0, 10).addBox(-0.5F, -2.0F, -0.15F, 1.0F, 4.0F, 5.0F, new CubeDeformation(-0.34F, -0.2F, -0.15F)),
                PartPose.offset(0.0F, 0.0F, 4.8F));
        tail2.addOrReplaceChild("tail_3", CubeListBuilder.create()
                        .texOffs(54, 10).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                        .texOffs(12, 10).addBox(-0.5F, -1.5F, -0.3F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.35F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 4.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = tail1.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 28).addBox(left ? -0.6F : -2.4F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.15F, -0.15F))
                            .texOffs(32, 25).addBox(left ? 1.8F : -2.8F, -0.6F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.35F, -0.22F)),
                    PartPose.offsetAndRotation(1.1F * out, 0.7F, 0.4F, 0.0F, -0.5F * out, -0.3F * out));
            hindLeg.addOrReplaceChild(side + "toe_0", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 0).addBox(-0.5F, -0.5F, -1.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F, -0.32F, -0.4F)),
                    PartPose.offsetAndRotation(2.6F * out, 1.0F, 0.0F, 0.0F, -0.7F * out, 0.0F));
            hindLeg.addOrReplaceChild(side + "toe_1", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 3).addBox(-0.5F, -0.5F, -1.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F, -0.365F, -0.4F)),
                    PartPose.offsetAndRotation(2.6F * out, 1.0F, 0.0F, 0.0F, -0.1F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 28).addBox(left ? -0.6F : -2.4F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.15F, -0.15F))
                            .texOffs(36, 25).addBox(left ? 1.8F : -2.8F, -0.6F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.35F, -0.22F)),
                    PartPose.offsetAndRotation(1.1F * out, 0.7F, -4.8F, 0.0F, 0.25F * out, -0.3F * out));
            frontLeg.addOrReplaceChild(side + "toe_0", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 6).addBox(-0.5F, -0.5F, -1.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F, -0.32F, -0.4F)),
                    PartPose.offsetAndRotation(2.6F * out, 1.0F, 0.0F, 0.0F, -0.7F * out, 0.0F));
            frontLeg.addOrReplaceChild(side + "toe_1", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 19).addBox(-0.5F, -0.5F, -1.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F, -0.365F, -0.4F)),
                    PartPose.offsetAndRotation(2.6F * out, 1.0F, 0.0F, 0.0F, -0.1F * out, 0.0F));
            frontLeg.addOrReplaceChild(side + "toe_2", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 19).addBox(-0.5F, -0.5F, -1.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F, -0.32F, -0.4F)),
                    PartPose.offsetAndRotation(2.6F * out, 1.0F, 0.0F, 0.0F, 0.5F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(OlmEntity olm, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float flare = olm.flare(ageInTicks - olm.tickCount);
        float moving = Math.min(1.0F, limbSwingAmount * 3.0F);
        float wave = ageInTicks * (0.1F + 0.22F * moving) + olm.getId() * 11.0F;
        float sway = 0.2F + 0.2F * moving;
        body.yRot = Mth.sin(wave) * sway * 0.5F;
        head.yRot = -Mth.sin(wave) * sway * 0.6F;
        waist.yRot = Mth.sin(wave - 0.9F) * sway;
        tail[0].yRot = Mth.sin(wave - 1.8F) * sway * 1.1F;
        tail[1].yRot = Mth.sin(wave - 2.7F) * sway * 1.3F;
        tail[2].yRot = Mth.sin(wave - 3.6F) * sway * 1.5F;
        if (olm.isInWater()) {
            body.xRot = headPitch * Mth.DEG_TO_RAD * 0.8F;
        }
        // The gills wave with every breath; startled, they stand right out and quiver.
        for (int i = 0; i < 3; i++) {
            float breath = Mth.sin(ageInTicks * 0.11F - i * 0.7F) * 0.12F + Mth.sin(ageInTicks * 1.3F + i) * 0.05F * flare;
            rightGills[i].yRot += -0.5F * flare + breath;
            leftGills[i].yRot -= -0.5F * flare + breath;
            float grow = 1.0F + 0.35F * flare;
            rightGills[i].xScale = grow;
            leftGills[i].xScale = grow;
            rightGills[i].yScale = grow;
            leftGills[i].yScale = grow;
        }
        // Its legs fold back when it swims, and pick their way along the bottom when it doesn't.
        float fold = 0.9F * moving;
        rightFront.yRot += fold + Mth.sin(wave) * 0.15F;
        leftFront.yRot -= fold - Mth.sin(wave) * 0.15F;
        rightHind.yRot += fold * 0.5F - Mth.sin(wave) * 0.15F;
        leftHind.yRot -= fold * 0.5F + Mth.sin(wave) * 0.15F;
    }
}
