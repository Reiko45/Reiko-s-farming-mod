package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.ranch.PronghornEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A pronghorn: tan and white with two white bars across its throat, big eyes set high, black horns with a prong in front, and on its rump
 * white hair it can stand on end to warn the others. Texture 128x128.
 */
public class PronghornModel extends HoofedModel<PronghornEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pronghorn"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.736F;
    /** How much wider its rump is with the hair on it stood up. */
    private static final float FLARE = 1.35F;

    private final ModelPart[] velvet;
    private final ModelPart[] hard;
    private final ModelPart rump;

    public PronghornModel(ModelPart root) {
        super(root);
        this.velvet = pair("velvet");
        this.hard = pair("hard");
        this.rump = find("rump");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -5.5F, -9.7F, 9.0F, 11.0F, 8.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(80, 0).addBox(-4.5F, -5.2F, -2.7F, 9.0F, 9.0F, 7.0F, new CubeDeformation(-0.25F, 0.05F, -0.25F))
                        .texOffs(0, 19).addBox(-4.5F, -5.9F, 3.6F, 9.0F, 10.0F, 6.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F))
                        .texOffs(34, 0).addBox(-3.0F, -5.85F, -8.6F, 6.0F, 1.0F, 17.0F, new CubeDeformation(-0.4F, -0.05F, 0.0F))
                        .texOffs(42, 35).addBox(-2.5F, -3.5F, -11.0F, 5.0F, 7.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, 3.4F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(76, 19).addBox(-2.5F, -11.6F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F))
                        .texOffs(30, 19).addBox(-3.0F, -6.2F, -3.5F, 6.0F, 8.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.8F, -7.8F, 0.48F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(96, 19).addBox(-2.5F, -3.6F, -3.7F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(26, 35).addBox(-1.5F, -2.6F, -7.8F, 3.0F, 4.0F, 5.0F, new CubeDeformation(-0.05F, -0.4F, -0.2F))
                        .texOffs(58, 45).addBox(-1.5F, -2.45F, -8.7F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -10.6F, -1.2F, -0.26F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 45).addBox(-1.5F, -3.6F, -0.5F, 3.0F, 4.0F, 1.0F, new CubeDeformation(-0.4F, 0.0F, -0.05F))
                            .texOffs(112, 13).addBox(-1.0F, -5.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(1.8F * out, -2.9F, 1.4F, -0.1F, -0.45F * out, 0.55F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(80, 35).addBox(-1.5F, 0.0F, -4.7F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.45F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 0.4F, -2.8F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A buck's horns: black and flat, a prong in front, the tips hooked back and in.
            PartDefinition hard = head.addOrReplaceChild(side + "hard", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 35).addBox(-1.0F, -5.3F, -1.5F, 2.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(1.45F * out, -3.5F, -1.0F, 0.05F, 0.0F, 0.1F * out));
            hard.addOrReplaceChild(side + "hard_prong", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 45).addBox(-1.0F, -2.8F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.45F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, -4.0F, -0.9F, 0.85F, 0.0F, 0.0F));
            PartDefinition hardTip = hard.addOrReplaceChild(side + "hard_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 35).addBox(-1.0F, -3.6F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.45F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, -4.9F, 0.2F, -0.3F, 0.0F, -0.05F * out));
            hardTip.addOrReplaceChild(side + "hard_hook", CubeListBuilder.create().mirror(left)
                            .texOffs(68, 45).addBox(-0.5F, -2.4F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -3.3F, 0.0F, -1.05F, 0.0F, -0.45F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // New sheaths, only just grown past its ears.
            head.addOrReplaceChild(side + "velvet", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 35).addBox(-1.0F, -3.4F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.35F, 0.05F, -0.15F)),
                    PartPose.offsetAndRotation(1.45F * out, -3.5F, -1.0F, 0.05F, 0.0F, 0.1F * out));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(122, 35).addBox(-1.0F, -0.4F, -0.45F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -4.9F, 9.3F, 0.3F, 0.0F, 0.0F));
        // The white hair on its rump, that it can stand on end.
        body.addOrReplaceChild("rump", CubeListBuilder.create()
                        .texOffs(0, 35).addBox(-4.0F, -4.9F, -0.05F, 8.0F, 9.0F, 1.0F, new CubeDeformation(-0.3F, -0.3F, -0.05F)),
                PartPose.offset(0.0F, 1.4F, 9.4F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(-1.5F, -3.04F, -2.5F, 3.0F, 8.0F, 5.0F, new CubeDeformation(-0.05F, 0.0F, -0.2F))
                            .texOffs(0, 45).addBox(-1.5F, 4.06F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.45F, -0.3F, -0.25F)),
                    PartPose.offset(2.8F * out, 9.44F, -7.0F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 45).addBox(-1.0F, -0.75F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F))
                            .texOffs(118, 19).addBox(-1.0F, 0.4F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.25F, -0.4F, -0.15F)),
                    PartPose.offset(0.0F, 4.96F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 45).addBox(-1.0F, -0.1F, -1.724F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, -0.1F)),
                    PartPose.offset(0.0F, 7.8F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 19).addBox(-2.0F, -3.62F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(-0.35F, -0.1F, -0.1F))
                            .texOffs(56, 35).addBox(-1.5F, 4.452F, -1.35F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, -0.028F, -0.45F)),
                    PartPose.offset(2.7F * out, 5.176F, 6.6F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 35).addBox(-1.0F, -1.4F, -1.25F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, -0.2F))
                            .texOffs(18, 35).addBox(-1.0F, 0.7F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.05F)),
                    PartPose.offset(0.0F, 8.624F, 1.3F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 45).addBox(-1.0F, -0.1F, -1.724F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, -0.1F)),
                    PartPose.offset(0.0F, 8.4F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(PronghornEntity pronghorn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(pronghorn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 1.1F);
        BigDeerEntity.Antlers horns = young || !pronghorn.isBull() ? BigDeerEntity.Antlers.NONE : pronghorn.getAntlers();
        show(horns == BigDeerEntity.Antlers.VELVET, velvet);
        show(horns == BigDeerEntity.Antlers.HARD, hard);
        if (pronghorn.isFlaring()) {
            // Alarmed: the rump hair stands up in a great white rosette, the tail lifts, and the head comes up.
            rump.xScale = FLARE;
            rump.yScale = FLARE;
            rump.zScale = 2.0F;
            tail.xRot += 0.9F;
            neck.xRot -= 0.3F;
            head.xRot += 0.3F;
        }
    }
}
