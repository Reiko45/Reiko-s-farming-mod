package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamefish.GameFishEntity;
import io.github.reiko45.reikosfarming.gamefish.PikeEntity;
import net.minecraft.client.model.HierarchicalModel;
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
 * A northern pike: as long as a torpedo, with a bill like a duck's full of needles, and its fins all the way back by its tail. It hangs still but
 * for its fins, and bends like a bow before it shoots. Texture 128x128.
 */
public class PikeModel extends HierarchicalModel<PikeEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("northern_pike"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.46F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rear;
    private final ModelPart tail;
    private final ModelPart tailFin;
    private final ModelPart rightFin;
    private final ModelPart leftFin;
    private final ModelPart rightUnderFin;
    private final ModelPart leftUnderFin;

    public PikeModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rear = body.getChild("rear");
        this.tail = rear.getChild("tail");
        this.tailFin = tail.getChild("tail_fin");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
        this.rightUnderFin = body.getChild("right_under_fin");
        this.leftUnderFin = body.getChild("left_under_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.5F, -10.6F, 6.0F, 7.0F, 16.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(44, 0).addBox(-4.0F, -2.4F, -9.9F, 8.0F, 5.0F, 15.0F, new CubeDeformation(-0.4F, -0.2F, -0.3F))
                        .texOffs(90, 0).addBox(-2.0F, -4.1F, -10.0F, 4.0F, 1.0F, 15.0F)
                        .texOffs(0, 23).addBox(-2.0F, 3.0F, -10.2F, 4.0F, 1.0F, 15.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(66, 23).addBox(-3.0F, -3.2F, -7.4F, 6.0F, 5.0F, 8.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(76, 50).addBox(-2.5F, -1.75F, -10.1F, 5.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F))
                        .texOffs(58, 50).addBox(-2.5F, -0.9F, -13.6F, 5.0F, 2.0F, 4.0F)
                        .texOffs(8, 50).addBox(-2.0F, -3.4F, -5.9F, 4.0F, 1.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 0.1F, -10.4F));
        // The bottom of its bill, with the teeth in it.
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(60, 39).addBox(-3.0F, -0.3F, -13.3F, 6.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F))
                        .texOffs(94, 23).addBox(-3.0F, -0.4F, -7.1F, 6.0F, 3.0F, 8.0F, new CubeDeformation(-0.065F, -0.365F, -0.265F)),
                PartPose.offset(0.0F, 1.0F, -1.0F));
        // All its fins are back here, by its tail: they shoot it forward.
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(38, 23).addBox(-3.0F, -3.0F, -0.9F, 6.0F, 6.0F, 8.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(0, 39).addBox(-3.0F, -2.0F, -1.0F, 6.0F, 4.0F, 7.0F, new CubeDeformation(0.035F, -0.165F, -0.365F))
                        .texOffs(46, 39).addBox(-0.5F, -6.5F, 1.0F, 1.0F, 4.0F, 6.0F, new CubeDeformation(-0.065F, -0.065F, -0.165F))
                        .texOffs(114, 39).addBox(-0.5F, 2.4F, 1.6F, 1.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 5.2F));
        PartDefinition tail = rear.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(26, 39).addBox(-2.0F, -2.5F, -0.8F, 4.0F, 5.0F, 6.0F, new CubeDeformation(-0.2F))
                        .texOffs(30, 50).addBox(-2.5F, -1.5F, -0.8F, 5.0F, 3.0F, 4.0F, new CubeDeformation(-0.265F, -0.065F, -0.165F)),
                PartPose.offset(0.0F, 0.0F, 6.6F));
        PartDefinition tailFin = tail.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(0, 50).addBox(-0.5F, -3.0F, -0.8F, 1.0F, 6.0F, 3.0F, new CubeDeformation(-0.05F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 4.6F));
        tailFin.addOrReplaceChild("upper_lobe", CubeListBuilder.create()
                        .texOffs(86, 39).addBox(-0.5F, -1.9F, -0.2F, 1.0F, 3.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.2F, 1.0F, 0.5F, 0.0F, 0.0F));
        tailFin.addOrReplaceChild("lower_lobe", CubeListBuilder.create()
                        .texOffs(100, 39).addBox(-0.5F, -1.1F, -0.3F, 1.0F, 3.0F, 6.0F, new CubeDeformation(-0.14F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 1.2F, 1.0F, -0.5F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 50).addBox(-0.5F, -1.5F, 0.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.15F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(2.9F * out, 2.0F, -8.6F, 0.2F, -0.5F * out, -0.5F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "under_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 50).addBox(-0.5F, -0.2F, -1.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.5F * out, 3.1F, 1.6F, 0.7F, 0.0F, -0.45F * out));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PikeEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + fish.getId() * 11.0F;
        float going = fish.isInWater() ? Mth.clamp(limbSwingAmount * 3.0F, 0.0F, 1.0F) : 1.0F;
        // It never stops altogether: a flick now and then, and its front fins going, to stay where it is.
        float quick = !fish.isInWater() ? 1.5F : fish.isFry() ? 0.8F : 0.34F;
        float much = 0.3F + 0.7F * going;
        float swing = age * quick;
        float gape = fish.getGape(ageInTicks - fish.tickCount);
        // Drawn up in an S, trembling.
        float coil = fish.getMood() == GameFishEntity.Mood.COILED ? 1.0F + 0.06F * Mth.sin(ageInTicks * 2.1F) : 0.0F;
        body.y += 3.0F;
        body.xRot = headPitch * Mth.DEG_TO_RAD;
        body.yRot = Mth.sin(swing) * 0.03F * much + 0.34F * coil;
        head.yRot = -Mth.sin(swing) * 0.05F * much - 0.32F * coil;
        rear.yRot = -Mth.sin(swing - 0.7F) * 0.16F * much - 0.62F * coil;
        tail.yRot = -Mth.sin(swing - 1.4F) * 0.24F * much - 0.2F * coil;
        tailFin.yRot = -Mth.sin(swing - 2.1F) * 0.36F * much + 0.5F * coil;
        jaw.xRot = 0.02F + 0.015F * Mth.sin(age * 0.09F) + 0.62F * gape;
        head.xRot = -0.2F * gape;
        rightFin.yRot += Mth.sin(age * 0.23F) * 0.28F * (1.3F - going);
        leftFin.yRot -= Mth.sin(age * 0.23F) * 0.28F * (1.3F - going);
        rightUnderFin.zRot += Mth.sin(age * 0.11F) * 0.12F;
        leftUnderFin.zRot -= Mth.sin(age * 0.11F) * 0.12F;
    }
}
