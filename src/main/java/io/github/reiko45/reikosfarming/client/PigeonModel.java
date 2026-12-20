package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pigeon.PigeonEntity;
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
 * A pigeon: a plump body with a full, rounded breast, a short neck that shines green and purple, a small round head with a
 * short dark beak, long wings folded over its back to the tail, a squared-off tail fan, and short pink legs.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z (the renderer draws it at 0.65 size). Walking, it bobs its
 * head back and forth with every step, as pigeons do. In the air its wings spread wide and beat, its legs are tucked back and
 * its tail fans out; pecking, its head dips to the ground.
 */
public class PigeonModel extends HierarchicalModel<PigeonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pigeon"), "main");

    private static final float BODY_Y = 19.0F;
    private static final float HEAD_Y = 17.0F;
    private static final float HEAD_Z = -3.0F;
    private static final float WING_Y = 16.8F;
    private static final float WING_Z = -3.0F;
    private static final float TAIL_Y = 17.5F;
    private static final float TAIL_Z = 3.0F;
    private static final float LEG_Y = 21.0F;
    private static final float LEG_Z = 0.5F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public PigeonModel(ModelPart root) {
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
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The body, and the full breast pushed out in front of it.
                        .texOffs(0, 0).addBox(-2.5F, -2.5F, -3.5F, 5.0F, 5.0F, 7.0F)
                        .texOffs(24, 0).addBox(-2.0F, -2.0F, -4.5F, 4.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The glossy neck, the round head, and the short beak.
                        .texOffs(34, 0).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 3.0F, 3.0F)
                        .texOffs(46, 0).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(58, 0).addBox(-0.5F, -2.8F, -4.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, HEAD_Y, HEAD_Z));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 13).addBox(-2.0F, -0.5F, 0.0F, 4.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, TAIL_Y, TAIL_Z, -0.12F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(24, 13).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 4.0F, 8.0F),
                PartPose.offset(-2.5F, WING_Y, WING_Z));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(24, 13).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 4.0F, 8.0F),
                PartPose.offset(2.5F, WING_Y, WING_Z));
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(44, 13).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(44, 17).addBox(-1.0F, 2.0F, -1.5F, 2.0F, 1.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().mirror()
                .texOffs(44, 13).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(44, 17).addBox(-1.0F, 2.0F, -1.5F, 2.0F, 1.0F, 2.0F);
        root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.2F, LEG_Y, LEG_Z));
        root.addOrReplaceChild("left_leg", mirroredLeg, PartPose.offset(1.2F, LEG_Y, LEG_Z));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(PigeonEntity pigeon, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(PigeonEntity pigeon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float air = Mth.lerp(partialTick, pigeon.oFlapSpeed, pigeon.flapSpeed);
        float beat = Mth.sin(Mth.lerp(partialTick, pigeon.oFlap, pigeon.flap));

        // Little steps, and the head thrust forward and drawn back with each one.
        float step = limbSwing * 1.1F;
        float walking = limbSwingAmount * (1.0F - air);
        rightLeg.xRot = Mth.cos(step) * 1.1F * walking;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.1F * walking;
        head.z += Mth.sin(step) * 1.2F * Math.min(1.0F, walking * 2.5F);

        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;

        // In the air: wings spread wide and beating, legs tucked back, tail fanned.
        float spread = air * (1.35F + 0.75F * beat);
        rightWing.zRot = spread;
        leftWing.zRot = -spread;
        rightWing.xRot = -air * 0.15F;
        leftWing.xRot = -air * 0.15F;
        rightWing.yScale = 1.0F + air * 0.6F;
        leftWing.yScale = 1.0F + air * 0.6F;
        rightLeg.xRot += air * 1.3F;
        leftLeg.xRot += air * 1.3F;
        rightLeg.visible = air < 0.6F;
        leftLeg.visible = air < 0.6F;
        tail.xRot += air * 0.2F;
        tail.xScale = 1.0F + air * 0.4F;

        // A peck: the head dips to the ground.
        float peck = pigeon.peckAmount(partialTick);
        if (peck > 0.0F) {
            head.xRot = Mth.lerp(peck, head.xRot, 1.3F);
            head.z -= peck * 1.2F;
            head.y += peck * 1.2F;
        }
    }
}
