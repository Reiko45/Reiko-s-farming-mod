package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coralreef.LionfishEntity;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * A lionfish: striped all over, with a crown of long spines and front fins like a pair of fans. It drifts with its fins half folded; spreads
 * them as wide as they'll go to corner a fish; and tips itself nose down, spines first, at anyone it doesn't like. Texture 128x64.
 */
public class LionfishModel extends HierarchicalModel<LionfishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("lionfish"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.58F;
    /** A sheet is drawn once and seen from both sides: its front and back drawn in one place would flicker into each other. */
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);
    private static final int SPINES = 6;

    /** The spines down its back, from the front. */
    private final ModelPart[] spines = new ModelPart[SPINES];
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart jaw;
    private final ModelPart rightFin;
    private final ModelPart rightFanTop;
    private final ModelPart rightFanLow;
    private final ModelPart leftFin;
    private final ModelPart leftFanTop;
    private final ModelPart leftFanLow;
    private final ModelPart rightUnderFin;
    private final ModelPart leftUnderFin;
    private final ModelPart tail;
    private final ModelPart tailFin;

    public LionfishModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.jaw = body.getChild("head").getChild("jaw");
        this.rightFin = body.getChild("right_fin");
        this.rightFanTop = rightFin.getChild("right_fan_top");
        this.rightFanLow = rightFin.getChild("right_fan_low");
        this.leftFin = body.getChild("left_fin");
        this.leftFanTop = leftFin.getChild("left_fan_top");
        this.leftFanLow = leftFin.getChild("left_fan_low");
        this.rightUnderFin = body.getChild("right_under_fin");
        this.leftUnderFin = body.getChild("left_under_fin");
        this.tail = body.getChild("tail");
        this.tailFin = tail.getChild("tail_fin");
        for (int spine = 0; spine < SPINES; spine++) {
            spines[spine] = body.getChild("spine_" + spine);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -4.1F, -5.4F, 6.0F, 8.0F, 8.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(28, 0).addBox(-3.5F, -2.4F, -4.9F, 7.0F, 5.0F, 7.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(90, 0).addBox(-2.5F, -3.0F, 2.1F, 5.0F, 6.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                        .texOffs(50, 16).addBox(-0.5F, -6.0F, 2.8F, 1.0F, 4.0F, 4.0F, new CubeDeformation(-0.15F, -0.4F, -0.4F))
                        .texOffs(60, 16).addBox(-0.5F, 2.1F, 2.4F, 1.0F, 4.0F, 4.0F, new CubeDeformation(-0.15F, -0.3F, -0.4F)),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-3.0F, -3.7F, -4.4F, 6.0F, 7.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(20, 16).addBox(-2.5F, -2.0F, -6.7F, 5.0F, 5.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F))
                        .texOffs(0, 16).addBox(-3.0F, -1.0F, -4.0F, 6.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, -0.4F, -0.2F)),
                PartPose.offset(0.0F, 0.3F, -5.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-2.0F, -0.4F, -3.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F)),
                PartPose.offset(0.0F, 2.2F, -4.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A tassel over each eye.
            head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 12).addBox(-0.5F, -2.8F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                    PartPose.offsetAndRotation(1.6F * out, -3.2F, -2.8F, -0.45F, 0.0F, 0.35F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "barbel", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 12).addBox(-0.5F, -0.3F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(1.3F * out, 2.2F, -6.0F, -0.35F, 0.0F, -0.3F * out));
        }
        // The spines down its back, each with its own scrap of skin.
        body.addOrReplaceChild("spine_0", CubeListBuilder.create()
                        .texOffs(24, 24).addBox(-0.5F, -5.6F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(58, 24).addBox(-0.5F, -3.34F, -0.15F, 1.0F, 4.0F, 2.0F, new CubeDeformation(-0.35F, -0.26F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -3.756F, -4.4F, 0.34F, 0.0F, -0.16F));
        body.addOrReplaceChild("spine_1", CubeListBuilder.create()
                        .texOffs(120, 0).addBox(-0.5F, -7.6F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(116, 16).addBox(-0.5F, -4.39F, -0.15F, 1.0F, 5.0F, 2.0F, new CubeDeformation(-0.35F, -0.21F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -3.864F, -2.85F, 0.17F, 0.0F, 0.16F));
        body.addOrReplaceChild("spine_2", CubeListBuilder.create()
                        .texOffs(108, 0).addBox(-0.5F, -8.6F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(70, 16).addBox(-0.5F, -5.165F, -0.15F, 1.0F, 6.0F, 2.0F, new CubeDeformation(-0.35F, -0.435F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -3.9F, -1.3F, 0.0F, 0.0F, -0.16F));
        body.addOrReplaceChild("spine_3", CubeListBuilder.create()
                        .texOffs(108, 0).addBox(-0.5F, -8.6F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(76, 16).addBox(-0.5F, -5.165F, -0.15F, 1.0F, 6.0F, 2.0F, new CubeDeformation(-0.35F, -0.435F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -3.864F, 0.25F, -0.17F, 0.0F, 0.16F));
        body.addOrReplaceChild("spine_4", CubeListBuilder.create()
                        .texOffs(108, 0).addBox(-0.5F, -8.2F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(122, 16).addBox(-0.5F, -4.445F, -0.15F, 1.0F, 5.0F, 2.0F, new CubeDeformation(-0.35F, -0.155F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -3.756F, 1.8F, -0.34F, 0.0F, -0.16F));
        body.addOrReplaceChild("spine_5", CubeListBuilder.create()
                        .texOffs(124, 0).addBox(-0.5F, -6.6F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(18, 24).addBox(-0.5F, -4.115F, -0.15F, 1.0F, 5.0F, 2.0F, new CubeDeformation(-0.35F, -0.485F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -3.576F, 3.35F, -0.51F, 0.0F, 0.16F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition fin = body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(2.7F * out, 0.9F, -3.4F, 0.0F, -0.42F * out, -0.22F * out));
            // Its front fins: each is a pair of fans, that it can fold back or spread out like a net.
            fin.addOrReplaceChild(side + "fan_top", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 16).addBox(left ? 0.0F : -10.0F, 0.0F, 0.0F, 10.0F, 0.0F, 7.0F, ONE_FACE)
                            .texOffs(36, 12).addBox(left ? -0.3F : -10.7F, -0.5F, 0.0F, 11.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.35F, 0.0F, -0.42F * out));
            fin.addOrReplaceChild(side + "fan_low", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 24).addBox(left ? 0.0F : -9.0F, 0.0F, 0.0F, 9.0F, 0.0F, 6.0F, ONE_FACE)
                            .texOffs(60, 12).addBox(left ? -0.3F : -9.7F, -0.5F, 0.0F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 0.6F, 0.4F, 0.3F, -0.1F * out, 0.22F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "under_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(-0.5F, -0.3F, -0.8F, 1.0F, 6.0F, 3.0F, new CubeDeformation(-0.15F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(1.4F * out, 3.4F, -1.8F, 0.45F, -0.25F * out, -0.35F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(36, 16).addBox(-1.5F, -1.9F, -0.9F, 3.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F)),
                PartPose.offset(0.0F, 0.1F, 5.4F));
        tail.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(78, 0).addBox(-0.5F, -3.0F, -0.3F, 1.0F, 6.0F, 5.0F, new CubeDeformation(-0.15F, -0.2F, -0.3F))
                        .texOffs(64, 24).addBox(-0.5F, -2.5F, 4.2F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 0.1F, 2.6F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LionfishEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + fish.getId() * 13.0F;
        float spread = fish.getSpread(ageInTicks - fish.tickCount);
        float up = fish.getAction() == LionfishEntity.Action.WARNING ? spread : 0.0F;
        float drift = Mth.sin(age * 0.07F);
        body.xRot = headPitch * Mth.DEG_TO_RAD * 0.6F + drift * 0.05F + up * 0.45F;
        body.zRot = Mth.sin(age * 0.045F) * 0.08F;
        tail.yRot = Mth.sin(age * 0.14F) * 0.16F;
        tailFin.yRot = Mth.sin(age * 0.14F - 0.9F) * 0.24F;
        jaw.xRot = fish.getAction() == LionfishEntity.Action.CORNERING ? 0.28F * spread : 0.04F;
        for (int spine = 0; spine < SPINES; spine++) {
            // Laid back a little, till it minds something.
            spines[spine].xRot -= 0.3F * (1.0F - spread) + Mth.sin(age * 0.09F - spine * 0.5F) * 0.05F;
            spines[spine].zRot *= 0.7F + 0.8F * spread;
        }
        float fold = 0.5F * (1.0F - spread) + Mth.sin(age * 0.1F) * 0.12F;
        rightFin.yRot += fold;
        leftFin.yRot -= fold;
        rightFin.zRot += Mth.sin(age * 0.1F - 0.6F) * 0.1F;
        leftFin.zRot -= Mth.sin(age * 0.1F - 0.6F) * 0.1F;
        rightFanTop.zRot += 0.3F * spread + Mth.sin(age * 0.12F) * 0.08F;
        leftFanTop.zRot -= 0.3F * spread + Mth.sin(age * 0.12F) * 0.08F;
        rightFanLow.zRot -= 0.35F * spread;
        leftFanLow.zRot += 0.35F * spread;
        rightUnderFin.xRot += Mth.sin(age * 0.09F) * 0.12F;
        leftUnderFin.xRot += Mth.sin(age * 0.09F) * 0.12F;
    }
}
