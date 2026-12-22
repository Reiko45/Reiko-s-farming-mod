package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

/**
 * The wings of a Condor Glider, spread over the head of whoever's hanging from them: a bamboo frame with condor plumes tied to it in rows. They
 * flex a little in the wind. Texture 128x64.
 */
public class CondorGliderModel extends HierarchicalModel<AbstractClientPlayer> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("condor_glider"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 1.0F;

    private final ModelPart root;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart rightOuter;
    private final ModelPart leftWing;
    private final ModelPart leftOuter;

    public CondorGliderModel(ModelPart root) {
        this.root = root;
        this.tail = root.getChild("frame").getChild("tail");
        this.rightWing = root.getChild("right_wing");
        this.rightOuter = rightWing.getChild("right_outer");
        this.leftWing = root.getChild("left_wing");
        this.leftOuter = leftWing.getChild("left_outer");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A bamboo spar and keel, and the bar, with two straps down to the hands.
        PartDefinition frame = parts.addOrReplaceChild("frame", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, -1.2F, -3.0F, 2.0F, 2.0F, 17.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(96, 0).addBox(-1.5F, -1.7F, -1.4F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F))
                        .texOffs(96, 6).addBox(-7.0F, 2.5F, -1.0F, 14.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.4F))
                        .texOffs(108, 0).addBox(-5.7F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(112, 0).addBox(4.7F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(116, 0).addBox(-6.5F, 3.7F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(120, 0).addBox(5.5F, 3.7F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, -13.6F, -2.0F));
        frame.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(48, 19).addBox(-4.0F, -0.5F, -0.8F, 8.0F, 1.0F, 9.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.6F, 0.06F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Plumes tied to the cane in rows, the inner ones white.
            PartDefinition wing = parts.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 14).addBox(left ? -0.5F : -15.5F, -1.0F, -1.0F, 16.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                            .texOffs(38, 0).addBox(left ? -0.6F : -15.4F, -0.15F, 0.3F, 16.0F, 1.0F, 13.0F, new CubeDeformation(-0.2F, -0.15F, -0.4F))
                            .texOffs(82, 19).addBox(left ? -0.3F : -14.7F, -0.9F, 0.8F, 15.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.6F * out, -13.6F, -2.0F, 0.0F, -0.06F * out, -0.16F * out));
            PartDefinition outer = wing.addOrReplaceChild(side + "outer", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 14).addBox(left ? -0.7F : -14.3F, -0.5F, -1.0F, 15.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                            .texOffs(0, 19).addBox(left ? -0.3F : -13.7F, -0.2F, 0.3F, 14.0F, 1.0F, 10.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(15.0F * out, 0.0F, 0.0F, 0.0F, -0.1F * out, -0.1F * out));
            // The ends spread like a condor's.
            outer.addOrReplaceChild(side + "finger_0", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 14).addBox(left ? -0.4F : -7.6F, -0.5F, -0.9F, 8.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(13.4F * out, 0.1F, 0.4F, 0.0F, 0.1F * out, -0.12F * out));
            outer.addOrReplaceChild(side + "finger_1", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 10).addBox(left ? -0.4F : -8.6F, -0.5F, -0.9F, 9.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(13.4F * out, 0.1F, 2.6F, 0.0F, -0.06F * out, -0.12F * out));
            outer.addOrReplaceChild(side + "finger_2", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 25).addBox(left ? -0.5F : -8.5F, -0.5F, -0.9F, 9.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(13.4F * out, 0.1F, 4.8F, 0.0F, -0.22F * out, -0.12F * out));
            outer.addOrReplaceChild(side + "finger_3", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 25).addBox(left ? -0.5F : -7.5F, -0.5F, -0.9F, 8.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(13.4F * out, 0.1F, 7.0F, 0.0F, -0.38F * out, -0.12F * out));
            outer.addOrReplaceChild(side + "finger_4", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 30).addBox(left ? -0.5F : -6.5F, -0.5F, -0.9F, 7.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(13.4F * out, 0.1F, 9.2F, 0.0F, -0.54F * out, -0.12F * out));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float flex = Mth.sin(ageInTicks * 0.17F) * 0.035F + Mth.sin(ageInTicks * 0.41F) * 0.012F;
        rightWing.zRot += flex;
        leftWing.zRot -= flex;
        rightOuter.zRot += flex * 1.6F;
        leftOuter.zRot -= flex * 1.6F;
        tail.xRot += Mth.sin(ageInTicks * 0.23F) * 0.05F;
    }
}
