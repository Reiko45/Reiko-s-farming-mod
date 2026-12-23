package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.muskox.MuskOxEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A musk ox: a low, broad body in a skirt of hair that nearly hides its pale legs, a hump and a pale saddle on its back, and horns that meet in
 * a boss over its brow, drop down its cheeks and hook up at the ends. Texture 256x256, and its qiviut's own, 256x128.
 */
public class MuskOxModel extends HoofedModel<MuskOxEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("musk_ox"), "main");
    public static final ModelLayerLocation QIVIUT_LAYER = new ModelLayerLocation(ReikosFarming.id("musk_ox"), "qiviut");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.843F;

    private final ModelPart[] horns;

    public MuskOxModel(ModelPart root) {
        super(root);
        this.horns = new ModelPart[] {find("right_horn"), find("left_horn")};
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 46).addBox(-7.0F, -6.5F, -11.3F, 14.0F, 13.0F, 10.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(90, 25).addBox(-7.0F, -6.5F, -2.4F, 14.0F, 13.0F, 7.0F, new CubeDeformation(-0.2F))
                        .texOffs(132, 25).addBox(-7.0F, -6.5F, 4.0F, 14.0F, 13.0F, 7.0F, new CubeDeformation(-0.15F, -0.15F, 0.05F))
                        .texOffs(0, 0).addBox(-10.0F, -9.4F, -12.5F, 20.0F, 21.0F, 25.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F))
                        .texOffs(90, 0).addBox(-8.5F, -10.3F, -11.7F, 17.0F, 2.0F, 23.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                        .texOffs(222, 0).addBox(-7.0F, -7.8F, 11.7F, 14.0F, 18.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(174, 25).addBox(-8.0F, -7.4F, -13.9F, 16.0F, 18.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F))
                        .texOffs(92, 46).addBox(-6.5F, -13.0F, -11.6F, 13.0F, 5.0F, 11.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(14, 69).addBox(-5.0F, -13.9F, -10.4F, 10.0F, 2.0F, 8.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, 6.9F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(140, 46).addBox(-4.0F, -6.0F, -5.0F, 8.0F, 6.0F, 10.0F, new CubeDeformation(0.0F, -0.4F, -0.3F))
                        .texOffs(48, 46).addBox(-5.0F, -3.1F, -6.0F, 10.0F, 5.0F, 12.0F, new CubeDeformation(0.0F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.5F, -9.6F, 1.25F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(210, 25).addBox(-4.5F, -5.204F, -6.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F))
                        .texOffs(50, 69).addBox(-3.5F, -1.904F, -9.7F, 7.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.1F))
                        .texOffs(80, 63).addBox(-2.5F, -2.204F, -10.75F, 5.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.45F))
                        .texOffs(88, 69).addBox(-5.0F, -6.6F, -5.0F, 10.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, -0.6F, -1.01F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(118, 69).addBox(-3.0F, -0.35F, -4.3F, 6.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F)),
                PartPose.offset(0.0F, 3.096F, -5.2F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(246, 46).addBox(-1.5F, -3.1F, -0.5F, 3.0F, 4.0F, 1.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                            .texOffs(222, 20).addBox(-1.0F, -4.2F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(4.0F * out, -2.0F, 0.6F, 0.0F, -0.5F * out, 1.9F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Each horn drops down its cheek, then hooks out and up.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 69).addBox(left ? -1.2F : -1.8F, -1.4F, -2.0F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(4.6F * out, -5.0F, -2.6F, 0.12F, 0.0F, -0.08F * out));
            PartDefinition hornHook = horn.addOrReplaceChild(side + "horn_hook", CubeListBuilder.create().mirror(left)
                            .texOffs(246, 25).addBox(left ? -0.95F : -1.05F, -1.1F, -1.5F, 2.0F, 5.0F, 3.0F, new CubeDeformation(-0.05F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(0.4F * out, 4.6F, 0.0F, -0.25F, 0.35F * out, -0.95F * out));
            hornHook.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(246, 33).addBox(-1.0F, -0.8F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 3.2F, 0.0F, -0.55F, 0.0F, -0.85F * out));
        }
        head.addOrReplaceChild("beard", CubeListBuilder.create()
                        .texOffs(176, 46).addBox(-3.5F, -0.8F, -3.8F, 7.0F, 8.0F, 7.0F, new CubeDeformation(-0.25F, -0.15F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, 3.2F, -2.6F, 0.05F, 0.0F, 0.0F));
        neck.addOrReplaceChild("neck_mane", CubeListBuilder.create()
                        .texOffs(170, 0).addBox(-6.0F, -5.4F, -7.4F, 12.0F, 9.0F, 14.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(108, 63).addBox(-2.0F, 0.0F, 0.1F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -5.9F, 10.7F, 0.12F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(226, 46).addBox(-2.5F, -2.66F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                            .texOffs(48, 63).addBox(-2.0F, 3.44F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F)),
                    PartPose.offset(5.0F * out, 15.06F, -7.8F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 63).addBox(-2.0F, -0.75F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.25F, -0.0F, -0.05F))
                            .texOffs(94, 63).addBox(-1.5F, 0.8F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.0F, -0.4F)),
                    PartPose.offset(0.0F, 4.34F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(140, 69).addBox(-2.0F, 0.0F, -2.852F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                    PartPose.offset(0.0F, 2.6F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(204, 46).addBox(-2.5F, -3.26F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(-0.3F))
                            .texOffs(72, 69).addBox(-2.0F, 3.346F, -1.75F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.3F, -0.294F, -0.1F)),
                    PartPose.offset(5.0F * out, 11.948F, 7.8F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(176, 69).addBox(-2.0F, -1.4F, -1.75F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.25F, -0.35F, 0.0F))
                            .texOffs(192, 69).addBox(-1.5F, 0.4F, -2.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                    PartPose.offset(0.0F, 7.252F, 0.5F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(158, 69).addBox(-2.0F, 0.0F, -2.852F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                    PartPose.offset(0.0F, 2.8F, 0.0F));
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(MuskOxEntity muskOx, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(muskOx, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.7F);
        show(!young, horns);
        if (muskOx.isRingedUp() && !young) {
            // In the ring: head down, horns to the front.
            lower(0.12F, 0.2F);
        }
    }

    /** The qiviut: its soft underwool, coming out in tufts over its back and sides, on a texture of its own. */
    public static LayerDefinition createQiviutLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-10.5F, -9.9F, -13.0F, 21.0F, 14.0F, 26.0F, new CubeDeformation(-0.35F, -0.35F, -0.05F))
                        .texOffs(94, 0).addBox(-9.0F, -10.8F, -12.2F, 18.0F, 3.0F, 24.0F, new CubeDeformation(-0.25F, -0.35F, -0.25F))
                        .texOffs(40, 40).addBox(-8.0F, -8.3F, 11.2F, 16.0F, 11.0F, 3.0F, new CubeDeformation(-0.45F, -0.15F, -0.25F))
                        .texOffs(0, 40).addBox(-8.5F, -8.4F, -14.4F, 17.0F, 12.0F, 3.0F, new CubeDeformation(-0.35F, -0.45F, -0.05F))
                        .texOffs(178, 0).addBox(-7.0F, -13.5F, -12.6F, 14.0F, 6.0F, 13.0F, new CubeDeformation(-0.05F, -0.35F, -0.45F))
                        .texOffs(94, 27).addBox(-5.5F, -14.4F, -10.9F, 11.0F, 3.0F, 9.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F)),
                PartPose.offset(0.0F, 6.9F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }
}
