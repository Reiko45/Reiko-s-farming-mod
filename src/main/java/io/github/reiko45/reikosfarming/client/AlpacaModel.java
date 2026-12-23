package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.AlpacaEntity;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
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
 * An alpaca: a slim, long-necked body with ears like spearheads, and over it one of three fleeces: a plain one, a Huacaya's, which stands
 * out all round it like a cloud and falls over its eyes, or a Suri's, which hangs in ringlets nearly to its feet. Shorn, there's a good deal
 * less of it. Texture 256x256.
 */
public class AlpacaModel extends HoofedModel<AlpacaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("alpaca"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.794F;

    private final ModelPart[] plainFleece;
    private final ModelPart neckFleece;
    private final ModelPart[] huacayaFleece;
    private final ModelPart huacayaTopknot;
    private final ModelPart suriLocks;

    public AlpacaModel(ModelPart root) {
        super(root);
        this.plainFleece = new ModelPart[] {find("fleece"), find("right_front_fleece"), find("left_front_fleece"), find("right_hind_fleece"), find("left_hind_fleece")};
        this.neckFleece = find("neck_fleece");
        this.huacayaFleece = new ModelPart[] {find("huacaya_fleece"), find("neck_huacaya_fleece"), find("right_front_huacaya_fleece"), find("left_front_huacaya_fleece"), find("right_hind_huacaya_fleece"), find("left_hind_huacaya_fleece")};
        this.huacayaTopknot = find("huacaya_topknot");
        this.suriLocks = find("suri_locks");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(224, 35).addBox(-4.5F, -5.0F, -8.1F, 9.0F, 10.0F, 7.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(0, 85).addBox(-4.0F, -4.8F, -2.0F, 8.0F, 9.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(160, 66).addBox(-4.5F, -5.2F, 3.1F, 9.0F, 10.0F, 6.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F))
                        .texOffs(24, 100).addBox(-3.0F, -3.5F, -9.3F, 6.0F, 7.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F)),
                PartPose.offset(0.0F, 11.8F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(236, 0).addBox(-2.5F, -11.4F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(98, 85).addBox(-3.0F, -5.1F, -3.0F, 6.0F, 7.0F, 6.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, -6.0F, 0.16F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 85).addBox(-3.0F, -6.7F, -3.7F, 6.0F, 7.0F, 7.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                        .texOffs(236, 14).addBox(-2.0F, -4.2F, -6.8F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(98, 100).addBox(-2.5F, -4.05F, -7.7F, 5.0F, 3.0F, 2.0F, new CubeDeformation(-0.35F, -0.0F, -0.25F))
                        .texOffs(218, 85).addBox(-3.5F, -8.4F, -3.1F, 7.0F, 3.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -10.8F, -0.3F, -0.11F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears like spearheads, curved in at the tips.
            PartDefinition ear = head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(248, 22).addBox(-1.5F, -6.0F, -0.5F, 3.0F, 7.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(1.9F * out, -6.2F, 0.9F, 0.1F, -0.25F * out, 0.2F * out));
            ear.addOrReplaceChild(side + "ear_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(224, 52).addBox(-1.0F, -2.35F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.3F, -0.45F, -0.1F)),
                    PartPose.offsetAndRotation(-0.1F * out, -5.4F, 0.0F, -0.12F, 0.0F, -0.3F * out));
        }
        // A Huacaya looks out from under a mop.
        head.addOrReplaceChild("huacaya_topknot", CubeListBuilder.create()
                        .texOffs(200, 22).addBox(-4.0F, -9.4F, -3.8F, 8.0F, 4.0F, 7.0F, new CubeDeformation(-0.05F, 0.05F, 0.05F))
                        .texOffs(40, 100).addBox(-3.5F, -10.6F, -3.2F, 7.0F, 2.0F, 6.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(0, 100).addBox(-4.0F, -6.0F, 0.1F, 8.0F, 5.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(66, 100).addBox(-2.0F, -0.85F, -4.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.45F, -0.3F)),
                PartPose.offset(0.0F, -0.9F, -2.6F));
        neck.addOrReplaceChild("neck_fleece", CubeListBuilder.create()
                        .texOffs(192, 35).addBox(-4.0F, -10.2F, -3.9F, 8.0F, 13.0F, 8.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        neck.addOrReplaceChild("neck_huacaya_fleece", CubeListBuilder.create()
                        .texOffs(200, 0).addBox(-4.5F, -10.0F, -4.5F, 9.0F, 13.0F, 9.0F, new CubeDeformation(-0.15F, -0.35F, -0.25F))
                        .texOffs(190, 85).addBox(-3.5F, -11.0F, -3.5F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.05F, -0.15F, 0.05F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(242, 74).addBox(-1.5F, -0.4F, -0.7F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, 8.5F, 0.45F, 0.0F, 0.0F));
        // Its fleece; it comes off at shearing.
        body.addOrReplaceChild("fleece", CubeListBuilder.create()
                        .texOffs(134, 0).addBox(-6.5F, -6.7F, -10.0F, 13.0F, 13.0F, 20.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                        .texOffs(56, 66).addBox(-5.0F, -7.7F, -8.5F, 10.0F, 2.0F, 17.0F, new CubeDeformation(0.0F, -0.2F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // A Huacaya's stands out all round it like a cloud.
        body.addOrReplaceChild("huacaya_fleece", CubeListBuilder.create()
                        .texOffs(66, 0).addBox(-7.0F, -6.7F, -10.0F, 14.0F, 13.0F, 20.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F))
                        .texOffs(0, 66).addBox(-5.5F, -8.0F, -8.5F, 11.0F, 2.0F, 17.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(126, 35).addBox(-8.0F, -5.4F, -8.5F, 16.0F, 10.0F, 17.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F))
                        .texOffs(122, 85).addBox(-5.5F, -5.7F, -11.3F, 11.0F, 10.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.3F))
                        .texOffs(148, 85).addBox(-5.5F, -5.7F, 9.4F, 11.0F, 10.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // A Suri's hangs in ringlets, parted down its back, nearly to its feet.
        body.addOrReplaceChild("suri_locks", CubeListBuilder.create()
                        .texOffs(0, 35).addBox(-6.0F, -7.0F, -9.5F, 12.0F, 12.0F, 19.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(110, 66).addBox(-4.0F, -7.7F, -8.5F, 8.0F, 1.0F, 17.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(0, 0).addBox(-6.5F, -5.7F, -10.0F, 13.0F, 15.0F, 20.0F, new CubeDeformation(-0.15F, -0.25F, -0.05F))
                        .texOffs(62, 35).addBox(-7.0F, -3.6F, -9.0F, 14.0F, 10.0F, 18.0F, new CubeDeformation(0.0F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(174, 85).addBox(-2.0F, -2.352F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                            .texOffs(112, 100).addBox(-1.5F, 2.448F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                    PartPose.offset(2.5F * out, 16.052F, -5.6F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(192, 56).addBox(-1.5F, -0.75F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.05F, -0.0F, -0.35F))
                            .texOffs(234, 56).addBox(-1.5F, 0.6F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F)),
                    PartPose.offset(0.0F, 3.348F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(206, 56).addBox(-1.5F, -0.3F, -2.288F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F)),
                    PartPose.offset(0.0F, 3.2F, 0.0F));
            frontLeg.addOrReplaceChild(side + "front_fleece", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 85).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            frontLeg.addOrReplaceChild(side + "front_huacaya_fleece", CubeListBuilder.create().mirror(left)
                            .texOffs(190, 66).addBox(-3.0F, -0.9F, -3.5F, 6.0F, 9.0F, 7.0F, new CubeDeformation(-0.05F, -0.25F, -0.35F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(230, 22).addBox(-2.0F, -2.4F, -2.5F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.05F, 0.05F, -0.05F))
                            .texOffs(242, 66).addBox(-1.5F, 2.74F, -1.75F, 3.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, -0.06F, -0.3F)),
                    PartPose.offset(2.5F * out, 13.32F, 6.2F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 100).addBox(-1.5F, -1.4F, -1.75F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, -0.4F, -0.35F))
                            .texOffs(244, 85).addBox(-1.5F, 0.7F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F)),
                    PartPose.offset(0.0F, 5.88F, 0.5F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(220, 56).addBox(-1.5F, -0.3F, -2.288F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F)),
                    PartPose.offset(0.0F, 3.4F, 0.0F));
            hindLeg.addOrReplaceChild(side + "hind_fleece", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 85).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(-0.05F, -0.35F, -0.35F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            hindLeg.addOrReplaceChild(side + "hind_huacaya_fleece", CubeListBuilder.create().mirror(left)
                            .texOffs(216, 66).addBox(-3.0F, -0.9F, -3.5F, 6.0F, 9.0F, 7.0F, new CubeDeformation(-0.0F, -0.2F, -0.3F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(AlpacaEntity alpaca, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(alpaca, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.9F);
        boolean fleeced = !alpaca.isShorn() || young;
        AnimalBreed breed = Breeds.breed(alpaca);
        boolean huacaya = breed == AnimalBreed.HUACAYA;
        boolean suri = breed == AnimalBreed.SURI;
        show(fleeced && !huacaya && !suri, plainFleece);
        show(fleeced && !huacaya, neckFleece);
        show(fleeced && huacaya, huacayaFleece);
        show(huacaya, huacayaTopknot);
        show(fleeced && suri, suriLocks);
        // The locks swing as it walks.
        suriLocks.zRot = Mth.sin(limbSwing * 0.6662F) * 0.04F * Math.min(1.0F, limbSwingAmount);
    }
}
