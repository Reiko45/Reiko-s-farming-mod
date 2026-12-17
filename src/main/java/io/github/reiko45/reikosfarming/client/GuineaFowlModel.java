package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.guinea.GuineaFowlEntity;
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
 * A guinea fowl: a plump, round-backed body with a drooping tail, a short bare neck, a small head topped with its bony
 * helmet (the casque), a stubby beak with red wattles under it, wings folded along its sides, and short grey legs.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z (the renderer draws it at 0.8 size). It scurries with
 * quick steps, flaps in the air, and roosts with its legs tucked under it and its head drawn in. When it raises the alarm it
 * stretches up tall, half opens its wings and jerks its head about; when it pecks, its head bobs down.
 */
public class GuineaFowlModel extends HierarchicalModel<GuineaFowlEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("guinea_fowl"), "main");

    private static final float BODY_Y = 17.5F;
    private static final float HEAD_Y = 15.0F;
    private static final float HEAD_Z = -3.5F;
    private static final float WING_Y = 14.5F;
    private static final float WING_Z = -3.0F;
    private static final float LEG_Y = 20.0F;
    private static final float LEG_Z = 1.0F;
    /** How far it sinks when it roosts, legs tucked away. */
    private static final float ROOST_DROP = 3.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public GuineaFowlModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The round body, the hump of its back, and the tail drooping at the back.
                        .texOffs(0, 0).addBox(-3.0F, -3.0F, -4.5F, 6.0F, 6.0F, 9.0F)
                        .texOffs(0, 15).addBox(-2.5F, -4.0F, -3.5F, 5.0F, 1.0F, 7.0F)
                        .texOffs(24, 15).addBox(-2.0F, -2.5F, 4.0F, 4.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The bare neck, the head, the casque on top, the beak and the wattles under it.
                        .texOffs(30, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                        .texOffs(38, 0).addBox(-1.5F, -6.0F, -2.5F, 3.0F, 3.0F, 4.0F)
                        .texOffs(52, 0).addBox(-0.5F, -8.0F, -1.5F, 1.0F, 2.0F, 2.0F)
                        .texOffs(52, 4).addBox(-0.5F, -5.0F, -4.5F, 1.0F, 1.0F, 2.0F)
                        .texOffs(58, 0).addBox(-1.0F, -4.0F, -3.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, HEAD_Y, HEAD_Z));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(36, 15).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 5.0F, 8.0F),
                PartPose.offset(-3.0F, WING_Y, WING_Z));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(36, 15).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 5.0F, 8.0F),
                PartPose.offset(3.0F, WING_Y, WING_Z));
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(54, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(54, 20).addBox(-1.0F, 3.0F, -1.5F, 2.0F, 1.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().mirror()
                .texOffs(54, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(54, 20).addBox(-1.0F, 3.0F, -1.5F, 2.0F, 1.0F, 2.0F);
        root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.5F, LEG_Y, LEG_Z));
        root.addOrReplaceChild("left_leg", mirroredLeg, PartPose.offset(1.5F, LEG_Y, LEG_Z));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(GuineaFowlEntity guinea, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    /** {@code ageInTicks} carries the wing flap, as for hens (see {@link GuineaFowlRenderer#getBob}). */
    @Override
    public void setupAnim(GuineaFowlEntity guinea, float limbSwing, float limbSwingAmount, float flap, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // Quick little steps, the body bobbing with them.
        float step = limbSwing * 0.9F;
        rightLeg.xRot = Mth.cos(step) * 1.2F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.2F * limbSwingAmount;
        body.y -= Math.abs(Mth.sin(step)) * 0.4F * limbSwingAmount;

        // Wings: folded, or flapping in the air.
        rightWing.zRot = flap;
        leftWing.zRot = -flap;

        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;

        // Roosting: sunk down on its tucked-in legs, head drawn into its shoulders.
        boolean roosting = guinea.isRoosting() && !guinea.isBaby();
        rightLeg.visible = !roosting;
        leftLeg.visible = !roosting;
        if (roosting) {
            body.y += ROOST_DROP;
            rightWing.y += ROOST_DROP;
            leftWing.y += ROOST_DROP;
            head.y += ROOST_DROP + 1.0F;
            head.z += 0.5F;
        }

        // The alarm: stretched up tall, wings half out, the head jerking about at whatever it's seen.
        float alarm = guinea.alarmAmount(partialTick);
        if (alarm > 0.0F) {
            float pose = Math.min(1.0F, alarm * 3.0F);
            head.y -= pose * 1.5F;
            head.xRot = Mth.lerp(pose, head.xRot, -0.35F);
            head.yRot += pose * 0.45F * Mth.sin(guinea.tickCount * 1.7F);
            rightWing.zRot = Math.max(rightWing.zRot, pose * 0.6F);
            leftWing.zRot = Math.min(leftWing.zRot, -pose * 0.6F);
            body.xRot = -pose * 0.15F;
        }
        // A peck: the head bobs down to the ground.
        float peck = guinea.peckAmount(partialTick);
        if (peck > 0.0F) {
            head.xRot = Mth.lerp(peck, head.xRot, 1.4F);
            head.z -= peck * 1.0F;
            head.y += peck * 1.0F;
        }
    }
}
