package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/** Fur Earmuffs as they're worn: a leather band over the crown, and a round puff of chinchilla fur on each ear. Texture 64x32. */
public class FurEarmuffsModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("fur_earmuffs"), "main");

    public FurEarmuffsModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition parts = mesh.getRoot();
        for (String part : new String[] {"hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            parts.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        // The band goes round outside the hat layer of the skin, which stands half a pixel off the head.
        CubeListBuilder head = CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.4F, -9.5F, -1.0F, 10.8F, 0.9F, 2.0F)
                .texOffs(28, 0).addBox(-5.4F, -8.6F, -1.0F, 0.8F, 4.0F, 2.0F)
                .texOffs(28, 0).mirror().addBox(4.6F, -8.6F, -1.0F, 0.8F, 4.0F, 2.0F).mirror(false);
        for (boolean left : new boolean[] {false, true}) {
            head.mirror(left)
                    .texOffs(0, 8).addBox(left ? 4.6F : -6.6F, -6.0F, -2.5F, 2.0F, 5.0F, 5.0F)
                    .texOffs(16, 8).addBox(left ? 6.6F : -7.4F, -5.5F, -2.0F, 0.8F, 4.0F, 4.0F)
                    .texOffs(28, 8).addBox(left ? 4.9F : -6.2F, -6.6F, -2.0F, 1.3F, 6.2F, 4.0F)
                    .texOffs(40, 8).addBox(left ? 4.9F : -6.2F, -5.5F, -3.1F, 1.3F, 4.0F, 6.2F);
        }
        parts.addOrReplaceChild("head", head, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }
}
