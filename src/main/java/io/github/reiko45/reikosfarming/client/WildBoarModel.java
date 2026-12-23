package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.boar.WildBoarEntity;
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
 * A wild boar: deep in front and narrow behind, with a comb of long bristles along its back, a long wedge of a head ending in a flat disc,
 * whiskery cheeks, and on a grown male a pair of tusks. Piglets are striped like humbugs. Texture 128x128.
 */
public class WildBoarModel extends HoofedModel<WildBoarEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("wild_boar"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.631F;

    private final ModelPart[] tusks;
    private final ModelPart crest;

    public WildBoarModel(ModelPart root) {
        super(root);
        this.tusks = new ModelPart[] {find("right_tusk"), find("left_tusk")};
        this.crest = find("crest");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -7.5F, -11.3F, 12.0F, 15.0F, 10.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(44, 0).addBox(-6.0F, -6.3F, -2.1F, 12.0F, 13.0F, 7.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                        .texOffs(82, 0).addBox(-5.5F, -5.5F, 4.3F, 11.0F, 12.0F, 7.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(96, 41).addBox(-3.5F, -8.55F, -10.7F, 7.0F, 2.0F, 9.0F, new CubeDeformation(0.0F, -0.35F, -0.4F))
                        .texOffs(54, 41).addBox(-4.5F, -4.8F, -12.5F, 9.0F, 10.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                        .texOffs(64, 55).addBox(-4.0F, -4.4F, 10.8F, 8.0F, 8.0F, 1.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 41).addBox(-4.0F, -5.0F, -4.5F, 8.0F, 5.0F, 9.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(0, 25).addBox(-5.0F, -2.9F, -5.5F, 10.0F, 5.0F, 11.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -9.9F, 1.42F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(66, 25).addBox(-4.0F, -4.4F, -4.9F, 8.0F, 8.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F))
                        .texOffs(24, 55).addBox(-3.0F, -3.2F, -8.0F, 6.0F, 6.0F, 4.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                        .texOffs(44, 55).addBox(-2.5F, -1.85F, -12.2F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, -0.05F, -0.2F))
                        .texOffs(110, 55).addBox(-2.5F, -2.2F, -13.2F, 5.0F, 4.0F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -4.2F, -0.6F, -1.08F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears that stand up, with a fringe.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 8).addBox(-1.5F, -4.1F, -0.5F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(52, 20).addBox(-1.0F, -5.15F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.35F, -0.1F)),
                    PartPose.offsetAndRotation(2.8F * out, -3.6F, 0.6F, -0.18F, -0.35F * out, 0.45F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 55).addBox(-2.0F, -0.45F, -7.2F, 4.0F, 2.0F, 8.0F, new CubeDeformation(-0.4F, -0.25F, -0.4F)),
                PartPose.offset(0.0F, 2.0F, -4.2F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A boar's tusks, up out of the sides of its mouth.
            PartDefinition tusk = head.addOrReplaceChild(side + "tusk", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 14).addBox(-1.0F, -2.3F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(1.9F * out, 0.9F, -8.6F, -0.3F, 0.0F, 0.42F * out));
            tusk.addOrReplaceChild(side + "tusk_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 20).addBox(-0.5F, -1.7F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F)),
                    PartPose.offsetAndRotation(0.0F, -1.8F, 0.0F, -0.35F, 0.0F, -0.45F * out));
        }
        // A thin tail with a tassel.
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(118, 0).addBox(-1.0F, -0.7F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(44, 20).addBox(-1.0F, 4.5F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -3.4F, 11.5F, 0.22F, 0.0F, 0.0F));
        // The bristles along its back, that it can put up.
        body.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(96, 25).addBox(-1.0F, -11.2F, -10.4F, 2.0F, 5.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(76, 41).addBox(-1.0F, -9.6F, -1.6F, 2.0F, 4.0F, 8.0F, new CubeDeformation(0.05F, -0.15F, 0.05F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 41).addBox(-2.0F, -3.04F, -3.0F, 4.0F, 8.0F, 6.0F)
                            .texOffs(0, 65).addBox(-1.5F, 4.06F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                    PartPose.offset(3.7F * out, 14.24F, -8.3F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 65).addBox(-1.5F, -0.75F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.05F, -0.4F))
                            .texOffs(56, 65).addBox(-1.5F, 0.5F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                    PartPose.offset(0.0F, 4.96F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 65).addBox(-1.5F, -0.1F, -2.272F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                    PartPose.offset(0.0F, 3.0F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 25).addBox(-2.5F, -3.66F, -3.5F, 5.0F, 9.0F, 7.0F, new CubeDeformation(-0.35F, -0.25F, -0.15F))
                            .texOffs(82, 55).addBox(-1.5F, 4.136F, -1.55F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, -0.104F, -0.1F)),
                    PartPose.offset(3.3F * out, 10.368F, 7.7F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 55).addBox(-1.5F, -1.4F, -1.75F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, -0.4F, -0.35F))
                            .texOffs(68, 65).addBox(-1.5F, 0.8F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                    PartPose.offset(0.0F, 8.232F, 0.9F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 65).addBox(-1.5F, -0.1F, -2.272F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                    PartPose.offset(0.0F, 3.6F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(WildBoarEntity boar, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(boar, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.8F);
        show(boar.hasTusks(), tusks);
        // A stiff, quick trot, its tail swishing.
        tail.zRot += Mth.sin(ageInTicks * 0.3F) * 0.2F;
        crest.yScale = young ? 0.5F : 1.0F;

        float nose = boar.getNose(partialTick);
        if (nose > 0.0F) {
            // Snout down in the earth, shoving and working it from side to side.
            neck.xRot += 0.45F * nose;
            neck.y += 1.5F * nose;
            head.xRot += 0.25F * nose;
            head.yRot += Mth.sin(ageInTicks * 1.3F) * 0.2F * nose;
            neck.z += Mth.sin(ageInTicks * 2.6F) * 0.5F * nose;
        }
    }
}
