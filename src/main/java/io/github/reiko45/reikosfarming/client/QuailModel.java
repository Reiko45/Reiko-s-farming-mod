package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.quail.QuailEntity;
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
 * A quail: a plump round body low on short legs, a small head on no neck to speak of with a stubby beak, wings folded at its
 * sides and a short tail tipped up.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Chicks are the same model drawn half size. The Quail Cage's
 * renderer poses it with {@link #poseResting} to peck and look about.
 */
public class QuailModel extends HierarchicalModel<QuailEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("quail"), "main");

    private static final float BODY_Y = 20.0F;
    private static final float HEAD_Y = 18.5F;
    private static final float HEAD_Z = -3.0F;
    private static final float TAIL_TILT = 0.5F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public QuailModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.tail = root.getChild("tail");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The round head, and the stubby beak.
                        .texOffs(24, 0).addBox(-1.5F, -3.0F, -2.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(36, 0).addBox(-0.5F, -1.8F, -3.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, HEAD_Y, HEAD_Z));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 5.0F, 6.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(24, 8).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 19.0F, 3.0F, TAIL_TILT, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-1.0F, 0.0F, -2.5F, 1.0F, 3.0F, 5.0F),
                PartPose.offset(-2.5F, 18.5F, 0.5F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 12).mirror().addBox(0.0F, 0.0F, -2.5F, 1.0F, 3.0F, 5.0F),
                PartPose.offset(2.5F, 18.5F, 0.5F));
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(40, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(44, 0).addBox(-1.0F, 2.0F, -1.5F, 2.0F, 0.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().mirror()
                .texOffs(40, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(44, 0).addBox(-1.0F, 2.0F, -1.5F, 2.0F, 0.0F, 2.0F);
        root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.0F, 22.0F, 0.5F));
        root.addOrReplaceChild("left_leg", mirroredLeg, PartPose.offset(1.0F, 22.0F, 0.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** {@code ageInTicks} carries the wing flap, as for hens (see {@link QuailRenderer#getBob}). */
    @Override
    public void setupAnim(QuailEntity quail, float limbSwing, float limbSwingAmount, float flap, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // Quick little steps: it scurries rather than walks, its head bobbing.
        float step = limbSwing * 1.2F;
        rightLeg.xRot = Mth.cos(step) * 1.4F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.4F * limbSwingAmount;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.z += Mth.sin(step * 2.0F) * 0.5F * limbSwingAmount;
        rightWing.zRot = flap;
        leftWing.zRot = -flap;
    }

    /**
     * Poses it standing still, for a cage: {@code peck} from 0 (head up) to 1 (head down to the straw), its head turned by
     * {@code headYaw} radians.
     */
    public void poseResting(float peck, float headYaw) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = headYaw;
        head.xRot = peck * 1.1F;
        head.y += peck * 2.0F;
        head.z -= peck * 0.5F;
        tail.xRot = TAIL_TILT + peck * 0.3F;
    }
}
