package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamefish.WalleyeEntity;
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
 * A walleye: long and brassy, with great pale eyes and a white tip on the bottom of its tail. It puts the spiny fin on its back up when it feeds.
 * Texture 128x64.
 */
public class WalleyeModel extends HierarchicalModel<WalleyeEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("walleye"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.42F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart sail;
    private final ModelPart tail;
    private final ModelPart tailFin;
    private final ModelPart rightFin;
    private final ModelPart leftFin;
    private final ModelPart rightUnderFin;
    private final ModelPart leftUnderFin;

    public WalleyeModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.sail = body.getChild("sail");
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
                        .texOffs(0, 0).addBox(-3.0F, -4.0F, -7.8F, 6.0F, 8.0F, 13.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F))
                        .texOffs(38, 0).addBox(-3.5F, -2.4F, -6.9F, 7.0F, 5.0F, 11.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(74, 0).addBox(-2.0F, -4.8F, -7.2F, 4.0F, 2.0F, 12.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                        .texOffs(0, 21).addBox(-2.0F, 3.15F, -7.3F, 4.0F, 1.0F, 12.0F, new CubeDeformation(-0.1F, -0.05F, -0.3F))
                        .texOffs(86, 21).addBox(-2.5F, -3.0F, 4.7F, 5.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F))
                        .texOffs(104, 21).addBox(-0.5F, -6.9F, 3.3F, 1.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F))
                        .texOffs(76, 34).addBox(-0.5F, 2.6F, 4.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 21).addBox(-3.0F, -3.1F, -6.4F, 6.0F, 5.0F, 7.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(0, 34).addBox(-2.5F, -2.2F, -9.6F, 5.0F, 4.0F, 4.0F, new CubeDeformation(-0.4F))
                        .texOffs(44, 34).addBox(-2.0F, -3.6F, -5.0F, 4.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                PartPose.offset(0.0F, 0.1F, -7.4F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(58, 21).addBox(-2.5F, -0.2F, -8.9F, 5.0F, 2.0F, 9.0F, new CubeDeformation(-0.3F, -0.2F, -0.1F)),
                PartPose.offset(0.0F, 1.4F, -0.6F));
        // The spiny fin on its back, with a black mark at the back of it.
        body.addOrReplaceChild("sail", CubeListBuilder.create()
                        .texOffs(106, 0).addBox(-0.5F, -4.2F, 0.0F, 1.0F, 5.0F, 7.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, -3.8F, -5.4F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(18, 34).addBox(-2.0F, -2.5F, -0.6F, 4.0F, 5.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                        .texOffs(64, 34).addBox(-1.5F, -2.0F, 2.0F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 8.6F));
        PartDefinition tailFin = tail.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(122, 0).addBox(-0.5F, -2.5F, -0.4F, 1.0F, 5.0F, 2.0F, new CubeDeformation(-0.05F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 4.4F));
        tailFin.addOrReplaceChild("upper_lobe", CubeListBuilder.create()
                        .texOffs(116, 21).addBox(-0.5F, -1.9F, 0.0F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.1F, 0.9F, 0.46F, 0.0F, 0.0F));
        // With a white tip on it.
        tailFin.addOrReplaceChild("lower_lobe", CubeListBuilder.create()
                        .texOffs(32, 34).addBox(-0.5F, -1.1F, 0.0F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.14F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.1F, 0.9F, -0.46F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 34).addBox(-0.5F, -1.5F, 0.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.15F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(2.7F * out, 1.6F, -6.2F, 0.15F, -0.5F * out, -0.45F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "under_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 34).addBox(-0.5F, 0.0F, -1.1F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(1.2F * out, 3.5F, -4.4F, 0.6F, 0.0F, -0.4F * out));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WalleyeEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + fish.getId() * 11.0F;
        float going = fish.isInWater() ? Mth.clamp(limbSwingAmount * 4.0F, 0.0F, 1.0F) : 1.0F;
        // It never stops altogether: a flick now and then, and its front fins going, to stay where it is.
        float quick = !fish.isInWater() ? 1.5F : fish.isFry() ? 0.8F : 0.38F;
        float much = 0.3F + 0.7F * going;
        float swing = age * quick;
        float gape = fish.getGape(ageInTicks - fish.tickCount);
        body.y += 2.0F;
        body.xRot = headPitch * Mth.DEG_TO_RAD;
        body.yRot = Mth.sin(swing) * 0.05F * much;
        head.yRot = -Mth.sin(swing) * 0.06F * much;
        tail.yRot = -Mth.sin(swing - 0.8F) * 0.28F * much;
        tailFin.yRot = -Mth.sin(swing - 1.6F) * 0.4F * much;
        jaw.xRot = 0.02F + 0.02F * Mth.sin(age * 0.12F) + 0.6F * gape;
        head.xRot = -0.16F * gape;
        // resetPose leaves scale alone.
        sail.yScale = 0.7F + 0.08F * Mth.sin(age * 0.07F) + 0.3F * gape;
        rightFin.yRot += Mth.sin(age * 0.23F) * 0.28F * (1.3F - going);
        leftFin.yRot -= Mth.sin(age * 0.23F) * 0.28F * (1.3F - going);
        rightUnderFin.zRot += Mth.sin(age * 0.11F) * 0.12F;
        leftUnderFin.zRot -= Mth.sin(age * 0.11F) * 0.12F;
    }
}
