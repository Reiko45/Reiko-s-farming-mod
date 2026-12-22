package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.showybird.HornbillEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A hornbill: black and white with a long curved bill, on top of which sits a casque: a broad yellow helmet on the great hornbill, a horn
 * turned up at the tip on the rhinoceros hornbill, and next to nothing on the yellow-billed one. It flies with slow heavy beats and glides
 * between them. Texture 128x128.
 */
public class HornbillModel extends LandBirdModel<HornbillEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("hornbill"), "main");

    private static final float[] FLYING = {1.35F, 0.05F, -1.4F};
    private static final float[] PICKING = {1.35F, 0.35F, -0.45F};
    private static final float[] NAPPING = {0.3F, -0.35F, 0.55F};

    private final ModelPart great;
    private final ModelPart rhinoceros;
    private final ModelPart yellowBilled;

    public HornbillModel(ModelPart root) {
        super(root, 2, 13.0F);
        this.great = head.getChild("casque_great");
        this.rhinoceros = head.getChild("casque_rhinoceros");
        this.yellowBilled = head.getChild("casque_yellow_billed");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -5.2F, -6.0F, 9.0F, 10.0F, 12.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                        .texOffs(64, 0).addBox(-3.5F, -6.05F, -5.0F, 7.0F, 2.0F, 13.0F, new CubeDeformation(-0.1F, -0.45F, 0.0F))
                        .texOffs(0, 34).addBox(-3.5F, 3.65F, -4.9F, 7.0F, 2.0F, 10.0F, new CubeDeformation(-0.1F, -0.45F, -0.3F))
                        .texOffs(22, 46).addBox(-3.5F, -4.1F, -8.2F, 7.0F, 8.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                        .texOffs(66, 34).addBox(-3.5F, -4.3F, 5.1F, 7.0F, 7.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 13.4F, 0.0F, -0.56F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(42, 46).addBox(-2.5F, -5.2F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(0, 57).addBox(-3.0F, -2.9F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, -5.6F, 0.56F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(110, 22).addBox(-2.0F, -4.8F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, 0.0F, 0.18F, 0.0F, 0.0F));
        PartDefinition head = neck2.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(88, 34).addBox(-2.5F, -3.5F, -3.0F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                        .texOffs(70, 16).addBox(-2.0F, -4.05F, -2.2F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.05F, -0.2F))
                        .texOffs(118, 67).addBox(-2.0F, -3.0F, 2.6F, 4.0F, 4.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(0, 79).addBox(-3.0F, -3.375F, -2.8F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.325F, -0.2F))
                        .texOffs(8, 79).addBox(2.0F, -3.375F, -2.8F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.325F, -0.2F)),
                PartPose.offset(0.0F, -4.0F, -0.2F));
        PartDefinition bill = head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(46, 57).addBox(-1.5F, -1.1F, -5.2F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.15F, -0.2F, -0.4F))
                        .texOffs(0, 74).addBox(-1.5F, -1.1F, -1.5225F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, -0.1225F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -2.8F, 0.12F, 0.0F, 0.0F));
        PartDefinition bill2 = bill.addOrReplaceChild("bill_2", CubeListBuilder.create()
                        .texOffs(40, 67).addBox(-1.0F, -0.45F, -4.5F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.05F, -0.05F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, -4.6F, 0.17F, 0.0F, 0.0F));
        bill2.addOrReplaceChild("bill_3", CubeListBuilder.create()
                        .texOffs(54, 67).addBox(-1.0F, -0.55F, -4.35F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.35F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, -4.2F, 0.24F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(110, 57).addBox(-1.5F, -0.25F, -4.5F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.35F, -0.25F, -0.1F))
                        .texOffs(106, 74).addBox(-1.5F, -0.2F, -1.4225F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.2225F)),
                PartPose.offsetAndRotation(0.0F, -0.1F, -2.6F, 0.1F, 0.0F, 0.0F));
        PartDefinition jaw2 = jaw.addOrReplaceChild("jaw_2", CubeListBuilder.create()
                        .texOffs(68, 67).addBox(-1.0F, -0.55F, -4.5F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.45F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.3F, -4.2F, 0.12F, 0.0F, 0.0F));
        jaw2.addOrReplaceChild("jaw_3", CubeListBuilder.create()
                        .texOffs(10, 74).addBox(-0.5F, -0.2F, -3.55F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, -0.35F, -4.0F, 0.17F, 0.0F, 0.0F));
        head.addOrReplaceChild("casque_great", CubeListBuilder.create()
                        .texOffs(24, 57).addBox(-2.0F, -2.7F, -4.1F, 4.0F, 3.0F, 7.0F, new CubeDeformation(-0.25F, -0.1F, -0.3F))
                        .texOffs(114, 46).addBox(-1.8775F, -3.5F, -4.6F, 1.0F, 3.0F, 6.0F, new CubeDeformation(-0.0225F, -0.4F, 0.0F))
                        .texOffs(80, 57).addBox(0.8775F, -3.5F, -4.6F, 1.0F, 3.0F, 6.0F, new CubeDeformation(-0.0225F, -0.4F, 0.0F))
                        .texOffs(116, 74).addBox(-1.5F, -1.6225F, -5.3F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.2225F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -2.4F, 0.1F, 0.0F, 0.0F));
        PartDefinition casqueRhinoceros = head.addOrReplaceChild("casque_rhinoceros", CubeListBuilder.create()
                        .texOffs(94, 57).addBox(-1.5F, -1.9F, -3.4F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.8F, -1.4F, -0.12F, 0.0F, 0.0F));
        PartDefinition horn2 = casqueRhinoceros.addOrReplaceChild("horn_2", CubeListBuilder.create()
                        .texOffs(88, 16).addBox(-1.0F, -1.3F, -3.3F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, -0.65F, 0.0F, 0.0F));
        horn2.addOrReplaceChild("horn_3", CubeListBuilder.create()
                        .texOffs(20, 74).addBox(-1.0F, -1.25F, -2.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.25F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, -2.6F, -0.75F, 0.0F, 0.0F));
        head.addOrReplaceChild("casque_yellow_billed", CubeListBuilder.create()
                        .texOffs(100, 16).addBox(-0.5F, -0.7F, -3.9F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.05F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -3.0F, 0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("tuft_0", CubeListBuilder.create()
                        .texOffs(112, 16).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(-0.9F, -3.0F, 2.4F, -0.55F, 0.0F, 0.0F));
        head.addOrReplaceChild("tuft_1", CubeListBuilder.create()
                        .texOffs(82, 67).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.9F, -3.0F, 2.4F, -0.5F, 0.0F, 0.0F));
        head.addOrReplaceChild("tuft_2", CubeListBuilder.create()
                        .texOffs(94, 67).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, 2.4F, -0.9F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(62, 46).addBox(-2.5F, -0.9F, -0.4F, 5.0F, 2.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F))
                        .texOffs(34, 34).addBox(-3.0F, -0.4F, 5.0F, 6.0F, 1.0F, 10.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(88, 46).addBox(-2.0F, -0.75F, 7.6F, 4.0F, 1.0F, 9.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, 7.2F, -0.12F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 0).addBox(left ? -0.65F : -1.35F, -0.3F, 0.0F, 2.0F, 7.0F, 9.0F, new CubeDeformation(-0.15F, -0.3F, 0.0F))
                            .texOffs(104, 0).addBox(left ? -0.7F : -1.3F, 0.8F, 7.4F, 2.0F, 6.0F, 7.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                            .texOffs(110, 34).addBox(left ? -0.2F : -0.8F, 2.4F, 13.1F, 1.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                            .texOffs(0, 46).addBox(left ? -0.55F : -1.45F, 5.4F, 2.0F, 2.0F, 2.0F, 9.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(4.0F * out, -4.4F, -5.4F, -0.07F, 0.05F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 74).addBox(left ? 0.0F : -14.0F, -1.0F, -0.7F, 14.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(0, 67).addBox(left ? 0.0F : -14.0F, -0.5F, 0.9F, 14.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, -0.12F, -0.3F))
                            .texOffs(58, 22).addBox(left ? 0.0F : -14.0F, 0.0F, 0.0F, 14.0F, 0.0F, 12.0F),
                    PartPose.offset(3.8F * out, -4.0F, -4.8F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 74).addBox(left ? -0.23F : -10.77F, -1.0F, -0.7F, 11.0F, 2.0F, 2.0F, new CubeDeformation(-0.23F, -0.44F, -0.2F))
                            .texOffs(42, 16).addBox(left ? -0.25F : -8.75F, -0.5F, 0.66F, 9.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F, -0.2F, -0.34F))
                            .texOffs(0, 22).addBox(left ? 0.0F : -17.0F, 0.0F, 0.0F, 17.0F, 0.0F, 12.0F),
                    PartPose.offset(14.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 57).addBox(-2.0F, -2.74F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                            .texOffs(106, 67).addBox(-1.5F, 1.49F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.344F, -0.19F, -0.14F)),
                    PartPose.offset(2.4F * out, 18.6F, 1.6F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 74).addBox(-1.0F, -2.8F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.35F, -0.2F, -0.35F)),
                    PartPose.offset(0.0F, 5.3F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 74).addBox(-0.5F, -0.76F, -3.4F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.08F, -0.14F, -0.4F))
                            .texOffs(122, 3).addBox(-0.5F, -0.67F, -3.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.38F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 79).addBox(-0.5F, -0.76F, -2.78F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.185F, -0.02F))
                            .texOffs(122, 5).addBox(-0.5F, -0.67F, -3.66F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.38F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back_out", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 79).addBox(-0.5F, -0.7825F, -2.525F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.2525F, -0.275F))
                            .texOffs(122, 7).addBox(-0.5F, -0.67F, -3.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.6916F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back_in", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 0).addBox(-0.5F, -0.7825F, -1.8F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.08F, -0.2975F, -0.0F))
                            .texOffs(122, 9).addBox(-0.5F, -0.67F, -2.7F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.5916F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(HornbillEntity bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(bird, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        // A chick's casque has yet to grow.
        great.visible = !bird.isBaby() && bird.getKind().equals(HornbillEntity.GREAT);
        rhinoceros.visible = !bird.isBaby() && bird.getKind().equals(HornbillEntity.RHINOCEROS);
        yellowBilled.visible = !great.visible && !rhinoceros.visible;
    }

    @Override
    protected float[] flying() {
        return FLYING;
    }

    @Override
    protected float[] picking() {
        return PICKING;
    }

    @Override
    protected float[] napping() {
        return NAPPING;
    }

    @Override
    protected float pace() {
        return 0.42F;
    }

    @Override
    protected float gliding() {
        return 0.06F;
    }
}
