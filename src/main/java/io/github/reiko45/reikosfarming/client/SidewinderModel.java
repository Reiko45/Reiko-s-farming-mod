package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.desert.RattlesnakeEntity;
import io.github.reiko45.reikosfarming.dune.SidewinderEntity;
import java.util.Set;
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
import org.joml.Vector3f;

/**
 * A sidewinder: a small, sandy rattlesnake with rough scales, a row of blotches down its back and a horn over each eye. It goes over loose sand
 * sideways, throwing its body on ahead of it in loops that hardly touch the ground; and by day it lies sunk in the sand with nothing out but
 * its eyes and its horns. Texture 64x64.
 */
public class SidewinderModel extends RattlesnakeModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sidewinder"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.42F;
    /** A sheet is drawn once and seen from both sides: its front and back drawn in one place would flicker into each other. */
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);

    /** How thick each length of it is, from its neck to its rattle. */
    private static final float[] HEIGHTS = {1.73F, 2.02F, 2.45F, 2.88F, 3.17F, 3.31F, 3.31F, 3.17F, 3.02F, 2.74F, 2.3F, 1.87F, 1.44F};

    private final Vector3f sideways = new Vector3f();
    private final Vector3f sunk = new Vector3f();


    public SidewinderModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("segment0", CubeListBuilder.create()
                        .texOffs(34, 26).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.136F, 0.0F)),
                PartPose.offset(0.0F, 23.136F, -22.0F));
        parts.addOrReplaceChild("segment1", CubeListBuilder.create()
                        .texOffs(18, 26).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.065F, -0.457F, 0.035F)),
                PartPose.offset(0.0F, 22.992F, -18.0F));
        parts.addOrReplaceChild("segment2", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-2.0F, -1.5F, -0.5F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.276F, 0.0F)),
                PartPose.offset(0.0F, 22.776F, -14.0F));
        parts.addOrReplaceChild("segment3", CubeListBuilder.create()
                        .texOffs(18, 18).addBox(-2.0F, -1.5F, -0.5F, 4.0F, 3.0F, 5.0F, new CubeDeformation(0.035F, -0.025F, 0.035F)),
                PartPose.offset(0.0F, 22.56F, -10.0F));
        parts.addOrReplaceChild("segment4", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.3F, -0.416F, 0.0F)),
                PartPose.offset(0.0F, 22.416F, -6.0F));
        parts.addOrReplaceChild("segment5", CubeListBuilder.create()
                        .texOffs(20, 0).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.165F, -0.309F, 0.035F)),
                PartPose.offset(0.0F, 22.344F, -2.0F));
        parts.addOrReplaceChild("segment6", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F, -0.344F, 0.0F)),
                PartPose.offset(0.0F, 22.344F, 2.0F));
        parts.addOrReplaceChild("segment7", CubeListBuilder.create()
                        .texOffs(0, 9).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.265F, -0.381F, 0.035F)),
                PartPose.offset(0.0F, 22.416F, 6.0F));
        parts.addOrReplaceChild("segment8", CubeListBuilder.create()
                        .texOffs(20, 9).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, -0.488F, 0.0F)),
                PartPose.offset(0.0F, 22.488F, 10.0F));
        parts.addOrReplaceChild("segment9", CubeListBuilder.create()
                        .texOffs(36, 18).addBox(-2.0F, -1.5F, -0.5F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.065F, -0.097F, 0.035F)),
                PartPose.offset(0.0F, 22.632F, 14.0F));
        parts.addOrReplaceChild("segment10", CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-2.0F, -1.5F, -0.5F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, -0.348F, 0.0F)),
                PartPose.offset(0.0F, 22.848F, 18.0F));
        parts.addOrReplaceChild("segment11", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.165F, -0.029F, 0.035F)),
                PartPose.offset(0.0F, 23.064F, 22.0F));
        parts.addOrReplaceChild("segment12", CubeListBuilder.create()
                        .texOffs(50, 26).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.28F, 0.0F)),
                PartPose.offset(0.0F, 23.28F, 26.0F));
        parts.addOrReplaceChild("rattle", CubeListBuilder.create()
                        .texOffs(54, 23).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                        .texOffs(0, 41).addBox(-1.0F, -1.0F, 1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F))
                        .texOffs(46, 34).addBox(-1.5F, -1.0F, 2.0F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(54, 34).addBox(-1.0F, -0.5F, 3.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 22.6F, 30.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(40, 9).addBox(-3.0F, -1.7F, -3.9F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(16, 34).addBox(-2.5F, -1.65F, -6.4F, 5.0F, 3.0F, 3.0F, new CubeDeformation(-0.4F, -0.15F, 0.0F)),
                PartPose.offset(0.0F, 22.0F, -22.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The scale over each eye stands up like a little horn, and keeps the sand out.
            head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 18).addBox(-1.0F, -2.1F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.45F, -0.1F, -0.45F)),
                    PartPose.offsetAndRotation(1.9F * out, -1.7F, -2.6F, -0.35F, 0.0F, 0.35F * out));
        }
        head.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(32, 34).addBox(-1.5F, 0.6F, -10.0F, 3.0F, 0.0F, 4.0F, ONE_FACE),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected float height(int segment) {
        return HEIGHTS[Math.min(segment, HEIGHTS.length - 1)];
    }

    @Override
    protected boolean isHorned(RattlesnakeEntity snake) {
        return true;
    }

    /** Lying still it's in curves like any snake; going along, it lies right across the way it's going, and is lifted over in loops. */
    @Override
    protected void crawl(RattlesnakeEntity snake, int joint, float limbSwing, float moving, float partialTick, Vector3f to) {
        super.crawl(snake, joint, limbSwing * 0.4F, 0.0F, partialTick, to);
        float wave = joint * 0.95F - limbSwing * 1.5F;
        float ground = 24.0F - height(joint) * 0.5F;
        sideways.set((joint - 1.0F) * 2.9F - 6.0F, ground - Math.max(0.0F, Mth.cos(wave)) * 2.4F, Mth.sin(wave) * 4.6F + joint * 1.1F - 8.0F);
        to.lerp(sideways, moving);
        float buried = snake instanceof SidewinderEntity winder ? winder.getBuried(partialTick) : 0.0F;
        if (buried > 0.0F) {
            // Shuffled down into the sand in a flat coil, its back just breaking the surface here and there.
            float angle = 0.5F + joint * 0.78F;
            float radius = Math.max(1.5F, 8.4F - joint * 0.42F);
            sunk.set(Mth.sin(angle) * radius, 25.7F - (joint % 3 == 1 ? 0.6F : 0.0F), 3.0F - Mth.cos(angle) * radius);
            if (joint == 0) {
                sunk.set(0.0F, 24.5F, -7.4F);
            }
            to.lerp(sunk, buried);
        }
    }
}
