package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.elk.ElkEntity;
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
 * An elk: a big, long-legged deer with a deep chest, a long neck with a shaggy mane hanging from the throat, a pale rump and a
 * short tail. A bull carries tall antlers: a long beam sweeping up and back from each side of the crown, with tines reaching
 * forward off its front, the brow tines low over the face. Texture 128x64.
 */
public class ElkModel extends HierarchicalModel<ElkEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("elk"), "main");

    /** How far the neck leans forward from upright, in radians. */
    private static final float NECK_TILT = 0.65F;
    /** How far the head hangs below level, in radians, before it looks anywhere. */
    private static final float HEAD_DROOP = 0.25F;

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart velvet;
    private final ModelPart hard;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public ElkModel(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.velvet = head.getChild("antlers_velvet");
        this.hard = head.getChild("antlers_hard");
        this.tail = root.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, 2.0F, -10.0F, 10.0F, 10.0F, 20.0F),
                PartPose.ZERO);
        // The neck rises from the top of the chest and leans forward; the dark, shaggy mane hangs from the throat in front of it.
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 30).addBox(-3.0F, -11.0F, -3.0F, 6.0F, 12.0F, 6.0F)
                        .texOffs(24, 30).addBox(-2.5F, -9.0F, -5.0F, 5.0F, 10.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 5.0F, -8.5F, NECK_TILT, 0.0F, 0.0F));
        // The head, level again at the top of the neck: the skull and the long muzzle.
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(40, 30).addBox(-2.5F, -3.0F, -3.0F, 5.0F, 5.0F, 6.0F)
                        .texOffs(64, 30).addBox(-2.0F, -1.5F, -9.0F, 4.0F, 4.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -10.5F, -0.5F, -NECK_TILT + HEAD_DROOP, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(86, 30).addBox(-3.0F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, -2.5F, 1.5F, 0.0F, 0.0F, 0.3F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(86, 30).mirror().addBox(0.0F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, -2.5F, 1.5F, 0.0F, 0.0F, -0.3F));
        antlers(head.addOrReplaceChild("antlers_hard", CubeListBuilder.create(), PartPose.ZERO), 100, 12, 13, false);
        antlers(head.addOrReplaceChild("antlers_velvet", CubeListBuilder.create(), PartPose.ZERO), 100, 0, 8, true);
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(96, 30).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 10.0F, 0.3F, 0.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 48).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 48).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-3.0F, 12.0F, 7.5F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(3.0F, 12.0F, 7.5F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-3.0F, 12.0F, -7.5F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(3.0F, 12.0F, -7.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * A pair of elk antlers on {@code parent}, every piece cut from the plain patch of antler (velvet or bone) at ({@code u},
     * {@code v}). Each beam, {@code length} long, rises up and back from the crown and spreads out, its tip curving in; tines
     * reach forward off its front, the lowest (the brow tine) almost level over the face. Velvet antlers are shorter, with
     * fewer tines, and thicker at the tips.
     */
    private static void antlers(PartDefinition parent, int u, int v, int length, boolean velvet) {
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            PartDefinition beam = parent.addOrReplaceChild(name + "_beam", CubeListBuilder.create()
                            .texOffs(u, v).addBox(-0.5F, -length, -0.5F, 1.0F, length, 1.0F),
                    PartPose.offsetAndRotation(side * 1.5F, -2.5F, 0.5F, -0.85F, 0.0F, side * 0.4F));
            // The tip curves up and in.
            beam.addOrReplaceChild("tip", CubeListBuilder.create()
                            .texOffs(u + 4, v).addBox(-0.5F, velvet ? -3.0F : -4.0F, -0.5F, velvet ? 1.5F : 1.0F, velvet ? 3.0F : 4.0F,
                                    velvet ? 1.5F : 1.0F),
                    PartPose.offsetAndRotation(0.0F, -length + 0.5F, 0.0F, 0.5F, 0.0F, -side * 0.45F));
            // The tines along its front, each pointing forward and up; the brow tine low and long, nearly level.
            float[][] tines = velvet
                    ? new float[][] {{1.5F, 3.0F, 2.1F}, {5.0F, 2.0F, 1.6F}}
                    : new float[][] {{1.5F, 5.0F, 2.2F}, {3.0F, 4.0F, 2.0F}, {6.5F, 4.0F, 1.7F}, {9.5F, 5.0F, 1.5F}, {11.5F, 3.0F, 1.3F}};
            for (int i = 0; i < tines.length; i++) {
                float at = tines[i][0];
                float tineLength = tines[i][1];
                beam.addOrReplaceChild("tine_" + i, CubeListBuilder.create()
                                .texOffs(u + 8 + 4 * i, v).addBox(-0.5F, -tineLength, -0.5F, 1.0F, tineLength, 1.0F),
                        PartPose.offsetAndRotation(0.0F, -at, 0.0F, tines[i][2], 0.0F, side * 0.1F));
            }
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ElkEntity elk, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot = -NECK_TILT + HEAD_DROOP + headPitch * Mth.DEG_TO_RAD * 0.6F;
        float stride = limbSwing * 0.6662F;
        float swing = 1.2F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        neck.xRot = NECK_TILT + Mth.sin(stride * 2.0F) * 0.05F * limbSwingAmount;
        // The ears turn now and then; the tail flicks.
        float twitch = Mth.sin(ageInTicks * 0.08F + elk.getId()) > 0.93F ? 0.4F : 0.0F;
        rightEar.zRot += twitch;
        leftEar.zRot -= twitch;
        tail.xRot = 0.3F + Math.max(0.0F, Mth.sin(ageInTicks * 0.11F)) * 0.3F;

        BigDeerEntity.Antlers antlers = young || !elk.isBull() ? BigDeerEntity.Antlers.NONE : elk.getAntlers();
        velvet.visible = antlers == BigDeerEntity.Antlers.VELVET;
        hard.visible = antlers == BigDeerEntity.Antlers.HARD;

        // In the air, over a fence: stretched out, front legs tucked forward and hind legs kicked back.
        if (elk.isLeaping()) {
            rightFrontLeg.xRot = -1.2F;
            leftFrontLeg.xRot = -1.1F;
            rightHindLeg.xRot = 1.0F;
            leftHindLeg.xRot = 0.9F;
            neck.xRot = NECK_TILT + 0.25F;
        }
        // A calf: a big head on a short neck.
        if (young) {
            head.xScale = 1.4F;
            head.yScale = 1.4F;
            head.zScale = 1.4F;
        }
    }
}
