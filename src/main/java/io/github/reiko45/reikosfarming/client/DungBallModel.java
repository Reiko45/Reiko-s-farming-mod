package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** A dung beetle's ball. Texture 64x64. */
public final class DungBallModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("dung_ball"), "main");
    /** How far its middle is from its edge, and from the top of the model, in pixels. */
    public static final float RADIUS = 5.0F;
    public static final float MIDDLE = 19.0F;

    private DungBallModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("ball", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                        .texOffs(0, 16).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                        .texOffs(24, 16).addBox(-3.0F, 4.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                        .texOffs(32, 0).addBox(-5.0F, -3.0F, -3.0F, 1.0F, 6.0F, 6.0F)
                        .texOffs(46, 0).addBox(4.0F, -3.0F, -3.0F, 1.0F, 6.0F, 6.0F)
                        .texOffs(48, 16).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 6.0F, 1.0F)
                        .texOffs(0, 23).addBox(-3.0F, -3.0F, 4.0F, 6.0F, 6.0F, 1.0F),
                PartPose.offset(0.0F, 19.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
