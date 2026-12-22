package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A Dog Sled: a slatted ash basket laced up the sides, on two long runners that curl up in front to a brush bow; a tall handlebar behind it, treads
 * on the runners' tails for the musher to stand on, and a brake between them. There's a tarpaulin over the load, and a plaid blanket.
 *
 * <p>Drawn as the Reindeer Sled is (see {@link ReindeerSledModel}): facing +z, with -y up, the origin on the ground under its middle.
 */
public class DogSledModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("dog_sled"), "main");
    /** The red webbing of its lines, on its texture: a patch 16 by 4. */
    static final Strap LINE = new Strap(112, 124, 16, 4, 128, 128, 0.05F);
    /** Where the lines are tied to it, at the foot of the brush bow: how far up and forward, in blocks. */
    public static final double TIED_UP = 0.26;
    public static final double TIED_AHEAD = 1.12;

    private final ModelPart root;

    public DogSledModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Two long runners, shod with steel, and a tread at the back of each for the musher to stand on.
            PartDefinition runner = parts.addOrReplaceChild(side + "runner", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 0).addBox(-1.0F, -1.0F, -21.0F, 2.0F, 1.0F, 36.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                            .texOffs(0, 37).addBox(-0.5F, -2.0F, -21.0F, 1.0F, 1.0F, 36.0F)
                            .texOffs(102, 64).addBox(-1.0F, -2.7F, -20.0F, 2.0F, 1.0F, 7.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offset(6.5F * out, 0.0F, 0.0F));
            PartDefinition curl = runner.addOrReplaceChild(side + "curl", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 98).addBox(-1.0F, -1.1F, 0.0F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, -1.0F, 14.6F, 0.5F, 0.0F, 0.0F));
            curl.addOrReplaceChild(side + "curl_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 98).addBox(-1.0F, -1.1F, -0.3F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 4.6F, 0.55F, 0.0F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The uprights that carry its bed.
            parts.addOrReplaceChild(side + "post", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 0).addBox(-0.5F, -4.7F, -8.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                            .texOffs(122, 0).addBox(-0.5F, -4.7F, 0.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                            .texOffs(122, 0).addBox(-0.5F, -4.7F, 8.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(6.5F * out, -2.0F, 0.0F, 0.0F, 0.0F, -0.1F * out));
        }
        // The brush bow, to keep trees out of the basket.
        PartDefinition bow = parts.addOrReplaceChild("bow", CubeListBuilder.create()
                        .texOffs(108, 31).addBox(-4.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.3F)),
                PartPose.offset(0.0F, -7.2F, 21.2F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            bow.addOrReplaceChild(side + "bow_side", CubeListBuilder.create().mirror(left)
                            .texOffs(68, 94).addBox(left ? -0.3F : -4.7F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(3.7F * out, 0.0F, 0.0F, 0.0F, 0.88F * out, 0.0F));
        }
        // A slatted basket, laced up the sides, its rails rising to the back.
        PartDefinition bed = parts.addOrReplaceChild("bed", CubeListBuilder.create()
                        .texOffs(0, 74).addBox(-5.5F, -7.1F, -10.5F, 11.0F, 1.0F, 23.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            bed.addOrReplaceChild(side + "lacing", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 0).addBox(left ? 0.0F : 0.0F, -14.0F, -10.5F, 0.0F, 7.4F, 23.0F, SIDE_FACE),
                    PartPose.offset(5.7F * out, 0.0F, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            bed.addOrReplaceChild(side + "rail", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 37).addBox(-0.5F, -1.05F, -24.6F, 1.0F, 2.0F, 25.0F, new CubeDeformation(0.0F, -0.45F, 0.0F)),
                    PartPose.offsetAndRotation(5.7F * out, -6.2F, 12.8F, -0.305F, 0.0F, 0.0F));
        }
        // The handlebar.
        PartDefinition handle = parts.addOrReplaceChild("handle", CubeListBuilder.create()
                        .texOffs(84, 31).addBox(-5.0F, -18.7F, -1.0F, 10.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, -9.6F, 0.24F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition handlePost = handle.addOrReplaceChild(side + "handle_post", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 98).addBox(-1.0F, -16.6F, -1.0F, 2.0F, 17.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F)),
                    PartPose.offset(6.3F * out, 0.0F, 0.0F));
            handlePost.addOrReplaceChild(side + "handle_corner", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 31).addBox(-1.0F, -2.7F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, 0.0F, 0.0F, -0.72F * out));
        }
        handle.addOrReplaceChild("crosspiece", CubeListBuilder.create()
                        .texOffs(74, 72).addBox(-6.0F, -0.5F, -0.5F, 12.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -8.6F, 0.0F));
        // The brake: a bar with claws, to stamp on.
        parts.addOrReplaceChild("brake", CubeListBuilder.create()
                        .texOffs(54, 98).addBox(-1.0F, -0.5F, -5.75F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.4F, -0.1F, -0.25F))
                        .texOffs(82, 94).addBox(-4.5F, -0.6F, -6.9F, 9.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(122, 6).addBox(-4.1F, -0.1F, -6.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F))
                        .texOffs(122, 6).addBox(3.1F, -0.1F, -6.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -11.5F, 0.1F, 0.0F, 0.0F));
        // What every musher takes along: a tarpaulin strapped down over the load, and a blanket.
        parts.addOrReplaceChild("load", CubeListBuilder.create()
                        .texOffs(68, 74).addBox(-5.0F, -2.7F, -6.85F, 10.0F, 3.0F, 17.0F, new CubeDeformation(-0.4F, -0.1F, -0.25F))
                        .texOffs(8, 98).addBox(-4.0F, -3.8F, -6.0F, 8.0F, 2.0F, 15.0F, new CubeDeformation(0.0F, -0.4F, -0.2F))
                        .texOffs(74, 64).addBox(-5.0F, -4.5F, -10.3F, 10.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F)),
                PartPose.offset(0.0F, -7.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    public void render(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        root.render(pose, buffer, light, overlay);
    }
}
