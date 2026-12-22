package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.river.PiranhaEntity;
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
 * A piranha: as deep as it's long, blunt in the face, with a red belly, red eyes, and a bottom jaw that sticks out with a saw's row of
 * teeth in it. In a frenzy it's never still, and snaps at everything. Texture 64x64.
 */
public class PiranhaModel extends HierarchicalModel<PiranhaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("piranha"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.38F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailFin;
    private final ModelPart rightFin;
    private final ModelPart leftFin;

    public PiranhaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.tail = body.getChild("tail");
        this.tailFin = tail.getChild("tail_fin");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -5.5F, -5.4F, 6.0F, 11.0F, 10.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(32, 0).addBox(-3.5F, -3.4F, -4.6F, 7.0F, 7.0F, 8.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                        .texOffs(0, 33).addBox(-2.0F, -6.8F, -4.2F, 4.0F, 2.0F, 8.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(24, 33).addBox(-2.0F, 4.8F, -4.9F, 4.0F, 2.0F, 8.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(48, 33).addBox(-2.0F, -3.6F, 4.1F, 4.0F, 7.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.1F))
                        .texOffs(52, 21).addBox(-0.5F, -10.1F, -1.2F, 1.0F, 4.0F, 5.0F, new CubeDeformation(-0.015F, -0.265F, -0.165F))
                        .texOffs(56, 15).addBox(-0.5F, -9.0F, 3.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                        .texOffs(58, 43).addBox(-0.5F, -4.7F, 5.4F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, -0.3F, -0.2F))
                        .texOffs(14, 43).addBox(-0.5F, 4.1F, 2.2F, 1.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 14.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-2.5F, -4.4F, -9.6F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(0, 52).addBox(-2.5F, -2.75F, -11.0F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, -0.15F, 0.0F))
                        .texOffs(32, 15).addBox(-2.0F, -5.3F, -8.2F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // Its bottom jaw sticks out past the top one.
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(28, 21).addBox(-2.5F, -0.3F, -6.4F, 5.0F, 4.0F, 7.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(26, 43).addBox(-2.0F, 2.6F, -5.0F, 4.0F, 2.0F, 6.0F, new CubeDeformation(-0.365F)),
                PartPose.offset(0.0F, 2.0F, -5.6F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-1.5F, -2.4F, -1.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F)),
                PartPose.offset(0.0F, -0.2F, 6.6F));
        tail.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(20, 21).addBox(-0.5F, -4.5F, -0.3F, 1.0F, 9.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(14, 52).addBox(-0.5F, -6.2F, 1.8F, 1.0F, 4.0F, 3.0F, new CubeDeformation(-0.15F, -0.2F, -0.2F))
                        .texOffs(22, 52).addBox(-0.5F, 2.2F, 1.8F, 1.0F, 4.0F, 3.0F, new CubeDeformation(-0.15F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 2.2F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 43).addBox(-0.5F, -1.3F, -0.4F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.15F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(2.6F * out, 1.8F, -3.2F, 0.0F, -0.5F * out, -0.25F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "under_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 15).addBox(-0.5F, -0.2F, -1.1F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(1.0F * out, 5.6F, -1.6F, 0.35F, 0.0F, -0.35F * out));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PiranhaEntity piranha, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + piranha.getId() * 7.0F;
        boolean wild = piranha.isFrenzied();
        float quick = !piranha.isInWater() || wild ? 1.9F : 0.7F;
        float wag = Mth.sin(age * quick);
        body.xRot = headPitch * Mth.DEG_TO_RAD;
        body.yRot = wag * 0.06F;
        head.yRot = -wag * 0.07F;
        tail.yRot = -Mth.sin(age * quick - 0.7F) * (wild ? 0.5F : 0.32F);
        tailFin.yRot = -Mth.sin(age * quick - 1.5F) * (wild ? 0.6F : 0.4F);
        rightFin.yRot += Mth.sin(age * 0.6F) * 0.25F;
        leftFin.yRot -= Mth.sin(age * 0.6F) * 0.25F;
        jaw.xRot = wild ? 0.25F + Mth.sin(age * 2.3F) * 0.25F : 0.05F + Math.max(0.0F, Mth.sin(age * 0.11F) - 0.8F) * 1.4F;
        if (wild) {
            body.zRot = Mth.sin(age * 0.9F) * 0.3F;
        }
    }
}
