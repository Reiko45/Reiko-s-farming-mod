package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.GoatModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.goat.Goat;

/**
 * What a goat of a breed (or a mini goat) has over the vanilla goat: the end of its nose, ears (pricked, or long and hanging), horns of its
 * own, a short tail, a milk goat's udder and an Angora's ringlets. The horns are in vanilla's horn parts, so a goat that has rammed one
 * off goes without it. What a breed hasn't got is left clear in its texture, {@code textures/entity/breed/<breed>_features.png},
 * two texels to a pixel.
 */
public class GoatFeaturesModel<T extends Goat> extends GoatModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("goat_features"), "main");

    private final ModelPart bag;
    private final ModelPart tail;

    public GoatFeaturesModel(ModelPart root) {
        super(root);
        this.bag = body.getChild("bag");
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(1.0F, 14.0F, 0.0F));
        // The end of its nose.
        PartDefinition nose = head.addOrReplaceChild("nose", CubeListBuilder.create()
                        .texOffs(37, 15).addBox(-2.5F, -1.9F, -9.4F, 4.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -8.0F, -8.0F, 0.9599F, 0.0F, 0.0F));
        // Hair hanging over its forehead.
        nose.addOrReplaceChild("forelock", CubeListBuilder.create()
                        .texOffs(49, 15).addBox(-1.75F, -0.4F, -3.0F, 3.5F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(-0.5F, -4.0F, 1.2F, -0.22F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Pricked ears, held out to the sides.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 22).addBox(left ? -0.5F : -3.5F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                            .texOffs(54, 6).addBox(left ? 3.5F : -4.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(-0.5F + 2.4F * out, -9.8F, -8.6F, 0.1F, -0.35F * out, -0.35F * out));
            // Or long ones, hanging beside its face.
            head.addOrReplaceChild(side + "long_ear", CubeListBuilder.create().mirror(left)
                            .texOffs(23, 22).addBox(left ? -0.5F : -6.0F, -1.25F, -0.5F, 6.5F, 2.5F, 1.0F)
                            .texOffs(60, 12).addBox(left ? 6.0F : -7.0F, -0.75F, -0.5F, 1.0F, 1.5F, 1.0F),
                    PartPose.offsetAndRotation(-0.5F + 2.3F * out, -9.6F, -8.6F, 0.25F, -0.1F * out, 1.2F * out));
            // In vanilla's own horn parts, so that a goat that has lost one goes without it: long, swept back ones, or small ones.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left),
                    PartPose.offset(-0.5F, 0.0F, 0.0F));
            PartDefinition swept = horn.addOrReplaceChild(side + "swept", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 0).addBox(-1.0F, -3.5F, -1.0F, 2.0F, 3.5F, 2.0F),
                    PartPose.offsetAndRotation(1.5F * out, -9.7F, -7.6F, -0.5F, 0.0F, 0.18F * out));
            PartDefinition sweptMiddle = swept.addOrReplaceChild(side + "swept_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(11, 22).addBox(-0.75F, -3.5F, -0.75F, 1.5F, 3.5F, 1.5F),
                    PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.55F, 0.0F, 0.1F * out));
            sweptMiddle.addOrReplaceChild(side + "swept_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 8).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.55F, 0.0F, 0.12F * out));
            PartDefinition small = horn.addOrReplaceChild(side + "small", CubeListBuilder.create().mirror(left)
                            .texOffs(17, 22).addBox(-0.75F, -2.5F, -0.75F, 1.5F, 2.5F, 1.5F),
                    PartPose.offsetAndRotation(1.5F * out, -9.9F, -8.0F, -0.25F, 0.0F, 0.12F * out));
            small.addOrReplaceChild(side + "small_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 22).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 2.5F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -2.3F, 0.0F, -0.45F, 0.0F, 0.05F * out));
        }
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        // Its croup, rounded off.
        body.addOrReplaceChild("back", CubeListBuilder.create()
                        .texOffs(37, 8).addBox(-2.5F, -17.6F, 3.0F, 6.0F, 1.0F, 5.5F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.ZERO);
        // An Angora's long coat, behind the shoulders.
        body.addOrReplaceChild("coat", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.75F, -17.6F, 1.8F, 10.5F, 14.0F, 8.0F, new CubeDeformation(-0.15F, 0.0F, -0.2F)),
                PartPose.ZERO);
        // A short tail, turned up.
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-1.0F, -0.625F, -0.5F, 2.0F, 1.5F, 3.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offsetAndRotation(0.5F, -16.6F, 8.8F, 0.55F, 0.0F, 0.0F));
        // A milk goat's udder.
        body.addOrReplaceChild("bag", CubeListBuilder.create()
                        .texOffs(37, 0).addBox(-1.5F, -7.25F, 3.2F, 4.0F, 3.5F, 4.5F, new CubeDeformation(0.0F, -0.05F, 0.0F))
                        .texOffs(52, 22).addBox(-1.2F, -4.15F, 4.0F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.0F, -0.15F, 0.0F))
                        .texOffs(52, 22).addBox(1.2F, -4.15F, 4.0F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.0F, -0.15F, 0.0F)),
                PartPose.ZERO);
        parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create(),
                PartPose.offset(-3.0F, 14.0F, 4.0F));
        parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create(),
                PartPose.offset(1.0F, 14.0F, 4.0F));
        parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create(),
                PartPose.offset(-3.0F, 14.0F, -6.0F));
        parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create(),
                PartPose.offset(1.0F, 14.0F, -6.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T goat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(goat, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        bag.visible = !young;
        // Now and then it wags its tail.
        float time = ageInTicks * 0.05F + goat.getId() * 1.3F;
        tail.yRot = Mth.sin(ageInTicks * 0.9F) * 0.35F * Math.max(0.0F, Mth.sin(time) - 0.7F) / 0.3F;
    }
}
