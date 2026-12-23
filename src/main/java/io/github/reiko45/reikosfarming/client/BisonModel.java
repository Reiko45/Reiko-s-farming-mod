package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bison.BisonEntity;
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
 * A bison: a great hump over its shoulders and a head hung low under a shaggy mop, with short black horns and a beard, and hindquarters that
 * look as though they belong to something smaller. Over its front it wears a cape of long hair, and chaps on its forelegs, which come off at
 * shearing. Texture 256x256.
 */
public class BisonModel extends HoofedModel<BisonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("bison"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.849F;

    private final ModelPart[] horns;
    private final ModelPart beard;
    private final ModelPart[] winterCoat;
    private final ModelPart cape;

    public BisonModel(ModelPart root) {
        super(root);
        this.horns = new ModelPart[] {find("right_horn"), find("left_horn")};
        this.beard = find("beard");
        this.winterCoat = new ModelPart[] {find("cape"), find("right_chaps"), find("left_chaps")};
        this.cape = find("cape");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(66, 0).addBox(-8.0F, -8.5F, -14.8F, 16.0F, 17.0F, 14.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(156, 0).addBox(-7.0F, -5.9F, -1.4F, 14.0F, 14.0F, 8.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                        .texOffs(200, 0).addBox(-6.5F, -5.2F, 6.0F, 13.0F, 13.0F, 9.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(142, 57).addBox(-4.5F, -9.65F, -14.1F, 9.0F, 2.0F, 13.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F))
                        .texOffs(98, 74).addBox(-4.5F, -4.5F, 14.05F, 9.0F, 9.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.45F))
                        .texOffs(96, 57).addBox(-4.5F, -7.2F, -1.2F, 9.0F, 2.0F, 14.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 5.1F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(216, 37).addBox(-4.5F, -6.7F, -5.5F, 9.0F, 6.0F, 11.0F, new CubeDeformation(0.0F, -0.1F, -0.3F))
                        .texOffs(38, 37).addBox(-5.5F, -3.8F, -6.5F, 11.0F, 6.0F, 13.0F, new CubeDeformation(0.0F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.7F, -13.2F, 1.35F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 37).addBox(-5.0F, -6.348F, -6.6F, 10.0F, 11.0F, 9.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(74, 74).addBox(-3.5F, -1.948F, -10.8F, 7.0F, 7.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.4F))
                        .texOffs(230, 23).addBox(-3.0F, -1.948F, -11.6F, 6.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(186, 57).addBox(-5.5F, -8.9F, -6.4F, 11.0F, 6.0F, 9.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(138, 74).addBox(-4.0F, -9.6F, -5.2F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -6.2F, -0.4F, -0.93F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(126, 23).addBox(-3.0F, -0.2F, -4.5F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.1F)),
                PartPose.offset(0.0F, 4.052F, -5.6F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(246, 23).addBox(-1.5F, -4.0F, -0.5F, 3.0F, 5.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                            .texOffs(124, 31).addBox(-1.0F, -5.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(4.6F * out, -2.4F, 0.2F, 0.0F, -0.35F * out, 1.75F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Short black horns, out and up.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 31).addBox(left ? -1.1F : -2.9F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(4.6F * out, -4.6F, -2.6F, 0.0F, 0.0F, -0.1F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 31).addBox(left ? -0.95F : -1.05F, -3.3F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(2.2F * out, 0.2F, 0.0F, 0.0F, 0.0F, 0.18F * out));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 31).addBox(-1.0F, -2.4F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, -2.8F, 0.0F, 0.0F, 0.0F, -0.38F * out));
        }
        // A beard that nearly sweeps the ground.
        head.addOrReplaceChild("beard", CubeListBuilder.create()
                        .texOffs(226, 57).addBox(-3.0F, -0.9F, -2.2F, 6.0F, 9.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(244, 0).addBox(-1.5F, -0.0F, -3.1F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 3.6F, -4.6F, -0.1F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(246, 57).addBox(-1.0F, -0.7F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.1F, 15.3F, 0.2F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tuft", CubeListBuilder.create()
                        .texOffs(244, 13).addBox(-1.5F, -0.2F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 6.6F, 0.0F));
        // The hump over its shoulders, higher than its head.
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(114, 37).addBox(-6.0F, -3.3F, -5.6F, 12.0F, 5.0F, 13.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                        .texOffs(38, 74).addBox(-4.5F, -5.1F, -4.2F, 9.0F, 3.0F, 9.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -8.4F, -6.4F, -0.06F, 0.0F, 0.0F));
        // Its winter cape, which comes off at shearing.
        body.addOrReplaceChild("cape", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-9.0F, -9.8F, -16.2F, 18.0F, 22.0F, 15.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(0, 57).addBox(-7.0F, -12.0F, -15.4F, 14.0F, 3.0F, 14.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F))
                        .texOffs(0, 74).addBox(-5.0F, -14.1F, -13.0F, 10.0F, 3.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(126, 0).addBox(-6.5F, -7.3F, -17.6F, 13.0F, 21.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(56, 57).addBox(-8.5F, -8.8F, -2.0F, 17.0F, 14.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(164, 37).addBox(-2.5F, -3.848F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F))
                            .texOffs(148, 23).addBox(-2.0F, 5.052F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                    PartPose.offset(4.4F * out, 12.448F, -9.6F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 31).addBox(-2.0F, -0.75F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.45F, -0.05F, -0.2F))
                            .texOffs(96, 31).addBox(-1.5F, 0.8F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F, -0.0F, 0.0F)),
                    PartPose.offset(0.0F, 5.952F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(166, 23).addBox(-2.0F, 0.0F, -2.836F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                    PartPose.offset(0.0F, 3.6F, 0.0F));
            // Long hair on its forelegs, down past the knee.
            frontLeg.addOrReplaceChild(side + "chaps", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 37).addBox(-3.0F, -1.2F, -4.0F, 6.0F, 11.0F, 8.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(190, 37).addBox(-2.5F, -4.02F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                            .texOffs(120, 74).addBox(-2.0F, 4.742F, -1.95F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.2F, -0.338F, -0.2F)),
                    PartPose.offset(3.8F * out, 7.996F, 10.6F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(202, 23).addBox(-2.0F, -1.4F, -1.75F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.45F, -0.4F, -0.15F))
                            .texOffs(218, 23).addBox(-1.5F, 0.7F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.15F, -0.1F, 0.0F)),
                    PartPose.offset(0.0F, 9.604F, 1.1F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(184, 23).addBox(-2.0F, 0.0F, -2.836F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                    PartPose.offset(0.0F, 4.4F, 0.0F));
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(BisonEntity bison, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(bison, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.85F);
        show(!young, horns);
        show(!young, beard);
        show(!bison.isShorn() || young, winterCoat);
        cape.zRot = Mth.sin(limbSwing * 0.6662F) * 0.02F * Math.min(1.0F, limbSwingAmount);
        if (bison.isAggressive()) {
            // Charging, its head goes down and its tail stands up stiff.
            lower(0.15F, 0.25F);
            tail.xRot = 1.7F;
            tail.zRot = 0.0F;
        }
    }
}
