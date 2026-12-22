package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cave.BlindCaveFishEntity;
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

/** A blind cave fish: a small deep pink fish with a silver line down its side, and smooth skin where its eyes would be. Texture 64x64. */
public class BlindCaveFishModel extends HierarchicalModel<BlindCaveFishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("blind_cave_fish"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart rightPectoral;
    private final ModelPart leftPectoral;

    public BlindCaveFishModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.tail = body.getChild("tail");
        this.rightPectoral = body.getChild("right_pectoral");
        this.leftPectoral = body.getChild("left_pectoral");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -3.1F, -3.7F, 3.0F, 6.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(18, 0).addBox(-1.0F, -2.6F, 1.7F, 2.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, -0.1F))
                        .texOffs(28, 12).addBox(-1.0F, -3.5F, -2.5F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F))
                        .texOffs(52, 0).addBox(-1.5F, -2.55F, -5.2F, 3.0F, 5.0F, 2.0F, new CubeDeformation(-0.35F, -0.25F, 0.0F))
                        .texOffs(40, 12).addBox(-1.0F, -1.35F, -6.7F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.3F))
                        .texOffs(28, 8).addBox(-1.0F, 0.25F, -7.05F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.05F)),
                PartPose.offset(0.0F, 20.6F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(10, 12).addBox(-1.0F, -1.5F, -0.7F, 2.0F, 3.0F, 3.0F, new CubeDeformation(-0.45F, -0.2F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 4.4F));
        tail.addOrReplaceChild("fork_up", CubeListBuilder.create()
                        .texOffs(28, 0).addBox(-0.5F, -1.55F, -0.2F, 1.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.05F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, 1.4F, 0.42F, 0.0F, 0.0F));
        tail.addOrReplaceChild("fork_down", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-0.5F, -0.45F, -0.2F, 1.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.05F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, 1.4F, -0.42F, 0.0F, 0.0F));
        body.addOrReplaceChild("dorsal", CubeListBuilder.create()
                        .texOffs(20, 12).addBox(-0.5F, -2.65F, -0.1F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.05F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, -0.6F, 0.18F, 0.0F, 0.0F));
        body.addOrReplaceChild("adipose", CubeListBuilder.create()
                        .texOffs(24, 8).addBox(-0.5F, -1.4F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.1F, 3.2F, 0.3F, 0.0F, 0.0F));
        body.addOrReplaceChild("anal", CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-0.5F, -0.6F, -0.2F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 2.2F, 0.6F, -0.25F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "pectoral", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 12).addBox(left ? -0.475F : -0.525F, -0.8F, -0.2F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.325F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.2F * out, 1.2F, -2.8F, 0.0F, 0.5F * out, -0.35F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "pelvic", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 8).addBox(left ? -0.475F : -0.525F, -0.45F, -0.15F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.325F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(0.7F * out, 2.4F, -1.2F, 0.0F, 0.2F * out, -0.3F * out));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BlindCaveFishEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean swimming = fish.isInWater();
        float wave = ageInTicks * (swimming ? 0.55F : 1.6F);
        tail.yRot = -Mth.sin(wave) * 0.45F;
        body.yRot = Mth.sin(wave) * 0.12F;
        rightPectoral.yRot += Mth.sin(ageInTicks * 0.35F) * 0.3F;
        leftPectoral.yRot -= Mth.sin(ageInTicks * 0.35F) * 0.3F;
        if (!swimming) {
            body.zRot = Mth.HALF_PI; // flopping about on its side
            body.y += 1.8F;
        }
    }
}
