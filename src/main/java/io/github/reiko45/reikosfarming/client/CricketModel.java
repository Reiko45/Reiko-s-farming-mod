package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gardenbug.CricketEntity;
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
 * A cricket: a round head with long, long feelers, a short dark body and a grasshopper's folded jumping legs. Singing, it lifts its
 * wings and rubs them together so fast that they shiver. Texture 64x64.
 */
public class CricketModel extends HierarchicalModel<CricketEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("cricket"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.35F;

    private final ModelPart root;
    private final ModelPart wing;
    private final ModelPart rightAntenna;
    private final ModelPart leftAntenna;
    private final ModelPart rightHindLeg;
    private final ModelPart rightHindShin;
    private final ModelPart rightHindFoot;
    private final ModelPart leftHindLeg;
    private final ModelPart leftHindShin;
    private final ModelPart leftHindFoot;

    public CricketModel(ModelPart root) {
        this.root = root;
        this.wing = root.getChild("body").getChild("wing");
        this.rightAntenna = root.getChild("head").getChild("right_antenna");
        this.leftAntenna = root.getChild("head").getChild("left_antenna");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.rightHindShin = rightHindLeg.getChild("right_hind_shin");
        this.rightHindFoot = rightHindShin.getChild("right_hind_foot");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.leftHindShin = leftHindLeg.getChild("left_hind_shin");
        this.leftHindFoot = leftHindShin.getChild("left_hind_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A short body with the wings it sings with folded over it.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 13).addBox(-3.0F, -3.2F, -4.8F, 6.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                        .texOffs(0, 0).addBox(-3.0F, -2.2F, -0.4F, 6.0F, 5.0F, 8.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                        .texOffs(46, 24).addBox(-2.0F, -1.3F, 7.4F, 4.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 18.8F, 0.0F));
        body.addOrReplaceChild("wing", CubeListBuilder.create()
                        .texOffs(28, 0).addBox(-3.0F, -0.9F, 0.0F, 6.0F, 2.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, -0.6F, -0.06F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tail_feeler", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 24).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(1.2F * out, 0.0F, 9.0F, 0.1F, 0.45F * out, 0.0F));
        }
        // A round head, and feelers longer than the rest of it.
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-3.0F, -2.4F, -3.3F, 6.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(0, 33).addBox(-1.5F, 1.4F, -3.6F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 18.6F, -4.4F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 33).addBox(left ? -0.9F : -1.1F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                    PartPose.offset(2.4F * out, -1.0F, -1.8F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition antenna = head.addOrReplaceChild(side + "antenna", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 0).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(-0.25F, 0.0F, -0.25F)),
                    PartPose.offsetAndRotation(1.0F * out, -1.8F, -2.8F, -0.95F, -0.35F * out, 0.0F));
            antenna.addOrReplaceChild(side + "antenna_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 13).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, -8.8F, 0.0F, -0.75F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 11).addBox(left ? -0.2F : -3.8F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(2.6F * out, 20.4F, -3.2F, 0.0F, 0.55F * out, -0.35F * out));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 11).addBox(left ? -0.4F : -4.6F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(3.6F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.25F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition middleLeg = parts.addOrReplaceChild(side + "middle_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 11).addBox(left ? -0.2F : -3.8F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(2.6F * out, 20.4F, -0.8F, 0.0F, 0.0F, -0.35F * out));
            middleLeg.addOrReplaceChild(side + "middle_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 11).addBox(left ? -0.4F : -4.6F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(3.6F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.25F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The great jumping legs, folded, knees above its back.
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 13).addBox(left ? -1.05F : -0.95F, -2.0F, -1.3F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F))
                            .texOffs(20, 24).addBox(left ? -1.05F : -0.95F, -1.5F, 4.0F, 2.0F, 3.0F, 5.0F, new CubeDeformation(-0.25F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(3.0F * out, 20.2F, 1.4F, 0.62F, 0.32F * out, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 13).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(-0.05F, -0.05F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 8.6F, -1.95F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 33).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 8.8F, 1.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CricketEntity cricket, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float feel = Mth.sin(ageInTicks * 0.13F + cricket.getId()) * 0.15F;
        rightAntenna.zRot += feel;
        leftAntenna.zRot += feel * 0.7F;
        if (!cricket.onGround() && !cricket.isSettled() && !cricket.isSinging()) {
            // In the air, its hind legs straight out behind it.
            spring(rightHindLeg, rightHindShin, rightHindFoot, 1.0F);
            spring(leftHindLeg, leftHindShin, leftHindFoot, -1.0F);
        } else if (cricket.isSinging()) {
            wing.xRot += 0.6F + Mth.sin(ageInTicks * 2.8F) * 0.12F;
            wing.zRot = Mth.sin(ageInTicks * 2.8F + 1.0F) * 0.05F;
        }
    }

    private static void spring(ModelPart leg, ModelPart shin, ModelPart foot, float side) {
        leg.xRot = -0.45F;
        leg.yRot = -0.1F * side;
        shin.xRot = 0.25F;
        foot.xRot = 0.0F;
    }
}
