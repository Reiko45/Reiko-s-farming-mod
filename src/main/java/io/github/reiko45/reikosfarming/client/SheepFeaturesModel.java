package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.animal.Sheep;

/**
 * What a sheep of a breed has over the vanilla sheep: a nose, ears (held out level, or long and hanging), a Jacob's four horns, a tail
 * (an Awassi's is broad and full of fat) and a milk sheep's udder. It grazes and walks as the vanilla sheep does. What a breed hasn't got
 * is left clear in its texture, {@code textures/entity/breed/<breed>_features.png}, two texels to a pixel.
 */
public class SheepFeaturesModel extends SheepModel<Sheep> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sheep_features"), "main");
    public static final ModelLayerLocation FLEECE_LAYER = new ModelLayerLocation(ReikosFarming.id("sheep_fleece"), "main");

    private final ModelPart[] grownUp;

    public SheepFeaturesModel(ModelPart root) {
        super(root);
        this.grownUp = new ModelPart[] {head.getChild("right_horn"), head.getChild("left_horn"), head.getChild("right_side_horn"),
                head.getChild("left_side_horn"), body.getChild("bag")};
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0.0F, 6.0F, -8.0F));
        // A nose, longer than its face.
        head.addOrReplaceChild("muzzle", CubeListBuilder.create()
                        .texOffs(0, 9).addBox(-2.0F, -0.4F, -7.5F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears held out level.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(37, 9).addBox(left ? -0.5F : -3.5F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                            .texOffs(60, 9).addBox(left ? 3.5F : -4.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(2.9F * out, -2.4F, -1.4F, 0.1F, -0.35F * out, -0.1F * out));
            // Or long ones, hanging.
            head.addOrReplaceChild(side + "long_ear", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 9).addBox(left ? -0.5F : -5.0F, -1.0F, -0.5F, 5.5F, 2.0F, 1.0F)
                            .texOffs(13, 13).addBox(left ? 5.0F : -6.0F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(3.0F * out, -2.2F, -1.8F, 0.1F, -0.2F * out, 1.0F * out));
            // A Jacob's upper horns, standing up.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(55, 0).addBox(left ? 0.0F : -3.0F, -0.75F, -0.75F, 3.0F, 1.5F, 1.5F),
                    PartPose.offsetAndRotation(1.5F * out, -4.0F, -2.2F, -0.2F, 0.0F, -1.25F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(55, 3).addBox(left ? 0.0F : -3.0F, -0.75F, -0.75F, 3.0F, 1.5F, 1.5F),
                    PartPose.offsetAndRotation(2.8F * out, 0.0F, 0.0F, 0.0F, -0.25F * out, 0.0F));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(55, 6).addBox(left ? 0.0F : -2.5F, -0.5F, -0.5F, 2.5F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(2.8F * out, 0.0F, 0.0F, 0.0F, -0.3F * out, 0.15F * out));
            // And its lower ones, curling round its cheeks.
            PartDefinition sideHorn = head.addOrReplaceChild(side + "side_horn", CubeListBuilder.create().mirror(left)
                            .texOffs(47, 9).addBox(left ? 0.0F : -2.5F, -0.75F, -0.75F, 2.5F, 1.5F, 1.5F),
                    PartPose.offsetAndRotation(2.8F * out, -3.2F, -2.4F, 0.0F, -0.15F * out, 0.35F * out));
            PartDefinition sideHornMiddle = sideHorn.addOrReplaceChild(side + "side_horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 13).addBox(left ? 0.0F : -2.5F, -0.5F, -0.5F, 2.5F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(2.2F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F * out));
            sideHornMiddle.addOrReplaceChild(side + "side_horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(7, 13).addBox(left ? 0.0F : -2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(2.3F * out, 0.0F, 0.0F, 0.0F, 0.7F * out, 0.6F * out));
        }
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 5.0F, 2.0F, (float) (Math.PI / 2), 0.0F, 0.0F));
        // An Awassi's broad tail, full of fat.
        body.addOrReplaceChild("fat_tail", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -0.5F, -5.5F, 6.0F, 2.5F, 6.0F)
                        .texOffs(12, 9).addBox(-2.0F, 0.0F, -7.5F, 4.0F, 1.5F, 2.0F)
                        .texOffs(55, 9).addBox(-0.5F, 0.0F, -9.0F, 1.0F, 1.0F, 1.5F),
                PartPose.offsetAndRotation(0.0F, 7.6F, -1.2F, 0.12F, 0.0F, 0.0F));
        // Or a thin one.
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(39, 0).addBox(-0.75F, -0.625F, -6.0F, 1.5F, 1.5F, 6.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 7.6F, -1.0F, 0.1F, 0.0F, 0.0F));
        // A milk sheep's udder.
        body.addOrReplaceChild("bag", CubeListBuilder.create()
                        .texOffs(24, 0).addBox(-2.0F, 0.5F, -10.0F, 4.0F, 5.0F, 3.5F)
                        .texOffs(17, 13).addBox(-1.8F, 1.6F, -11.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(17, 13).addBox(0.8F, 1.6F, -11.0F, 1.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create(),
                PartPose.offset(-3.0F, 12.0F, 7.0F));
        parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create(),
                PartPose.offset(3.0F, 12.0F, 7.0F));
        parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create(),
                PartPose.offset(-3.0F, 12.0F, -5.0F));
        parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create(),
                PartPose.offset(3.0F, 12.0F, -5.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** A breed's fleece: rounder than vanilla's, with a topknot, on the same parts. It takes a dye as vanilla's does. */
    public static LayerDefinition createFleeceLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(36, 28).addBox(-3.0F, -4.0F, -4.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.6F))
                        .texOffs(40, 22).addBox(-2.5F, -5.4F, -5.4F, 5.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 6.0F, -8.0F));
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -11.5F, -8.5F, 11.0F, 19.0F, 9.0F, new CubeDeformation(-0.1F))
                        .texOffs(0, 28).addBox(-4.0F, -10.0F, 0.35F, 8.0F, 16.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                        .texOffs(18, 28).addBox(-4.0F, -10.0F, -9.3F, 8.0F, 16.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(40, 0).addBox(-6.3F, -10.0F, -7.0F, 1.0F, 16.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(40, 0).addBox(5.3F, -10.0F, -7.0F, 1.0F, 16.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(16, 45).addBox(-4.0F, -12.3F, -7.0F, 8.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(0, 55).addBox(-4.0F, 7.3F, -7.0F, 8.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 5.0F, 2.0F, (float) (Math.PI / 2), 0.0F, 0.0F));
        parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 45).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.5F)),
                PartPose.offset(-3.0F, 12.0F, 7.0F));
        parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 45).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.5F)),
                PartPose.offset(3.0F, 12.0F, 7.0F));
        parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 45).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.5F)),
                PartPose.offset(-3.0F, 12.0F, -5.0F));
        parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(0, 45).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.5F)),
                PartPose.offset(3.0F, 12.0F, -5.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(Sheep sheep, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(sheep, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        for (ModelPart part : grownUp) {
            part.visible = !young; // a lamb has no horns or udder yet
        }
    }
}
