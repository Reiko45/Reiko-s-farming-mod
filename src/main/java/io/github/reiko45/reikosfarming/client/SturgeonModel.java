package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.river.SturgeonEntity;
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
 * A sturgeon: a long grey fish older than the dinosaurs, with bony plates down its back and sides, a pointed snout with feelers under it and
 * a shark's tail. It cruises along the bottom, and a female full of roe is a good deal rounder. Fry are the same, only little. Texture
 * 128x128.
 */
public class SturgeonModel extends HierarchicalModel<SturgeonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sturgeon"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.75F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart barbels;
    private final ModelPart rightFin;
    private final ModelPart leftFin;
    private final ModelPart rear;
    private final ModelPart stem;
    private final ModelPart tailFin;

    public SturgeonModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.barbels = head.getChild("barbels");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
        this.rear = body.getChild("rear");
        this.stem = rear.getChild("stem");
        this.tailFin = stem.getChild("tail_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -4.6F, -12.0F, 9.0F, 9.0F, 18.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                        .texOffs(54, 0).addBox(-5.0F, -2.2F, -11.2F, 10.0F, 5.0F, 16.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(46, 27).addBox(-3.0F, 3.2F, -11.0F, 6.0F, 2.0F, 15.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(0, 27).addBox(-3.0F, -5.4F, -11.9F, 6.0F, 2.0F, 17.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F))
                        .texOffs(118, 35).addBox(-1.0F, -6.5F, -11.3F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(30, 60).addBox(-1.0F, -6.5F, -8.1F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(40, 60).addBox(-1.0F, -6.5F, -4.9F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(50, 60).addBox(-1.0F, -6.5F, -1.7F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(60, 60).addBox(-1.0F, -6.5F, 1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offset(0.0F, 14.0F, -1.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(88, 27).addBox(-4.0F, -3.8F, -6.0F, 8.0F, 7.0F, 7.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F))
                        .texOffs(106, 11).addBox(-3.0F, -2.0F, -9.6F, 6.0F, 4.0F, 4.0F)
                        .texOffs(0, 60).addBox(-2.5F, -1.35F, -13.0F, 5.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.15F, -0.2F))
                        .texOffs(18, 60).addBox(-1.5F, -0.85F, -15.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.15F, -0.4F))
                        .texOffs(102, 46).addBox(-3.0F, -4.0F, -5.1F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, -12.4F, 0.04F, 0.0F, 0.0F));
        // Four feelers it drags over the bottom, to taste what lies there.
        head.addOrReplaceChild("barbels", CubeListBuilder.create()
                        .texOffs(124, 21).addBox(-2.3F, -0.4F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                        .texOffs(90, 60).addBox(-1.2F, -0.4F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                        .texOffs(94, 60).addBox(0.2F, -0.4F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                        .texOffs(98, 60).addBox(1.3F, -0.4F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 1.8F, -9.2F, 0.35F, 0.0F, 0.0F));
        // Its mouth's underneath, and it hasn't a tooth in it.
        head.addOrReplaceChild("mouth", CubeListBuilder.create()
                        .texOffs(110, 21).addBox(-2.0F, -0.6F, -1.5F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offset(0.0F, 2.6F, -5.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 21).addBox(left ? -0.4F : -5.6F, -0.5F, -1.8F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                            .texOffs(88, 41).addBox(left ? 0.4F : -4.4F, -0.5F, 2.2F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.15F, -0.2F)),
                    PartPose.offsetAndRotation(3.8F * out, 3.2F, -10.0F, 0.1F, -0.45F * out, 0.25F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "under_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 21).addBox(left ? -0.6F : -3.4F, -0.5F, -1.2F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.15F, -0.4F)),
                    PartPose.offsetAndRotation(2.2F * out, 3.0F, 6.6F, 0.0F, -0.5F * out, 0.5F * out));
        }
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 46).addBox(-3.0F, -3.0F, -1.0F, 6.0F, 6.0F, 8.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F))
                        .texOffs(52, 46).addBox(-3.5F, -1.4F, -0.6F, 7.0F, 3.0F, 5.0F, new CubeDeformation(-0.165F, 0.035F, 0.035F))
                        .texOffs(70, 60).addBox(-1.0F, -4.41F, -0.28F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.235F, -0.235F, -0.48F))
                        .texOffs(80, 60).addBox(-1.0F, -4.41F, 2.52F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.235F, -0.235F, -0.48F))
                        .texOffs(118, 27).addBox(-0.5F, -6.4F, 3.5F, 1.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(86, 21).addBox(-0.5F, 2.4F, 4.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, -0.1F, 5.4F));
        PartDefinition stem = rear.addOrReplaceChild("stem", CubeListBuilder.create()
                        .texOffs(28, 46).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 8.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                        .texOffs(52, 54).addBox(-1.0F, -3.22F, 1.44F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.37F, -0.37F, -0.16F))
                        .texOffs(60, 54).addBox(-1.0F, -3.22F, 4.04F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.37F, -0.37F, -0.16F)),
                PartPose.offset(0.0F, -0.1F, 6.2F));
        PartDefinition tailFin = stem.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(76, 21).addBox(-1.0F, -1.5F, -0.8F, 2.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F)),
                PartPose.offset(0.0F, -0.4F, 7.2F));
        // A shark's tail: its backbone runs up into the top half.
        tailFin.addOrReplaceChild("upper_lobe", CubeListBuilder.create()
                        .texOffs(106, 0).addBox(-1.0F, -1.6F, -0.3F, 2.0F, 2.0F, 9.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(76, 46).addBox(-0.5F, 0.2F, 0.8F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, 0.8F, 0.52F, 0.0F, 0.0F));
        tailFin.addOrReplaceChild("lower_lobe", CubeListBuilder.create()
                        .texOffs(90, 46).addBox(-0.5F, -1.7F, -0.1F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.065F, -0.265F, -0.065F)),
                PartPose.offsetAndRotation(0.0F, 0.6F, 0.6F, -0.95F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SturgeonEntity sturgeon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + sturgeon.getId() * 11.0F;
        float quick = sturgeon.isInWater() ? sturgeon.isFry() ? 0.6F : 0.28F : 1.1F;
        body.y += 3.5F;
        body.xRot = headPitch * Mth.DEG_TO_RAD * 0.7F;
        body.yRot = Mth.sin(age * quick) * 0.05F;
        head.yRot = -Mth.sin(age * quick) * 0.09F;
        rear.yRot = -Mth.sin(age * quick - 0.8F) * 0.2F;
        stem.yRot = -Mth.sin(age * quick - 1.5F) * 0.28F;
        tailFin.yRot = -Mth.sin(age * quick - 2.2F) * 0.36F;
        rightFin.zRot += Mth.sin(age * 0.09F) * 0.12F;
        leftFin.zRot -= Mth.sin(age * 0.09F) * 0.12F;
        barbels.xRot += Mth.sin(age * 0.17F) * 0.12F;
        // resetPose leaves scale alone. What's in her shows, and only behind her head: that keeps its shape.
        float round = 1.0F + 0.22F * sturgeon.getRoundness();
        body.xScale = round;
        body.yScale = 1.0F + 0.14F * sturgeon.getRoundness();
        head.xScale = 1.0F / round;
        head.yScale = 1.0F / body.yScale;
        rear.xScale = head.xScale;
        rear.yScale = head.yScale;
    }
}
