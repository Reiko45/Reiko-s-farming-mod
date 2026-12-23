package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.elk.MooseEntity;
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
 * A moose: the biggest deer of all, high in the shoulder under a hump, on long pale legs, with a long face and an overhanging nose, a bell
 * of skin and hair swinging from its throat, and on a bull a pair of broad palms edged with points. Texture 128x128.
 */
public class MooseModel extends HoofedModel<MooseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("moose"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.965F;

    private final ModelPart[] velvet;
    private final ModelPart[] hard;
    private final ModelPart bell;

    public MooseModel(ModelPart root) {
        super(root);
        this.velvet = pair("velvet");
        this.hard = pair("hard");
        this.bell = find("bell");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -7.5F, -13.3F, 12.0F, 15.0F, 11.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F))
                        .texOffs(46, 0).addBox(-5.0F, -6.9F, -3.6F, 10.0F, 13.0F, 9.0F, new CubeDeformation(0.0F, -0.4F, -0.4F))
                        .texOffs(84, 0).addBox(-5.0F, -5.9F, 4.3F, 10.0F, 12.0F, 9.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F))
                        .texOffs(54, 45).addBox(-3.5F, -5.2F, -14.6F, 7.0F, 10.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F))
                        .texOffs(60, 60).addBox(-3.5F, -5.0F, 12.3F, 7.0F, 8.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F)),
                PartPose.offset(0.0F, 0.4F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 45).addBox(-3.0F, -9.8F, -4.0F, 6.0F, 7.0F, 8.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F))
                        .texOffs(26, 26).addBox(-4.0F, -5.9F, -5.0F, 8.0F, 8.0F, 10.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, -11.2F, 1.02F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 45).addBox(-3.0F, -4.5F, -4.8F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(72, 45).addBox(-2.5F, -2.3F, -10.1F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F))
                        .texOffs(40, 60).addBox(-2.5F, -1.5F, -13.4F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(12, 71).addBox(-2.0F, -2.7F, -11.4F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -7.8F, -1.0F, -0.7F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 71).addBox(-1.5F, -4.6F, -0.5F, 3.0F, 5.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                            .texOffs(122, 18).addBox(-1.0F, -6.1F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(2.7F * out, -2.7F, 1.3F, -0.55F, -0.45F * out, 1.25F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(90, 60).addBox(-2.0F, -0.4F, -6.6F, 4.0F, 2.0F, 7.0F, new CubeDeformation(-0.35F, -0.15F, 0.05F)),
                PartPose.offset(0.0F, 2.0F, -4.2F));
        // The flap of skin and hair under its throat.
        head.addOrReplaceChild("bell", CubeListBuilder.create()
                        .texOffs(0, 71).addBox(-1.5F, -0.8F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 1.2F, -2.4F, -0.15F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Palms as broad as its chest, held out like cupped hands.
            PartDefinition hard = head.addOrReplaceChild(side + "hard", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 22).addBox(left ? -0.8F : -4.2F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(2.2F * out, -4.0F, 0.4F, 0.0F, 0.0F, -0.12F * out));
            PartDefinition hardPalm = hard.addOrReplaceChild(side + "hard_palm", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 45).addBox(-4.0F, -9.4F, -0.5F, 8.0F, 10.0F, 1.0F),
                    PartPose.offsetAndRotation(3.6F * out, 0.0F, 0.0F, -0.62F, -0.12F * out, 1.18F * out));
            hardPalm.addOrReplaceChild(side + "hard_finger_0", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 31).addBox(-0.5F, -3.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(3.4F * out, -5.17F, 0.0F, 0.12F, 0.0F, 1.0F * out));
            hardPalm.addOrReplaceChild(side + "hard_finger_1", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 0).addBox(-0.5F, -4.2F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(3.6F * out, -8.46F, 0.0F, 0.12F, 0.0F, 0.62F * out));
            hardPalm.addOrReplaceChild(side + "hard_finger_2", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 6).addBox(-0.5F, -4.3F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(1.7F * out, -9.4F, 0.0F, 0.12F, 0.0F, 0.26F * out));
            hardPalm.addOrReplaceChild(side + "hard_finger_3", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 12).addBox(-0.5F, -4.2F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(-0.4F * out, -9.4F, 0.0F, 0.12F, 0.0F, 0.0F));
            hardPalm.addOrReplaceChild(side + "hard_finger_4", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 36).addBox(-0.5F, -3.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(-2.4F * out, -9.4F, 0.0F, 0.12F, 0.0F, -0.24F * out));
            hardPalm.addOrReplaceChild(side + "hard_finger_5", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 71).addBox(-0.5F, -3.2F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(-3.7F * out, -7.99F, 0.0F, 0.12F, 0.0F, -0.62F * out));
            PartDefinition hardBrow = hard.addOrReplaceChild(side + "hard_brow", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 71).addBox(-2.0F, -4.7F, -0.5F, 4.0F, 5.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(3.2F * out, 0.1F, -0.2F, 0.95F, -0.25F * out, 0.2F * out));
            hardBrow.addOrReplaceChild(side + "hard_finger_6", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 22).addBox(-0.5F, -2.6F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.05F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(1.4F * out, -4.4F, 0.0F, 0.12F, 0.0F, 0.3F * out));
            hardBrow.addOrReplaceChild(side + "hard_finger_7", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 71).addBox(-0.5F, -3.3F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.05F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -4.4F, 0.0F, 0.12F, 0.0F, 0.02F * out));
            hardBrow.addOrReplaceChild(side + "hard_finger_8", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 22).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.05F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(-1.3F * out, -4.4F, 0.0F, 0.12F, 0.0F, -0.28F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // In velvet: small, thick and blunt.
            PartDefinition velvet = head.addOrReplaceChild(side + "velvet", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 22).addBox(left ? -0.8F : -4.2F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(2.2F * out, -4.0F, 0.4F, 0.0F, 0.0F, -0.12F * out));
            velvet.addOrReplaceChild(side + "velvet_palm", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 60).addBox(-2.5F, -6.114F, -1.0F, 5.0F, 7.0F, 2.0F, new CubeDeformation(0.03F, -0.236F, -0.15F)),
                    PartPose.offsetAndRotation(3.6F * out, 0.0F, 0.0F, -0.62F, -0.12F * out, 1.18F * out));
            velvet.addOrReplaceChild(side + "velvet_brow", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 80).addBox(-1.5F, -2.864F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.384F, -0.012F, -0.2F)),
                    PartPose.offsetAndRotation(3.2F * out, 0.1F, -0.2F, 0.95F, -0.25F * out, 0.2F * out));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(122, 26).addBox(-1.0F, -0.6F, -0.6F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -4.3F, 13.6F, 0.22F, 0.0F, 0.0F));
        // The hump over its shoulders.
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(84, 26).addBox(-4.0F, -2.4F, -3.6F, 8.0F, 4.0F, 11.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(12, 60).addBox(-3.0F, -3.6F, -2.8F, 6.0F, 2.0F, 8.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -6.6F, -8.6F, -0.13F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 26).addBox(-2.0F, -4.18F, -3.5F, 4.0F, 11.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                            .texOffs(76, 71).addBox(-1.5F, 5.92F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                    PartPose.offset(3.6F * out, 7.58F, -9.4F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 71).addBox(-1.5F, -0.75F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.05F, -0.05F))
                            .texOffs(78, 60).addBox(-1.5F, 0.7F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, -0.35F)),
                    PartPose.offset(0.0F, 6.82F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 71).addBox(-2.0F, -0.4F, -2.32F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.45F, -0.4F, 0.0F)),
                    PartPose.offset(0.0F, 7.4F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 26).addBox(-2.5F, -4.4F, -4.0F, 5.0F, 11.0F, 8.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                            .texOffs(112, 45).addBox(-1.5F, 5.69F, -1.8F, 3.0F, 6.0F, 5.0F, new CubeDeformation(0.0F, -0.11F, -0.4F)),
                    PartPose.offset(3.2F * out, 2.82F, 8.8F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 71).addBox(-1.5F, -1.4F, -1.75F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, -0.35F))
                            .texOffs(0, 60).addBox(-1.5F, 0.6F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                    PartPose.offset(0.0F, 10.78F, 1.4F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 71).addBox(-2.0F, -0.4F, -2.32F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.45F, -0.4F, 0.0F)),
                    PartPose.offset(0.0F, 8.2F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(MooseEntity moose, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(moose, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.85F);
        BigDeerEntity.Antlers antlers = young || !moose.isBull() ? BigDeerEntity.Antlers.NONE : moose.getAntlers();
        show(antlers == BigDeerEntity.Antlers.VELVET, velvet);
        show(antlers == BigDeerEntity.Antlers.HARD, hard);
        show(!young, bell);
        bell.xRot += Mth.sin(limbSwing * 1.3324F) * 0.2F * limbSwingAmount;
        bell.zRot += Mth.sin(ageInTicks * 0.05F) * 0.08F;
        if (moose.isAggressive()) {
            // Charging, it drops its head and lays its ears back.
            lower(0.3F, 0.35F);
        }
    }
}
