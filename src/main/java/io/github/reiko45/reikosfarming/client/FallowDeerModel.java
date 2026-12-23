package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deer.FallowDeerEntity;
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
 * A fallow deer: slim and spotted, with a white rump framed in black and a long tail that's never still. A buck's antlers open out into flat
 * palms. Texture 128x128.
 */
public class FallowDeerModel extends HoofedModel<FallowDeerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("fallow_deer"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.738F;

    private final ModelPart[] velvet;
    private final ModelPart[] hard;

    public FallowDeerModel(ModelPart root) {
        super(root);
        this.velvet = pair("velvet");
        this.hard = pair("hard");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-4.0F, -5.0F, -10.2F, 8.0F, 10.0F, 8.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(0, 19).addBox(-4.0F, -5.1F, -3.2F, 8.0F, 9.0F, 7.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F))
                        .texOffs(78, 0).addBox(-4.5F, -5.7F, 3.1F, 9.0F, 10.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F))
                        .texOffs(0, 0).addBox(-2.5F, -5.55F, -9.3F, 5.0F, 1.0F, 18.0F, new CubeDeformation(0.0F, -0.05F, -0.3F))
                        .texOffs(0, 35).addBox(-2.5F, -3.3F, -11.4F, 5.0F, 7.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 4.5F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(110, 0).addBox(-2.0F, -11.4F, -2.5F, 4.0F, 8.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F))
                        .texOffs(30, 19).addBox(-3.0F, -6.1F, -3.5F, 6.0F, 8.0F, 7.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.5F, -8.4F, 0.52F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(92, 19).addBox(-2.5F, -3.5F, -3.6F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F))
                        .texOffs(64, 35).addBox(-1.5F, -2.2F, -7.6F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(110, 13).addBox(-1.5F, -2.45F, -8.5F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -10.4F, -1.0F, -0.4F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 35).addBox(-1.5F, -4.2F, -0.5F, 3.0F, 5.0F, 1.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F))
                            .texOffs(86, 44).addBox(-1.0F, -5.25F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.35F, -0.1F)),
                    PartPose.offsetAndRotation(1.9F * out, -3.0F, 0.7F, -0.15F, -0.4F * out, 0.95F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(80, 35).addBox(-1.5F, 0.0F, -4.7F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.35F, 0.05F, -0.25F)),
                PartPose.offset(0.0F, 0.2F, -2.6F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A buck's antlers, opening into a broad palm with snags down the back.
            PartDefinition hard = head.addOrReplaceChild(side + "hard", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 35).addBox(-1.0F, -3.44F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.08F, -0.4F)),
                    PartPose.offsetAndRotation(1.2F * out, -3.5F, -0.2F, -0.55F, 0.0F, 0.62F * out));
            hard.addOrReplaceChild(side + "hard_brow", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 13).addBox(-0.5F, -2.7F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.05F, -0.14F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -0.6F, -0.3F, 1.35F, 0.0F, -0.2F * out));
            PartDefinition hardBeam = hard.addOrReplaceChild(side + "hard_beam", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 44).addBox(-1.0F, -3.76F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.08F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, 0.35F, 0.0F, -0.18F * out));
            hardBeam.addOrReplaceChild(side + "hard_trez", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 13).addBox(-0.5F, -2.54F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.05F, -0.3F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -1.6F, -0.2F, 1.05F, 0.0F, -0.1F * out));
            PartDefinition hardPalm = hardBeam.addOrReplaceChild(side + "hard_palm", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 19).addBox(-0.5F, -5.64F, -1.66F, 1.0F, 6.0F, 5.0F, new CubeDeformation(0.0F, -0.04F, -0.26F)),
                    PartPose.offsetAndRotation(0.0F, -3.04F, 0.0F, 0.12F, 0.0F, -0.12F * out));
            hardPalm.addOrReplaceChild(side + "hard_snag_0", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 35).addBox(-0.5F, -2.35F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.35F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -5.44F, -0.72F, 0.25F, 0.0F, 0.0F));
            hardPalm.addOrReplaceChild(side + "hard_snag_1", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 44).addBox(-0.5F, -2.3F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -5.52F, 0.64F, -0.1F, 0.0F, 0.0F));
            hardPalm.addOrReplaceChild(side + "hard_snag_2", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 44).addBox(-0.5F, -2.35F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.35F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -5.44F, 2.08F, -0.4F, 0.0F, 0.0F));
            hardPalm.addOrReplaceChild(side + "hard_snag_3", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 44).addBox(-0.5F, -2.35F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.35F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -3.68F, 2.48F, -0.95F, 0.0F, 0.0F));
            hardPalm.addOrReplaceChild(side + "hard_snag_4", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 44).addBox(-0.5F, -2.45F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.25F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -1.92F, 2.4F, -1.3F, 0.0F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // In velvet, the palm only starting.
            PartDefinition velvet = head.addOrReplaceChild(side + "velvet", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 44).addBox(-1.0F, -2.49F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.15F, -0.18F, -0.15F)),
                    PartPose.offsetAndRotation(1.2F * out, -3.5F, -0.2F, -0.55F, 0.0F, 0.62F * out));
            velvet.addOrReplaceChild(side + "velvet_brow", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 44).addBox(-0.5F, -1.825F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.05F, 0.035F, 0.05F)),
                    PartPose.offsetAndRotation(0.0F, -0.6F, -0.3F, 1.35F, 0.0F, -0.2F * out));
            PartDefinition velvetBeam = velvet.addOrReplaceChild(side + "velvet_beam", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 44).addBox(-1.0F, -2.71F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.15F, -0.18F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, -2.2F, 0.0F, 0.35F, 0.0F, -0.18F * out));
            velvetBeam.addOrReplaceChild(side + "velvet_trez", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 44).addBox(-0.5F, -1.715F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.175F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -1.1F, -0.2F, 1.05F, 0.0F, -0.1F * out));
            velvetBeam.addOrReplaceChild(side + "velvet_palm", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 35).addBox(-0.5F, -4.315F, -1.86F, 1.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, -0.465F, -0.46F)),
                    PartPose.offsetAndRotation(0.0F, -2.09F, 0.0F, 0.12F, 0.0F, -0.12F * out));
        }
        // A long tail, black down the back, never still.
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(38, 35).addBox(-1.5F, -0.3F, -1.05F, 3.0F, 7.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -4.9F, 9.7F, 0.18F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 19).addBox(-1.5F, -3.088F, -2.5F, 3.0F, 8.0F, 5.0F, new CubeDeformation(-0.05F, -0.15F, -0.25F))
                            .texOffs(8, 44).addBox(-1.5F, 3.812F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F)),
                    PartPose.offset(2.6F * out, 10.688F, -7.4F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 44).addBox(-1.0F, -0.75F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.05F, -0.3F))
                            .texOffs(48, 35).addBox(-1.0F, 0.4F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F)),
                    PartPose.offset(0.0F, 4.712F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 44).addBox(-1.5F, -0.1F, -1.724F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, -0.1F)),
                    PartPose.offset(0.0F, 6.8F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 19).addBox(-2.0F, -3.64F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(-0.35F, -0.15F, 0.05F))
                            .texOffs(14, 35).addBox(-1.5F, 4.294F, -1.35F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.35F, -0.066F, -0.4F)),
                    PartPose.offset(2.5F * out, 6.572F, 6.6F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 35).addBox(-1.5F, -1.4F, -1.25F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.45F, -0.4F, -0.15F))
                            .texOffs(56, 35).addBox(-1.0F, 0.6F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.15F, -0.2F, 0.0F)),
                    PartPose.offset(0.0F, 8.428F, 1.3F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 44).addBox(-1.5F, -0.1F, -1.724F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, -0.1F)),
                    PartPose.offset(0.0F, 7.2F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(FallowDeerEntity deer, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(deer, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 1.0F);
        boolean adultBuck = deer.isBuck() && !young;
        show(adultBuck && deer.getAntlers() == FallowDeerEntity.Antlers.VELVET, velvet);
        show(adultBuck && deer.getAntlers() == FallowDeerEntity.Antlers.HARD, hard);
        tail.zRot += Mth.sin(ageInTicks * 0.6F) * 0.2F * Math.min(1.0F, limbSwingAmount);
        if (deer.isLeaping()) {
            leap();
        }
    }
}
