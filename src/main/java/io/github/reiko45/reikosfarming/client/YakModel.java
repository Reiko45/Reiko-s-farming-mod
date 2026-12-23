package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.yak.YakEntity;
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
 * A yak: humped over the shoulders, with a skirt of long hair round it that hangs to its knees until it's shorn, a fringe down its brow, horns
 * out and up, and a tail like a horse's. Texture 256x128.
 */
public class YakModel extends HoofedModel<YakEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("yak"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.8F;

    private final ModelPart[] horns;
    private final ModelPart skirt;
    private final ModelPart fringe;
    private final ModelPart udder;

    public YakModel(ModelPart root) {
        super(root);
        this.horns = new ModelPart[] {find("right_horn"), find("left_horn")};
        this.skirt = find("skirt");
        this.fringe = find("fringe");
        this.udder = find("udder");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(84, 0).addBox(-7.5F, -6.5F, -13.2F, 15.0F, 13.0F, 11.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(0, 38).addBox(-7.5F, -6.3F, -3.1F, 15.0F, 13.0F, 8.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(46, 38).addBox(-7.0F, -5.9F, 4.2F, 14.0F, 12.0F, 9.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(92, 38).addBox(-4.5F, -7.85F, -4.1F, 9.0F, 2.0F, 16.0F, new CubeDeformation(-0.3F, -0.35F, -0.2F))
                        .texOffs(184, 24).addBox(-4.5F, -5.3F, 12.15F, 9.0F, 8.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.45F)),
                PartPose.offset(0.0F, 5.5F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(26, 59).addBox(-4.0F, -8.0F, -5.0F, 8.0F, 7.0F, 10.0F, new CubeDeformation(0.0F, -0.4F, -0.3F))
                        .texOffs(142, 38).addBox(-5.5F, -4.1F, -6.0F, 11.0F, 6.0F, 12.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.7F, -11.1F, 1.22F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(188, 38).addBox(-4.0F, -5.188F, -6.5F, 8.0F, 9.0F, 9.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F))
                        .texOffs(110, 24).addBox(-3.5F, -1.888F, -10.5F, 7.0F, 6.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F))
                        .texOffs(150, 66).addBox(-3.0F, -1.988F, -11.4F, 6.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -6.8F, -0.6F, -0.94F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(150, 59).addBox(-3.0F, -0.3F, -4.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 3.012F, -5.2F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(248, 7).addBox(-1.5F, -4.2F, -0.5F, 3.0F, 5.0F, 1.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                            .texOffs(248, 19).addBox(-1.0F, -5.4F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(3.8F * out, -2.6F, 0.8F, 0.0F, -0.35F * out, 1.85F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Horns out to the sides, then up and a little back in.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(166, 66).addBox(left ? -1.1F : -3.9F, -1.5F, -1.5F, 5.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(3.4F * out, -4.8F, -0.8F, 0.0F, -0.1F * out, -0.05F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(242, 59).addBox(left ? -1.45F : -1.55F, -4.4F, -1.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(-0.45F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(3.2F * out, 0.2F, 0.0F, -0.18F, 0.0F, 0.28F * out));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(248, 13).addBox(-1.0F, -3.4F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.3F, 0.0F, -0.42F * out));
        }
        // A fringe down over its brow.
        head.addOrReplaceChild("forelock", CubeListBuilder.create()
                        .texOffs(84, 24).addBox(-3.5F, -1.8F, -2.8F, 7.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, -5.0F, -3.4F));
        // A tail like a horse's, all brush.
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(248, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 5.0F, 2.0F)
                        .texOffs(62, 59).addBox(-2.5F, 2.4F, -1.9F, 5.0F, 13.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -4.9F, 13.4F, 0.22F, 0.0F, 0.0F));
        // The hump over its shoulders.
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(80, 59).addBox(-5.5F, -2.7F, -5.6F, 11.0F, 4.0F, 12.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(152, 24).addBox(-4.0F, -4.0F, -4.1F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -6.6F, -6.6F, -0.05F, 0.0F, 0.0F));
        // Long hair hanging from its sides, that is shorn off in summer.
        body.addOrReplaceChild("skirt", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.5F, -1.0F, -12.2F, 17.0F, 13.0F, 25.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(136, 0).addBox(-9.0F, -2.6F, -10.7F, 18.0F, 12.0F, 10.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(192, 0).addBox(-9.0F, -2.6F, 3.1F, 18.0F, 12.0F, 10.0F, new CubeDeformation(-0.15F, -0.15F, -0.25F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("fringe", CubeListBuilder.create()
                        .texOffs(222, 38).addBox(-5.0F, -2.8F, -14.6F, 10.0F, 15.0F, 3.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("udder", CubeListBuilder.create()
                        .texOffs(206, 24).addBox(-2.5F, -0.9F, -3.0F, 5.0F, 3.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(84, 35).addBox(-1.9F, 1.75F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.05F))
                        .texOffs(84, 35).addBox(-1.9F, 1.75F, 1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.05F))
                        .texOffs(84, 35).addBox(0.9F, 1.75F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.05F))
                        .texOffs(84, 35).addBox(0.9F, 1.75F, 1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.05F)),
                PartPose.offset(0.0F, 6.4F, 7.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(126, 59).addBox(-2.5F, -3.42F, -3.5F, 5.0F, 9.0F, 7.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                            .texOffs(172, 59).addBox(-2.0F, 4.68F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                    PartPose.offset(4.4F * out, 12.82F, -9.1F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(182, 66).addBox(-2.0F, -0.75F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, -0.05F, -0.1F))
                            .texOffs(242, 24).addBox(-1.5F, 0.8F, -2.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.0F, -0.4F)),
                    PartPose.offset(0.0F, 5.58F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(190, 59).addBox(-2.0F, 0.0F, -2.836F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F)),
                    PartPose.offset(0.0F, 3.6F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 59).addBox(-2.5F, -4.06F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F))
                            .texOffs(134, 24).addBox(-2.0F, 4.426F, -1.95F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.2F, -0.414F, -0.2F)),
                    PartPose.offset(4.2F * out, 8.588F, 8.7F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(226, 59).addBox(-2.0F, -1.4F, -1.75F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, -0.05F))
                            .texOffs(228, 24).addBox(-1.5F, 0.6F, -2.0F, 3.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.4F)),
                    PartPose.offset(0.0F, 9.212F, 1.1F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(208, 59).addBox(-2.0F, 0.0F, -2.836F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F)),
                    PartPose.offset(0.0F, 4.2F, 0.0F));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(YakEntity yak, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(yak, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.8F);
        // The long hair sways a little with each stride, and its tail swishes.
        skirt.zRot = Mth.sin(limbSwing * 0.6662F) * 0.025F * Math.min(1.0F, limbSwingAmount);
        tail.zRot += Mth.cos(limbSwing * 0.6662F) * 0.2F * limbSwingAmount;
        show(!young && !Breeds.isPolled(yak), horns); // a Datong has no horns
        show(!young, udder);
        show(!yak.isShorn() || young, skirt, fringe);
    }
}
