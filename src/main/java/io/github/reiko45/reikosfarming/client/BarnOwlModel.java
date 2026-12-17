package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.owl.BarnOwlEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A barn owl: an upright, rounded body, a big round head with its heart-shaped face (painted on its front), wings folded
 * down its sides, a short tail and long feathered legs. In flight its body tips forward, its legs tuck back and its broad
 * wings beat slowly.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The renderer passes the wing beat in as
 * {@code ageInTicks}, the way a parrot's is.
 */
public class BarnOwlModel extends HierarchicalModel<BarnOwlEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("barn_owl"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart tail;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public BarnOwlModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.tail = root.getChild("tail");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 10).addBox(-2.5F, 0.0F, -2.0F, 5.0F, 6.0F, 4.0F),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 5.0F, 5.0F),
                PartPose.offset(0.0F, 16.5F, -0.5F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, 0.0F, -2.0F, 1.0F, 6.0F, 4.0F),
                PartPose.offset(-2.5F, 16.5F, 0.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(24, 0).mirror().addBox(0.0F, 0.0F, -2.0F, 1.0F, 6.0F, 4.0F),
                PartPose.offset(2.5F, 16.5F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(24, 10).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 21.0F, 1.5F, -0.9F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(24, 16).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(-1.2F, 22.0F, -0.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(24, 16).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(1.2F, 22.0F, -0.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BarnOwlEntity owl, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (owl.isFlying()) {
            // Tipped forward, legs tucked back under the tail, wings out and beating.
            body.xRot = 1.1F;
            body.y = 17.0F;
            head.y = 17.0F;
            head.z = -2.5F;
            head.xRot -= 0.6F;
            tail.y = 19.5F;
            tail.z = 4.5F;
            tail.xRot = -0.3F;
            rightLeg.xRot = 1.2F;
            leftLeg.xRot = 1.2F;
            rightLeg.y = 20.5F;
            leftLeg.y = 20.5F;
            rightLeg.z = 3.5F;
            leftLeg.z = 3.5F;
            rightWing.y = 17.5F;
            leftWing.y = 17.5F;
            rightWing.zRot = 0.5F + wingBeat * 0.6F;
            leftWing.zRot = -0.5F - wingBeat * 0.6F;
        } else {
            // Perched upright; it bobs its head now and then.
            body.xRot = 0.15F;
            rightWing.zRot = 0.05F;
            leftWing.zRot = -0.05F;
            if (owl.isResting()) {
                head.xRot = 0.25F;
                head.yRot *= 0.2F;
            }
        }
    }
}
