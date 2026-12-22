package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamefish.BassEntity;
import io.github.reiko45.reikosfarming.gamefish.GameFishEntity;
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
 * A largemouth bass: deep in the body and mostly mouth, with a low spiny fin on its back and a tall soft one behind it. Its mouth drops open
 * like a bucket when it goes for something, and all its fins stand out when it leaps. Texture 128x64.
 */
public class BassModel extends HierarchicalModel<BassEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("largemouth_bass"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.42F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailFin;
    private final ModelPart rightFin;
    private final ModelPart leftFin;
    private final ModelPart rightUnderFin;
    private final ModelPart leftUnderFin;

    public BassModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.tail = body.getChild("tail");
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
                        .texOffs(0, 0).addBox(-3.5F, -5.0F, -6.6F, 7.0F, 10.0F, 10.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(34, 0).addBox(-4.0F, -3.3F, -5.8F, 8.0F, 7.0F, 8.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(30, 20).addBox(-2.5F, -6.2F, -6.0F, 5.0F, 2.0F, 9.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                        .texOffs(58, 20).addBox(-2.5F, 4.0F, -6.3F, 5.0F, 2.0F, 9.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                        .texOffs(92, 0).addBox(-3.0F, -4.0F, 2.7F, 6.0F, 8.0F, 4.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(38, 31).addBox(-0.5F, -8.4F, -4.0F, 1.0F, 3.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F))
                        .texOffs(116, 20).addBox(-0.5F, -8.7F, 2.6F, 1.0F, 5.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(66, 0).addBox(-3.0F, -4.8F, -6.5F, 6.0F, 7.0F, 7.0F, new CubeDeformation(0.0F, -0.4F, -0.1F))
                        .texOffs(74, 31).addBox(-2.5F, -3.4F, -8.8F, 5.0F, 5.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F))
                        .texOffs(52, 31).addBox(-2.5F, -5.6F, -5.2F, 5.0F, 2.0F, 6.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                        .texOffs(86, 20).addBox(-3.5F, 0.5F, -8.6F, 7.0F, 2.0F, 8.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 0.2F, -6.0F));
        // The bottom of that mouth.
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-3.0F, 0.0F, -9.0F, 6.0F, 2.0F, 9.0F, new CubeDeformation(-0.265F, 0.035F, 0.035F))
                        .texOffs(14, 31).addBox(-2.5F, 1.4F, -7.0F, 5.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 2.0F, 0.4F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 31).addBox(-2.0F, -3.5F, -0.8F, 4.0F, 7.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(90, 31).addBox(-1.5F, -2.5F, 1.6F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(0, 41).addBox(-0.5F, 2.4F, -0.9F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 6.4F));
        tail.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-0.5F, -4.0F, -0.7F, 1.0F, 8.0F, 3.0F, new CubeDeformation(-0.05F, -0.4F, -0.3F))
                        .texOffs(120, 0).addBox(-0.5F, -5.4F, 1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F))
                        .texOffs(114, 31).addBox(-0.5F, 0.4F, 1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F))
                        .texOffs(34, 15).addBox(-0.5F, -1.0F, 1.5F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 4.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 31).addBox(-0.5F, -1.5F, -0.4F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.15F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(3.0F * out, 1.8F, -4.6F, 0.15F, -0.55F * out, -0.35F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "under_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 41).addBox(-0.5F, -0.1F, -1.1F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(1.3F * out, 4.6F, -3.0F, 0.5F, 0.0F, -0.4F * out));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BassEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + fish.getId() * 11.0F;
        float going = fish.isInWater() ? Mth.clamp(limbSwingAmount * 4.0F, 0.0F, 1.0F) : 1.0F;
        // It never stops altogether: a flick now and then, and its front fins going, to stay where it is.
        float quick = !fish.isInWater() ? 1.5F : fish.isFry() ? 0.8F : 0.42F;
        float much = 0.3F + 0.7F * going;
        float swing = age * quick;
        float gape = fish.getGape(ageInTicks - fish.tickCount);
        boolean leaping = fish.getMood() == GameFishEntity.Mood.LEAPING;
        body.y += 1.2F;
        body.xRot = headPitch * Mth.DEG_TO_RAD;
        body.zRot = leaping ? Mth.sin(ageInTicks * 0.9F) * 0.35F : 0.0F;
        body.yRot = Mth.sin(swing) * 0.05F * much;
        head.yRot = -Mth.sin(swing) * 0.06F * much;
        tail.yRot = -Mth.sin(swing - 0.8F) * (leaping ? 0.6F : 0.3F * much);
        tailFin.yRot = -Mth.sin(swing - 1.6F) * (leaping ? 0.6F : 0.42F * much);
        jaw.xRot = 0.03F + 0.02F * Mth.sin(age * 0.13F) + Math.max(0.75F * gape, leaping ? 0.35F : 0.0F);
        head.xRot = -0.22F * gape;
        rightFin.yRot += Mth.sin(age * 0.23F) * 0.28F * (1.3F - going);
        leftFin.yRot -= Mth.sin(age * 0.23F) * 0.28F * (1.3F - going);
        rightUnderFin.zRot += Mth.sin(age * 0.11F) * 0.12F;
        leftUnderFin.zRot -= Mth.sin(age * 0.11F) * 0.12F;
    }
}
