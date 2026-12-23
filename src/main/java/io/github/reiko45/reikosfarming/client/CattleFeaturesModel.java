package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Cow;

/**
 * What makes a cow of a breed more than a box on legs, drawn over the vanilla cow: a broad nose and a chin, ears, a tuft on the poll,
 * horns, a rounded back, a brisket, a full udder, haunches and a long tail that swings. Laid out like vanilla's cow model (the same parts
 * at the same pivots, and a calf drawn the same way), so it takes the cow's pose and walk straight from it. Every breed has all of it: what
 * a breed hasn't got (an Angus has no horns, a beef cow no dairy udder) is left clear in its texture, {@code
 * textures/entity/breed/<breed>_features.png}. Breeds with a build of their own (a zebu's hump, a Highland's coat) change it in
 * {@link CattleBreedShapes}. A calf has no horns or udder yet.
 *
 * <p>The texture is 128x128, two texels to a pixel, as the breeds' skins are.
 */
public class CattleFeaturesModel<T extends Cow> extends QuadrupedModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("cattle_features"), "main");

    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart bag;
    private final ModelPart tail;
    private final ModelPart tailSwitch;

    public CattleFeaturesModel(ModelPart root) {
        // As vanilla's cow model: a calf's head drawn bigger and lower, its body half size.
        super(root, false, 10.0F, 4.0F, 2.0F, 2.0F, 24);
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        this.bag = body.getChild("bag");
        this.tail = body.getChild("tail");
        this.tailSwitch = tail.getChild("switch");
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(shape(), 64, 64);
    }

    /** The parts every breed has. */
    static MeshDefinition shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0.0F, 4.0F, -8.0F));
        // A broad, wet nose and a chin under it.
        head.addOrReplaceChild("muzzle", CubeListBuilder.create()
                        .texOffs(32, 27).addBox(-3.0F, 0.5F, -7.5F, 6.0F, 2.5F, 2.0F)
                        .texOffs(48, 27).addBox(-2.5F, 3.0F, -7.0F, 5.0F, 1.5F, 3.0F),
                PartPose.ZERO);
        // A tuft of hair on the poll, hanging over the forehead.
        head.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-2.0F, -4.5F, -6.5F, 4.0F, 2.0F, 4.5F),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears held out sideways, drooping a little.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 11).addBox(left ? -0.5F : -3.0F, -1.0F, -0.5F, 3.5F, 2.0F, 1.0F)
                            .texOffs(59, 11).addBox(left ? 3.0F : -4.0F, -0.5F, -0.5F, 1.0F, 1.5F, 1.0F),
                    PartPose.offsetAndRotation(3.9F * out, -2.4F, -2.0F, 0.12F, -0.25F * out, 0.28F * out));
            // Short horns that sweep out and curve up.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(51, 11).addBox(left ? 0.0F : -2.5F, -1.0F, -0.75F, 2.5F, 1.5F, 1.5F),
                    PartPose.offset(3.0F * out, -4.0F, -2.6F));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(19, 14).addBox(left ? 0.0F : -2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(2.2F * out, -0.5F, 0.0F, 0.35F, -0.35F * out, -0.55F * out));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(29, 14).addBox(left ? 0.0F : -1.5F, -0.25F, -0.25F, 1.5F, 0.5F, 0.5F),
                    PartPose.offsetAndRotation(1.8F * out, 0.0F, 0.0F, 0.25F, -0.3F * out, -0.75F * out));
        }
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 5.0F, 2.0F, (float) (Math.PI / 2), 0.0F, 0.0F));
        // Its back, rounded off.
        body.addOrReplaceChild("back", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -9.0F, 2.85F, 9.0F, 16.0F, 0.5F),
                PartPose.ZERO);
        // Its chest, hanging between its front legs.
        body.addOrReplaceChild("brisket", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-2.5F, -11.5F, -7.5F, 5.0F, 4.0F, 5.5F)
                        .texOffs(17, 27).addBox(-1.5F, -12.5F, -5.5F, 3.0F, 2.0F, 4.5F),
                PartPose.ZERO);
        // A dairy cow's full udder.
        body.addOrReplaceChild("bag", CubeListBuilder.create()
                        .texOffs(21, 17).addBox(-2.5F, -0.9F, -9.8F, 5.0F, 6.5F, 3.0F)
                        .texOffs(25, 14).addBox(-2.0F, -0.3F, -10.7F, 1.0F, 1.0F, 1.0F)
                        .texOffs(25, 14).addBox(-2.0F, 3.4F, -10.7F, 1.0F, 1.0F, 1.0F)
                        .texOffs(25, 14).addBox(1.0F, -0.3F, -10.7F, 1.0F, 1.0F, 1.0F)
                        .texOffs(25, 14).addBox(1.0F, 3.4F, -10.7F, 1.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        // A long tail with a tuft at the end.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(42, 0).addBox(-0.5F, 0.0F, -9.5F, 1.0F, 1.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 7.8F, 2.2F, 0.07F, 0.0F, 0.0F));
        tail.addOrReplaceChild("switch", CubeListBuilder.create()
                        .texOffs(37, 17).addBox(-1.0F, -1.0F, -5.5F, 2.0F, 2.0F, 5.5F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -9.1F, -0.05F, 0.0F, 0.0F));
        parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(19, 0).addBox(-2.5F, -3.0F, -3.125F, 5.0F, 7.0F, 6.5F, new CubeDeformation(-0.2F, 0.0F, -0.225F)),
                PartPose.offset(-4.0F, 12.0F, 7.0F));
        parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(19, 0).addBox(-2.5F, -3.0F, -3.125F, 5.0F, 7.0F, 6.5F, new CubeDeformation(-0.2F, 0.0F, -0.225F)),
                PartPose.offset(4.0F, 12.0F, 7.0F));
        parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create(),
                PartPose.offset(-4.0F, 12.0F, -6.0F));
        parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create(),
                PartPose.offset(4.0F, 12.0F, -6.0F));
        return mesh;
    }

    @Override
    public void setupAnim(T cow, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(cow, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        rightHorn.visible = !young;
        leftHorn.visible = !young;
        bag.visible = !young;
        // The tail swings from side to side, its tuft a little behind; each cow in her own time. (The body lies on its side: this is its y.)
        float swing = ageInTicks * 0.09F + cow.getId() * 1.7F;
        tail.yRot = Mth.sin(swing) * 0.16F;
        tailSwitch.yRot = Mth.sin(swing - 0.9F) * 0.22F;
    }
}
