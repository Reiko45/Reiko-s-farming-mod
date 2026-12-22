package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gardenbug.LadybugEntity;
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
 * A ladybug: a round, shiny, spotted dome split down the middle, a little black head with white cheeks, and six stubby legs. To
 * fly it lifts its shell up out of the way in two halves, and the wings that come out from under it are a blur. Texture 128x64.
 */
public class LadybugModel extends HierarchicalModel<LadybugEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("ladybug"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.2F;

    private final ModelPart root;
    private final ModelPart rightAntenna;
    private final ModelPart leftAntenna;
    private final ModelPart rightWingCase;
    private final ModelPart leftWingCase;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightMiddleLeg;
    private final ModelPart leftMiddleLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public LadybugModel(ModelPart root) {
        this.root = root;
        this.rightAntenna = root.getChild("head").getChild("right_antenna");
        this.leftAntenna = root.getChild("head").getChild("left_antenna");
        this.rightWingCase = root.getChild("right_wing_case");
        this.leftWingCase = root.getChild("left_wing_case");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightMiddleLeg = root.getChild("right_middle_leg");
        this.leftMiddleLeg = root.getChild("left_middle_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-7.5F, -0.8F, -6.2F, 15.0F, 3.0F, 14.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 18.8F, 0.0F));
        parts.addOrReplaceChild("pronotum", CubeListBuilder.create()
                        .texOffs(0, 37).addBox(-6.0F, -3.1F, -3.6F, 12.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(56, 37).addBox(-5.0F, -4.0F, -2.75F, 10.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, -0.15F)),
                PartPose.offset(0.0F, 17.8F, -6.4F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 37).addBox(-4.0F, -2.0F, -3.1F, 8.0F, 4.0F, 4.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 18.4F, -9.6F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 4).addBox(left ? -0.9F : -1.1F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                    PartPose.offset(3.4F * out, -0.6F, -1.2F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "antenna", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 4).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.15F, 0.0F))
                            .texOffs(106, 8).addBox(-1.0F, -1.0F, -4.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F)),
                    PartPose.offsetAndRotation(2.0F * out, -1.4F, -2.4F, 0.25F, -0.5F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            // The two halves of its shell, domed in steps, and the wings folded away under them.
            parts.addOrReplaceChild(side + "wing_case", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 0).addBox(left ? 0.0F : -9.0F, -2.7F, 0.0F, 9.0F, 5.0F, 15.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                            .texOffs(48, 20).addBox(left ? 0.0F : -8.0F, -4.5F, 0.4F, 8.0F, 2.0F, 14.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                            .texOffs(92, 20).addBox(left ? -0.2F : -6.8F, -6.15F, 1.8F, 7.0F, 2.0F, 11.0F, new CubeDeformation(-0.2F, -0.25F, -0.2F)),
                    PartPose.offset(0.0F, 17.4F, -6.4F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 20).addBox(left ? 0.0F : -7.0F, 0.0F, 0.0F, 7.0F, 0.0F, 17.0F),
                    PartPose.offset(2.0F * out, 16.6F, -4.6F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 0).addBox(left ? -0.4F : -5.6F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(6.4F * out, 20.0F, -4.4F, 0.0F, 0.5F * out, 0.3F * out));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 8).addBox(left ? -0.3F : -3.7F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(5.4F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.75F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition middleLeg = parts.addOrReplaceChild(side + "middle_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 0).addBox(left ? -0.4F : -5.6F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(6.4F * out, 20.0F, 0.4F, 0.0F, -0.05F * out, 0.3F * out));
            middleLeg.addOrReplaceChild(side + "middle_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 8).addBox(left ? -0.3F : -3.7F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(5.4F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.75F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 0).addBox(left ? -0.4F : -5.6F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(6.4F * out, 20.0F, 5.0F, 0.0F, -0.55F * out, 0.3F * out));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 8).addBox(left ? -0.3F : -3.7F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(5.4F * out, 0.0F, 0.0F, 0.0F, 0.0F, 0.75F * out));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LadybugEntity ladybug, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean flying = !ladybug.isSettled();
        rightWing.visible = flying;
        leftWing.visible = flying;
        float feel = Mth.sin(ageInTicks * 0.15F + ladybug.getId()) * 0.2F;
        rightAntenna.yRot += feel;
        leftAntenna.yRot += feel;
        if (!flying) {
            return;
        }
        root.xRot = -0.25F;
        open(rightWingCase, rightWing, 1.0F, ageInTicks);
        open(leftWingCase, leftWing, -1.0F, ageInTicks);
        // Its legs hang down.
        for (ModelPart leg : new ModelPart[] {rightFrontLeg, rightMiddleLeg, rightHindLeg}) {
            leg.zRot -= 0.5F;
        }
        for (ModelPart leg : new ModelPart[] {leftFrontLeg, leftMiddleLeg, leftHindLeg}) {
            leg.zRot += 0.5F;
        }
    }

    private static void open(ModelPart wingCase, ModelPart wing, float side, float ageInTicks) {
        wingCase.xRot += 0.45F;
        wingCase.yRot -= 0.8F * side;
        wingCase.zRot += 0.25F * side;
        wing.xRot += 0.15F;
        wing.yRot -= 0.95F * side;
        wing.zRot += (0.2F + Mth.sin(ageInTicks * 2.6F) * 0.7F) * side;
    }
}
