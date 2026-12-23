package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ox.OxEntity;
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
 * An ox: long and deep, with a dewlap under its throat, a broad head in a rope halter, horns like a lyre, and a long tail with a switch of hair.
 * At work it wears a yoke, a carved beam with a bow of bent wood. Texture 256x128.
 */
public class OxModel extends HoofedModel<OxEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("ox"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.9F;

    private final ModelPart[] horns;
    private final ModelPart yoke;

    public OxModel(ModelPart root) {
        super(root);
        this.horns = new ModelPart[] {find("right_horn"), find("left_horn")};
        this.yoke = find("yoke");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.5F, -8.0F, -13.2F, 17.0F, 16.0F, 11.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                        .texOffs(56, 0).addBox(-8.5F, -7.3F, -3.0F, 17.0F, 15.0F, 8.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(106, 0).addBox(-7.5F, -7.7F, 4.3F, 15.0F, 14.0F, 9.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(76, 27).addBox(-5.0F, -9.15F, -4.1F, 10.0F, 2.0F, 16.0F, new CubeDeformation(-0.2F, -0.35F, -0.1F))
                        .texOffs(196, 27).addBox(-5.0F, -3.7F, -14.6F, 10.0F, 11.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(38, 47).addBox(-5.0F, -7.1F, 12.25F, 10.0F, 9.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.45F))
                        .texOffs(0, 47).addBox(-5.0F, -9.2F, -12.2F, 10.0F, 2.0F, 9.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 3.7F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(128, 27).addBox(-4.0F, -9.4F, -5.0F, 8.0F, 7.0F, 10.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(184, 0).addBox(-5.5F, -5.1F, -6.5F, 11.0F, 7.0F, 13.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(180, 27).addBox(0.0F, -7.0F, -8.4F, 0.0F, 11.0F, 3.4F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, -3.4F, -10.6F, 1.12F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(40, 27).addBox(-4.5F, -5.752F, -6.8F, 9.0F, 10.0F, 9.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(62, 47).addBox(-3.5F, -1.952F, -11.3F, 7.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F))
                        .texOffs(60, 58).addBox(-3.5F, -2.152F, -12.4F, 7.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F))
                        .texOffs(118, 47).addBox(-3.0F, -6.5F, -4.5F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, -0.1F))
                        .texOffs(0, 27).addBox(-5.0F, -5.8F, -7.3F, 10.0F, 10.0F, 10.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                        .texOffs(220, 27).addBox(-4.0F, -2.1F, -11.6F, 8.0F, 7.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -8.2F, -0.8F, -0.98F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(142, 47).addBox(-3.0F, -0.25F, -5.3F, 6.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, -0.25F, -0.3F)),
                PartPose.offset(0.0F, 3.248F, -5.8F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(246, 27).addBox(-1.5F, -5.1F, -0.5F, 3.0F, 6.0F, 1.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                            .texOffs(100, 23).addBox(-1.0F, -6.2F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(4.2F * out, -3.2F, 0.8F, 0.0F, -0.3F * out, 1.6F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Each horn sweeps out, curves up, and turns its tip forward: a lyre.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 58).addBox(left ? -1.2F : -4.8F, -1.5F, -1.5F, 6.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(3.6F * out, -5.4F, 0.2F, 0.0F, -0.15F * out, -0.1F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(132, 58).addBox(left ? -0.9F : -4.1F, -1.5F, -1.5F, 5.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(4.2F * out, 0.2F, 0.0F, 0.0F, 0.0F, -0.72F * out));
            PartDefinition hornEnd = hornMiddle.addOrReplaceChild(side + "horn_end", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 23).addBox(left ? -0.7F : -3.3F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(3.4F * out, 0.1F, 0.0F, 0.0F, 0.45F * out, -0.42F * out));
            hornEnd.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(232, 18).addBox(left ? -0.75F : -2.25F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.45F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(2.7F * out, 0.0F, 0.0F, 0.0F, 0.35F * out, -0.25F * out));
        }
        // A long tail, with a switch of hair for the flies.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(188, 27).addBox(-1.0F, -0.6F, -1.0F, 2.0F, 12.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -7.1F, 13.5F, 0.12F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tuft", CubeListBuilder.create()
                        .texOffs(234, 47).addBox(-1.5F, -0.1F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offset(0.0F, 10.8F, 0.0F));
        // The yoke: a carved beam over its neck, and a bow of bent wood under it.
        body.addOrReplaceChild("yoke", CubeListBuilder.create()
                        .texOffs(30, 58).addBox(-6.0F, -9.4F, -1.5F, 12.0F, 3.0F, 3.0F)
                        .texOffs(96, 58).addBox(-11.6F, -8.8F, -1.5F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(114, 58).addBox(5.6F, -8.8F, -1.5F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(0, 58).addBox(-1.0F, -9.8F, -2.0F, 2.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(164, 27).addBox(-7.4F, -10.5F, -1.0F, 2.0F, 15.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(172, 27).addBox(5.4F, -10.5F, -1.0F, 2.0F, 15.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(56, 23).addBox(-7.0F, 3.6F, -1.0F, 14.0F, 2.0F, 2.0F, new CubeDeformation(0.05F, -0.35F, -0.35F)),
                PartPose.offset(0.0F, -3.4F, -15.2F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(232, 0).addBox(-2.5F, -4.18F, -3.5F, 5.0F, 11.0F, 7.0F)
                            .texOffs(12, 58).addBox(-2.0F, 5.92F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F)),
                    PartPose.offset(4.8F * out, 10.98F, -9.2F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(148, 58).addBox(-2.0F, -0.75F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, -0.05F, -0.1F))
                            .texOffs(220, 47).addBox(-1.5F, 0.5F, -2.0F, 3.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.4F)),
                    PartPose.offset(0.0F, 6.82F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(166, 47).addBox(-2.0F, -0.4F, -2.852F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                    PartPose.offset(0.0F, 4.0F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(154, 0).addBox(-3.0F, -4.86F, -4.5F, 6.0F, 12.0F, 9.0F, new CubeDeformation(-0.25F))
                            .texOffs(86, 47).addBox(-2.0F, 6.006F, -1.85F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, -0.034F, -0.1F)),
                    PartPose.offset(4.5F * out, 5.628F, 8.8F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(184, 47).addBox(-2.0F, -1.4F, -2.25F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, -0.45F))
                            .texOffs(104, 47).addBox(-1.5F, 0.5F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.3F)),
                    PartPose.offset(0.0F, 11.172F, 1.3F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(202, 47).addBox(-2.0F, -0.4F, -2.852F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                    PartPose.offset(0.0F, 5.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(OxEntity ox, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(ox, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.8F);
        boolean working = ox.isWorking() && !young;
        show(!young, horns);
        show(working, yoke);
        tail.zRot += Mth.sin(ageInTicks * 0.31F) * 0.05F;
        if (working) {
            // It leans into the yoke.
            neck.xRot += 0.12F;
            head.xRot += 0.08F;
        }
    }
}
