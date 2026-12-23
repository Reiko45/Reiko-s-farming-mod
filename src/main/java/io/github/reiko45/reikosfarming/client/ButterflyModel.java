package io.github.reiko45.reikosfarming.client;


import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.insect.ButterflyEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A butterfly: a slim body with two antennae, and two pairs of big flat wings, the forewing lying over the hindwing, painted
 * on top and (paler) underneath, each kind with its own outline. The skin is three times as fine as usual, for the veins and
 * spots.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. In flight its wings beat fast and its body bobs; settled
 * on a flower it holds its wings up together over its back, opening them slowly now and then.
 */
public class ButterflyModel extends HierarchicalModel<ButterflyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("butterfly"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart antennae;
    private final ModelPart rightWing;
    private final ModelPart leftWing;

    public ButterflyModel(ModelPart root) {
        // Culled: each wing is a flat sheet with its upper side and underside drawn on its two faces, so only the face
        // turned towards the camera may be drawn, or the underside shows through from above.
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.antennae = root.getChild("antennae");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 8).addBox(-1.0F, -1.05F, -2.3333F, 2.0F, 2.0F, 2.6667F, new CubeDeformation(-0.15F, -0.1F, -0.0333F))
                        .texOffs(31, 8).addBox(-0.6667F, -0.7167F, -3.4167F, 1.3333F, 1.3333F, 1.3333F, new CubeDeformation(-0.0667F, -0.0167F, -0.0167F))
                        .texOffs(37, 8).addBox(-0.8833F, -0.75F, -3.45F, 0.6667F, 1.0F, 1.0F, new CubeDeformation(-0.0333F, -0.1F, -0.1F))
                        .texOffs(41, 8).addBox(0.2167F, -0.75F, -3.45F, 0.6667F, 1.0F, 1.0F, new CubeDeformation(-0.0333F, -0.1F, -0.1F))
                        .texOffs(18, 8).addBox(-0.6667F, -0.6667F, 0.1F, 1.3333F, 1.3333F, 2.0F, new CubeDeformation(-0.0667F, -0.0167F, 0.0F))
                        .texOffs(25, 8).addBox(-0.5F, -0.45F, 1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.05F, 0.0F, -0.05F))
                        .texOffs(45, 8).addBox(-0.3333F, -0.2833F, 3.5F, 0.6667F, 0.6667F, 1.0F, new CubeDeformation(-0.0533F, -0.0333F, -0.1F))
                        .texOffs(62, 0).addBox(-0.1667F, 0.3917F, -3.6833F, 0.3333F, 0.6667F, 0.6667F, new CubeDeformation(-0.0667F, -0.0583F, -0.0833F))
                        .texOffs(62, 2).addBox(-0.8667F, 0.675F, -1.9867F, 0.3333F, 1.0F, 0.3333F, new CubeDeformation(-0.0867F, -0.025F, -0.0867F))
                        .texOffs(62, 4).addBox(-0.8667F, 0.675F, -1.1867F, 0.3333F, 1.0F, 0.3333F, new CubeDeformation(-0.0867F, -0.025F, -0.0867F))
                        .texOffs(49, 8).addBox(-0.8667F, 0.675F, -0.3867F, 0.3333F, 1.0F, 0.3333F, new CubeDeformation(-0.0867F, -0.025F, -0.0867F))
                        .texOffs(51, 8).addBox(0.5333F, 0.675F, -1.9867F, 0.3333F, 1.0F, 0.3333F, new CubeDeformation(-0.0867F, -0.025F, -0.0867F))
                        .texOffs(53, 8).addBox(0.5333F, 0.675F, -1.1867F, 0.3333F, 1.0F, 0.3333F, new CubeDeformation(-0.0867F, -0.025F, -0.0867F))
                        .texOffs(55, 8).addBox(0.5333F, 0.675F, -0.3867F, 0.3333F, 1.0F, 0.3333F, new CubeDeformation(-0.0867F, -0.025F, -0.0867F)),
                PartPose.offset(0.0F, 20.0F, 0.0F));
        parts.addOrReplaceChild("antennae", CubeListBuilder.create()
                        .texOffs(10, 8).addBox(-2.0F, -4.0F, 0.0F, 4.0F, 4.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 19.5F, -3.3F, 0.35F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 0).addBox(left ? 0.0F : -8.6F, 0.0F, -6.0F, 8.6F, 0.0F, 7.6F)
                            .texOffs(33, 0).addBox(left ? 0.0F : -7.2F, 0.12F, -1.0F, 7.2F, 0.0F, 7.0F),
                    PartPose.offset(0.6F * out, 19.5F, -0.6F));
        }
        return LayerDefinition.create(mesh, 64, 16);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ButterflyEntity butterfly, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float lift;
        if (butterfly.isPerched()) {
            // Wings held open in a shallow V to bask, closing up slowly now and then.
            float close = Math.max(0.0F, Mth.sin(ageInTicks * 0.05F + butterfly.getId()));
            lift = 0.45F + close * close * close * 1.0F;
        } else {
            // Quick beats, and a body that bobs with them.
            lift = 0.35F + Mth.sin(ageInTicks * 1.9F + butterfly.getId()) * 0.95F;
            float bob = Mth.cos(ageInTicks * 1.9F + butterfly.getId()) * 0.6F;
            body.y += bob;
            antennae.y += bob;
            rightWing.y += bob;
            leftWing.y += bob;
        }
        rightWing.zRot = lift;
        leftWing.zRot = -lift;
        antennae.xRot += Mth.sin(ageInTicks * 0.2F) * 0.08F;
    }
}
