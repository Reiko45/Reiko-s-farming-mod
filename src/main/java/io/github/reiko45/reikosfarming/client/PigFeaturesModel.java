package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Pig;

/**
 * What a pig of a breed (or a mini pig) has over the vanilla pig: a broad snout and a jaw, ears (pricked, or great lop ones over its eyes),
 * a rounded back and belly, hams and shoulders, a crest of bristles and a curly tail. What a breed hasn't got is left clear in its texture,
 * {@code textures/entity/breed/<breed>_features.png}, two texels to a pixel.
 */
public class PigFeaturesModel<T extends Pig> extends PigModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pig_features"), "main");
    /** How far a lop ear hangs down. */
    private static final float LOP = 0.52F;

    private final ModelPart rightLopEar;
    private final ModelPart leftLopEar;
    private final ModelPart tail;

    public PigFeaturesModel(ModelPart root) {
        super(root);
        this.rightLopEar = head.getChild("right_lop_ear");
        this.leftLopEar = head.getChild("left_lop_ear");
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0.0F, 12.0F, -6.0F));
        // A broad snout.
        head.addOrReplaceChild("snout", CubeListBuilder.create()
                        .texOffs(37, 15).addBox(-2.5F, -0.45F, -10.15F, 5.0F, 3.5F, 2.5F, new CubeDeformation(0.0F, -0.05F, -0.15F)),
                PartPose.ZERO);
        // Its lower jaw.
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-2.0F, 2.6F, -9.2F, 4.0F, 1.5F, 3.0F),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Pricked ears.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 0).addBox(-1.5F, -3.0F, -0.5F, 3.0F, 3.5F, 1.0F)
                            .texOffs(43, 12).addBox(-0.75F, -4.0F, -0.5F, 1.5F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(2.7F * out, -3.6F, -4.6F, 0.15F, -0.25F * out, 0.3F * out));
            // Or great lop ones, hanging over its eyes.
            head.addOrReplaceChild(side + "lop_ear", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 15).addBox(-1.75F, -0.5F, -4.5F, 3.5F, 1.0F, 5.0F)
                            .texOffs(31, 12).addBox(-1.0F, -0.5F, -5.5F, 2.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(2.7F * out, -3.7F, -5.2F, 0.52F, -0.32F * out, 0.2F * out));
        }
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 11.0F, 2.0F, (float) (Math.PI / 2), 0.0F, 0.0F));
        // Its back, rounded off.
        body.addOrReplaceChild("back", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -9.0F, 0.9F, 7.0F, 14.0F, 0.5F),
                PartPose.ZERO);
        // And its belly.
        body.addOrReplaceChild("belly", CubeListBuilder.create()
                        .texOffs(15, 0).addBox(-3.5F, -8.0F, -7.825F, 7.0F, 13.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.ZERO);
        // A crest of bristles.
        body.addOrReplaceChild("bristles", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(-0.5F, -9.5F, 1.3F, 1.0F, 10.0F, 1.0F),
                PartPose.ZERO);
        // A curly tail.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(56, 8).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 1.5F, 1.0F),
                PartPose.offset(0.0F, 5.8F, -0.4F));
        tail.addOrReplaceChild("tail_curl", CubeListBuilder.create()
                        .texOffs(37, 12).addBox(-0.5F, 0.0F, -1.5F, 2.0F, 1.0F, 1.0F)
                        .texOffs(56, 5).addBox(0.75F, 0.0F, -0.625F, 1.0F, 1.0F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, 1.2F, 0.0F));
        parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(31, 0).addBox(-2.5F, -4.0F, -2.75F, 5.0F, 6.0F, 5.5F, new CubeDeformation(-0.1F, 0.0F, -0.15F)),
                PartPose.offset(-3.0F, 18.0F, 7.0F));
        parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(31, 0).addBox(-2.5F, -4.0F, -2.75F, 5.0F, 6.0F, 5.5F, new CubeDeformation(-0.1F, 0.0F, -0.15F)),
                PartPose.offset(3.0F, 18.0F, 7.0F));
        parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offset(-3.0F, 18.0F, -5.0F));
        parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offset(3.0F, 18.0F, -5.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(T pig, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(pig, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        // Its tail wriggles, and lop ears flap as it trots.
        tail.zRot = Mth.sin(ageInTicks * 0.12F + pig.getId()) * 0.25F;
        float flap = Mth.sin(limbSwing * 1.3324F) * 0.12F * limbSwingAmount;
        rightLopEar.xRot = LOP + flap;
        leftLopEar.xRot = LOP + flap;
    }
}
