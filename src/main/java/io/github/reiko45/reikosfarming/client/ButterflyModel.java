package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.insect.ButterflyEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A butterfly: a slim body with two antennae, and two big flat wings, each a forewing and a hindwing in one, painted on top
 * and (paler) underneath. Drawn at half size by {@link ButterflyRenderer}, so the wings get twice the detail.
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
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 10).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 7.0F),
                PartPose.offset(0.0F, 20.0F, 0.0F));
        root.addOrReplaceChild("antennae", CubeListBuilder.create().texOffs(0, 20).addBox(-2.0F, -4.0F, 0.0F, 4.0F, 4.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 19.5F, -4.0F, 0.35F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, 0.0F, -4.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(-1.0F, 19.5F, 0.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(0.0F, 0.0F, -4.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(1.0F, 19.5F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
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
