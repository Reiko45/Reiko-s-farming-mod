package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.ranch.MuleDeerEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A mule deer: ears as long as its face, a dark brow over a white muzzle, a white rump, and a thin white tail with a black tip. A buck's
 * antlers fork, and fork again. Texture 128x128.
 */
public class MuleDeerModel extends HoofedModel<MuleDeerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mule_deer"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.754F;

    private final ModelPart[] velvet;
    private final ModelPart[] hard;

    public MuleDeerModel(ModelPart root) {
        super(root);
        this.velvet = pair("velvet");
        this.hard = pair("hard");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-4.5F, -5.5F, -11.1F, 9.0F, 11.0F, 9.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(86, 0).addBox(-4.5F, -5.6F, -3.5F, 9.0F, 10.0F, 8.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F))
                        .texOffs(0, 20).addBox(-4.5F, -5.8F, 3.7F, 9.0F, 10.0F, 7.0F)
                        .texOffs(0, 0).addBox(-3.0F, -6.1F, -9.7F, 6.0F, 1.0F, 19.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(22, 37).addBox(-3.0F, -3.9F, -12.15F, 6.0F, 8.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, -0.15F))
                        .texOffs(70, 37).addBox(-3.5F, -5.2F, 10.35F, 7.0F, 7.0F, 1.0F, new CubeDeformation(-0.3F, 0.0F, -0.05F)),
                PartPose.offset(0.0F, 4.2F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(80, 20).addBox(-2.5F, -12.7F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(54, 20).addBox(-3.0F, -6.9F, -3.5F, 6.0F, 9.0F, 7.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.8F, -8.9F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 37).addBox(-2.5F, -3.7F, -3.8F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(52, 37).addBox(-2.0F, -2.8F, -8.2F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                        .texOffs(118, 30).addBox(-1.5F, -2.55F, -9.35F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -11.4F, -1.3F, -0.4F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears as long as its face, that swivel to listen.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 37).addBox(-2.0F, -6.1F, -0.5F, 4.0F, 6.0F, 1.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                            .texOffs(108, 48).addBox(-1.5F, -7.3F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.05F))
                            .texOffs(86, 18).addBox(-1.5F, -0.6F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.35F, 0.05F, 0.05F)),
                    PartPose.offsetAndRotation(2.0F * out, -3.0F, 1.0F, -0.12F, -0.35F * out, 0.92F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-1.5F, 0.0F, -4.9F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F, 0.05F, -0.05F)),
                PartPose.offset(0.0F, 0.2F, -3.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A buck's antlers: they fork, and fork again.
            PartDefinition hard = head.addOrReplaceChild(side + "hard", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 9).addBox(-1.0F, -5.1F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.35F, -0.3F, -0.35F)),
                    PartPose.offsetAndRotation(1.3F * out, -3.7F, -0.2F, -0.5F, 0.0F, 0.6F * out));
            hard.addOrReplaceChild(side + "hard_brow", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 48).addBox(-0.5F, -1.8F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -0.8F, -0.3F, 0.95F, 0.0F, 0.0F));
            PartDefinition hardFront = hard.addOrReplaceChild(side + "hard_front", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 37).addBox(-1.0F, -4.6F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, -4.4F, 0.0F, 0.7F, 0.0F, -0.28F * out));
            hardFront.addOrReplaceChild(side + "hard_front_a", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 48).addBox(-0.5F, -4.6F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -4.2F, 0.0F, 0.42F, 0.0F, -0.16F * out));
            hardFront.addOrReplaceChild(side + "hard_front_b", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 48).addBox(-0.5F, -4.4F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -4.2F, 0.0F, -0.5F, 0.0F, -0.05F * out));
            PartDefinition hardBack = hard.addOrReplaceChild(side + "hard_back", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 37).addBox(-1.0F, -4.5F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.45F, -0.1F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, -4.4F, 0.0F, -0.4F, 0.0F, -0.08F * out));
            hardBack.addOrReplaceChild(side + "hard_back_a", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 48).addBox(-0.5F, -4.4F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.5F, 0.0F, -0.3F * out));
            hardBack.addOrReplaceChild(side + "hard_back_b", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 48).addBox(-0.5F, -3.6F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.4F, 0.0F, -0.1F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // In velvet: one fork, thick and blunt.
            PartDefinition velvet = head.addOrReplaceChild(side + "velvet", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 37).addBox(-1.0F, -4.3F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                    PartPose.offsetAndRotation(1.3F * out, -3.7F, -0.2F, -0.5F, 0.0F, 0.6F * out));
            velvet.addOrReplaceChild(side + "velvet_front", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 48).addBox(-1.0F, -3.5F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, 0.62F, 0.0F, -0.25F * out));
            velvet.addOrReplaceChild(side + "velvet_back", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 48).addBox(-1.0F, -3.3F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, -0.45F, 0.0F, -0.05F * out));
        }
        // A thin white tail with a black tip.
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(120, 37).addBox(-1.0F, -0.6F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -4.8F, 11.0F, 0.22F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 20).addBox(-2.0F, -3.492F, -2.5F, 4.0F, 9.0F, 5.0F, new CubeDeformation(-0.45F, -0.3F, -0.1F))
                            .texOffs(56, 48).addBox(-1.5F, 4.308F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, -0.05F)),
                    PartPose.offset(2.9F * out, 10.192F, -7.9F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(68, 48).addBox(-1.5F, -0.75F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.05F, -0.2F))
                            .texOffs(120, 0).addBox(-1.0F, 0.35F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.1F, -0.45F, 0.0F)),
                    PartPose.offset(0.0F, 5.208F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 48).addBox(-1.5F, -0.05F, -1.74F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.05F, 0.0F)),
                    PartPose.offset(0.0F, 6.7F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 20).addBox(-2.0F, -4.08F, -3.5F, 4.0F, 10.0F, 7.0F, new CubeDeformation(-0.25F, -0.4F, -0.3F))
                            .texOffs(38, 37).addBox(-1.5F, 4.268F, -1.35F, 3.0F, 6.0F, 4.0F, new CubeDeformation(-0.25F, -0.452F, -0.25F)),
                    PartPose.offset(2.8F * out, 5.784F, 7.3F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 48).addBox(-1.5F, -1.4F, -1.25F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.35F, -0.4F, -0.05F))
                            .texOffs(118, 20).addBox(-1.0F, 0.65F, -1.5F, 2.0F, 7.0F, 3.0F, new CubeDeformation(-0.05F, -0.15F, -0.4F)),
                    PartPose.offset(0.0F, 9.016F, 1.3F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 48).addBox(-1.5F, -0.05F, -1.74F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.05F, 0.0F)),
                    PartPose.offset(0.0F, 7.3F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(MuleDeerEntity deer, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(deer, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 1.0F);
        BigDeerEntity.Antlers antlers = young || !deer.isBull() ? BigDeerEntity.Antlers.NONE : deer.getAntlers();
        show(antlers == BigDeerEntity.Antlers.VELVET, velvet);
        show(antlers == BigDeerEntity.Antlers.HARD, hard);
        if (deer.isLeaping() || deer.isStotting() && !deer.onGround()) {
            // Stotting: up off all four feet at once, its legs gathered under it, its neck up and its tail raised.
            legs(0, -0.45F, 0.8F, 0.35F, 0.5F);
            legs(1, -0.45F, 0.8F, 0.35F, 0.5F);
            neck.xRot -= 0.15F;
            head.xRot += 0.15F;
            tail.xRot += 0.7F;
        }
    }
}
