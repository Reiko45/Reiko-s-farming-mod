package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.elk.ElkEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * An elk: a big, long-legged deer with a deep chest, a dark, shaggy mane hanging from its throat, a pale rump and hardly any tail. A bull
 * carries tall antlers: a long beam sweeping up and back from each side of its crown, with tines reaching forward off its front. Texture 128x128.
 */
public class ElkModel extends HoofedModel<ElkEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("elk"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.775F;

    private final ModelPart[] velvet;
    private final ModelPart[] hard;

    public ElkModel(ModelPart root) {
        super(root);
        this.velvet = pair("velvet");
        this.hard = pair("hard");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -7.0F, -12.9F, 11.0F, 14.0F, 10.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(40, 24).addBox(-5.0F, -6.6F, -4.2F, 10.0F, 12.0F, 9.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                        .texOffs(0, 24).addBox(-5.5F, -6.9F, 3.8F, 11.0F, 12.0F, 9.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                        .texOffs(42, 0).addBox(-3.5F, -8.05F, -11.6F, 7.0F, 2.0F, 21.0F, new CubeDeformation(-0.2F, -0.45F, 0.0F))
                        .texOffs(68, 45).addBox(-3.5F, -4.9F, -14.2F, 7.0F, 10.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(104, 45).addBox(-4.0F, -6.1F, 11.95F, 8.0F, 8.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.35F)),
                PartPose.offset(0.0F, 2.4F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(20, 45).addBox(-3.0F, -14.6F, -3.0F, 6.0F, 10.0F, 6.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                        .texOffs(78, 24).addBox(-3.5F, -7.9F, -4.5F, 7.0F, 10.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -3.4F, -10.4F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(44, 45).addBox(-2.5F, -3.8F, -4.7F, 5.0F, 5.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(0, 62).addBox(-2.0F, -3.0F, -9.9F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(88, 72).addBox(-1.5F, -3.25F, -11.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -13.2F, -1.6F, -0.44F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Long ears, held out to the sides.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 72).addBox(-1.5F, -4.5F, -0.5F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                            .texOffs(114, 19).addBox(-1.0F, -5.9F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(2.4F * out, -3.4F, 0.6F, -0.15F, -0.4F * out, 1.05F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(92, 62).addBox(-1.5F, 0.0F, -5.8F, 3.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, 0.05F, -0.15F)),
                PartPose.offset(0.0F, 0.2F, -3.8F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A bull's antlers, six points to a side, sweeping back.
            PartDefinition hard = head.addOrReplaceChild(side + "hard", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 62).addBox(-1.0F, -6.1F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F)),
                    PartPose.offsetAndRotation(1.7F * out, -4.0F, -0.4F, -0.72F, 0.0F, 0.42F * out));
            PartDefinition hardTine00 = hard.addOrReplaceChild(side + "hard_tine_0_0", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 62).addBox(-0.5F, -3.7F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, -0.8F, 0.0F, 1.55F, 0.0F, -0.12F * out));
            hardTine00.addOrReplaceChild(side + "hard_point_0_0", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 19).addBox(-0.5F, -2.6F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -3.3F, 0.0F, -0.55F, 0.0F, 0.0F));
            PartDefinition hardTine01 = hard.addOrReplaceChild(side + "hard_tine_0_1", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 72).addBox(-0.5F, -3.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, -2.4F, 0.0F, 1.35F, 0.0F, -0.05F * out));
            hardTine01.addOrReplaceChild(side + "hard_point_0_1", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 19).addBox(-0.5F, -2.6F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -2.9F, 0.0F, -0.55F, 0.0F, 0.0F));
            PartDefinition hard1 = hard.addOrReplaceChild(side + "hard_1", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 62).addBox(-1.0F, -6.5F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.25F, -0.1F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, -5.6F, 0.0F, -0.3F, 0.0F, -0.16F * out));
            PartDefinition hardTine10 = hard1.addOrReplaceChild(side + "hard_tine_1_0", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 19).addBox(-0.5F, -2.8F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -1.2F, 0.0F, 1.45F, 0.0F, -0.1F * out));
            hardTine10.addOrReplaceChild(side + "hard_point_1_0", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 19).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -2.5F, 0.0F, -0.5F, 0.0F, 0.0F));
            PartDefinition hard2 = hard1.addOrReplaceChild(side + "hard_2", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 62).addBox(-1.0F, -6.3F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.35F, -0.3F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.1F, 0.0F, 0.1F * out));
            PartDefinition hardTine20 = hard2.addOrReplaceChild(side + "hard_tine_2_0", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 13).addBox(-0.5F, -4.6F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 1.25F, 0.0F, -0.1F * out));
            hardTine20.addOrReplaceChild(side + "hard_point_2_0", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 72).addBox(-0.5F, -3.4F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -4.1F, 0.0F, -0.45F, 0.0F, 0.0F));
            PartDefinition hard3 = hard2.addOrReplaceChild(side + "hard_3", CubeListBuilder.create().mirror(left)
                            .texOffs(68, 62).addBox(-1.0F, -5.4F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.45F, -0.2F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, -5.6F, 0.0F, 0.18F, 0.0F, 0.18F * out));
            hard3.addOrReplaceChild(side + "hard_tine_3_0", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 72).addBox(-0.5F, -3.8F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.05F, 0.0F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -1.2F, 0.0F, 0.95F, 0.0F, -0.1F * out));
            hard3.addOrReplaceChild(side + "hard_4", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 45).addBox(-0.5F, -4.4F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -4.8F, 0.0F, -0.3F, 0.0F, 0.1F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Still growing, in velvet.
            PartDefinition velvet = head.addOrReplaceChild(side + "velvet", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 62).addBox(-1.0F, -5.1F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.05F, -0.05F, 0.05F)),
                    PartPose.offsetAndRotation(1.7F * out, -4.0F, -0.4F, -0.72F, 0.0F, 0.42F * out));
            velvet.addOrReplaceChild(side + "velvet_tine_0_0", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 72).addBox(-1.0F, -3.4F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, -0.8F, 0.0F, 1.45F, 0.0F, -0.12F * out));
            PartDefinition velvet1 = velvet.addOrReplaceChild(side + "velvet_1", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 62).addBox(-1.0F, -5.3F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, -0.25F, 0.0F, -0.16F * out));
            velvet1.addOrReplaceChild(side + "velvet_tine_1_0", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 72).addBox(-1.0F, -2.7F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, -1.4F, 0.0F, 1.2F, 0.0F, -0.1F * out));
            velvet1.addOrReplaceChild(side + "velvet_2", CubeListBuilder.create().mirror(left)
                            .texOffs(68, 72).addBox(-1.0F, -3.5F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, 0.2F, 0.0F, 0.14F * out));
        }
        // The shaggy mane under a bull's throat.
        neck.addOrReplaceChild("mane", CubeListBuilder.create()
                        .texOffs(110, 24).addBox(-3.0F, -8.9F, -5.7F, 6.0F, 12.0F, 3.0F, new CubeDeformation(-0.3F))
                        .texOffs(124, 0).addBox(0.0F, -9.0F, -7.0F, 0.0F, 11.0F, 2.0F, SIDE_FACE),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(42, 72).addBox(-1.5F, -0.4F, -1.1F, 3.0F, 4.0F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -5.9F, 13.3F, 0.3F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 45).addBox(-2.0F, -4.276F, -3.0F, 4.0F, 11.0F, 6.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F))
                            .texOffs(28, 72).addBox(-1.5F, 5.424F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.05F, -0.3F, -0.2F)),
                    PartPose.offset(3.5F * out, 9.076F, -9.2F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 72).addBox(-1.5F, -0.75F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.25F, -0.05F, -0.05F))
                            .texOffs(32, 62).addBox(-1.5F, 0.7F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.45F, -0.1F, -0.35F)),
                    PartPose.offset(0.0F, 6.324F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 62).addBox(-1.5F, -0.4F, -2.304F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.05F, -0.4F, -0.1F)),
                    PartPose.offset(0.0F, 6.4F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 0).addBox(-2.5F, -4.4F, -4.0F, 5.0F, 11.0F, 8.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                            .texOffs(86, 45).addBox(-2.0F, 5.69F, -1.75F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.45F, -0.11F, -0.3F)),
                    PartPose.offset(3.3F * out, 3.82F, 8.4F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 72).addBox(-1.5F, -1.4F, -1.75F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, -0.35F))
                            .texOffs(20, 62).addBox(-1.5F, 0.6F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                    PartPose.offset(0.0F, 10.78F, 1.5F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 72).addBox(-1.5F, -0.4F, -2.304F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.05F, -0.4F, -0.1F)),
                    PartPose.offset(0.0F, 7.2F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(ElkEntity elk, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(elk, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.9F);
        BigDeerEntity.Antlers antlers = young || !elk.isBull() ? BigDeerEntity.Antlers.NONE : elk.getAntlers();
        show(antlers == BigDeerEntity.Antlers.VELVET, velvet);
        show(antlers == BigDeerEntity.Antlers.HARD, hard);
        if (elk.isLeaping()) {
            leap();
        }
    }
}
