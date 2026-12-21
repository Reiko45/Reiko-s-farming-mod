package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import io.github.reiko45.reikosfarming.swan.CallDucks;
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
 * A duck: a long, low body with a tail that turns up at the back, a short neck, a round head with a broad flat bill,
 * wings folded along its sides, and short orange legs with webbed feet.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It waddles (the body rocks from side to side as it
 * walks), flaps when it's in the air, and dips its head right down to peck the bugs off a crop. Ducklings are the same
 * model drawn half size. A call duck has a big round head, a short stubby bill and a short, compact body, and throws its head
 * up when it calls the alarm.
 */
public class DuckModel extends HierarchicalModel<DuckEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("duck"), "main");

    private static final float BODY_Y = 18.5F;
    private static final float HEAD_Y = 16.5F;
    private static final float HEAD_Z = -3.0F;
    private static final float WING_Y = 16.5F;
    private static final float WING_Z = -2.5F;
    private static final float LEG_Y = 21.0F;
    private static final float LEG_Z = 1.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart bill;
    private final ModelPart body;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public DuckModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.bill = head.getChild("bill");
        this.body = root.getChild("body");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The head, and the neck under it.
                        .texOffs(32, 0).addBox(-2.0F, -6.5F, -2.5F, 4.0F, 4.0F, 4.0F)
                        .texOffs(32, 8).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, HEAD_Y, HEAD_Z));
        // The bill sticking out in front low down, from the face, so a call duck's can be drawn short.
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-1.5F, -0.5F, -3.0F, 3.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, -4.0F, -2.5F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The body, and the tail turned up at the back.
                        .texOffs(0, 0).addBox(-3.0F, -2.5F, -4.5F, 6.0F, 5.0F, 9.0F)
                        .texOffs(48, 4).addBox(-2.0F, -3.5F, 4.0F, 4.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 4.0F, 7.0F),
                PartPose.offset(-3.0F, WING_Y, WING_Z));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 14).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 4.0F, 7.0F),
                PartPose.offset(3.0F, WING_Y, WING_Z));
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(32, 14).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(32, 17).addBox(-1.0F, 2.0F, -2.0F, 2.0F, 1.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().mirror()
                .texOffs(32, 14).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(32, 17).addBox(-1.0F, 2.0F, -2.0F, 2.0F, 1.0F, 2.0F);
        root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.5F, LEG_Y, LEG_Z));
        root.addOrReplaceChild("left_leg", mirroredLeg, PartPose.offset(1.5F, LEG_Y, LEG_Z));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(DuckEntity duck, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    /** {@code ageInTicks} carries the wing flap, as for hens (see {@link DuckRenderer#getBob}). */
    @Override
    public void setupAnim(DuckEntity duck, float limbSwing, float limbSwingAmount, float flap, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // A waddle: the legs step and the body rocks from side to side with them.
        float step = limbSwing * 0.6662F;
        rightLeg.xRot = Mth.cos(step) * 1.4F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.4F * limbSwingAmount;
        body.zRot = Mth.sin(step) * 0.12F * limbSwingAmount;

        // Wings: folded, or flapping in the air.
        rightWing.zRot = flap;
        leftWing.zRot = -flap;

        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        if (CallDucks.isCallDuck(duck) && !duck.isBaby()) {
            // A big round head on a short body, and a stubby little bill.
            head.xScale = head.yScale = head.zScale = 1.3F;
            head.y += 0.6F;
            head.z += 0.8F;
            bill.zScale = 0.55F;
            body.zScale = 0.82F;
            rightWing.zScale = leftWing.zScale = 0.82F;
            rightWing.z += 0.6F;
            leftWing.z += 0.6F;
        }
        float call = duck.callAmount(partialTick);
        if (call > 0.0F) {
            // Head thrown up and back, calling.
            head.xRot -= call * 0.8F;
        }
        float peck = duck.peckAmount(partialTick);
        if (peck > 0.0F) {
            // Bill right down to the crop, and back up.
            head.xRot = peck * 1.25F;
            head.z -= peck * 1.0F;
        }
        if (duck.isInWater()) {
            // Paddling: the feet kick slowly under the water whether or not it's going anywhere.
            rightLeg.xRot = Mth.cos(duck.tickCount * 0.3F) * 0.6F;
            leftLeg.xRot = -rightLeg.xRot;
        }
    }
}
