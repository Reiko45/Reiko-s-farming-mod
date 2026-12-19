package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.elk.MooseEntity;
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
 * A moose: a huge, dark deer on long pale legs, with high humped shoulders, a short thick neck, a long heavy head with a
 * drooping, overhanging nose, and a bell of skin hanging from the throat. A bull carries broad, flat palms spreading out
 * sideways from the crown, fringed with points. Texture 128x64.
 */
public class MooseModel extends HierarchicalModel<MooseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("moose"), "main");

    /** How far the neck leans forward from upright, in radians: a moose carries its head low, out in front. */
    private static final float NECK_TILT = 1.0F;
    /** How far the head hangs below level, in radians. */
    private static final float HEAD_DROOP = 0.4F;
    /** How far the back slopes down from the shoulders to the rump, in radians (negative: the front is higher). */
    private static final float BACK_SLOPE = -0.1F;
    /** How long its legs are, in pixels. */
    private static final float LEG = 15.0F;

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart bell;
    private final ModelPart velvet;
    private final ModelPart hard;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public MooseModel(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.bell = head.getChild("bell");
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
        // The barrel of the body, high at the shoulders and sloping down to the rump, and the hump rising over the shoulders
        // and tapering back into the line of the back.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -5.5F, -11.0F, 11.0F, 11.0F, 22.0F),
                PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, BACK_SLOPE, 0.0F, 0.0F));
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(66, 0).addBox(-4.5F, -4.0F, -0.5F, 9.0F, 5.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, -5.5F, -11.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-3.5F, -8.0F, -3.5F, 7.0F, 10.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -10.0F, NECK_TILT, 0.0F, 0.0F));
        // The head: the skull, and the long, heavy muzzle with its overhanging nose; the bell hangs from the throat.
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F)
                        .texOffs(52, 34).addBox(-2.5F, -2.0F, -11.0F, 5.0F, 6.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -7.5F, -0.5F, -NECK_TILT + HEAD_DROOP, 0.0F, 0.0F));
        head.addOrReplaceChild("bell", CubeListBuilder.create()
                        .texOffs(78, 34).addBox(-0.5F, 0.0F, -1.5F, 1.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, -2.5F, -0.2F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(86, 34).addBox(-4.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-2.5F, -2.5F, 1.5F, 0.0F, 0.0F, 0.25F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(86, 34).mirror().addBox(0.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(2.5F, -2.5F, 1.5F, 0.0F, 0.0F, -0.25F));
        palms(head.addOrReplaceChild("antlers_hard", CubeListBuilder.create(), PartPose.ZERO), 104, 14, false);
        palms(head.addOrReplaceChild("antlers_velvet", CubeListBuilder.create(), PartPose.ZERO), 104, 0, true);
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(96, 34).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 11.0F, 0.25F, 0.0F, 0.0F));
        // Long legs: a moose stands tall, the barrel well clear of the ground.
        CubeListBuilder leg = CubeListBuilder.create().texOffs(104, 34).addBox(-1.5F, 0.0F, -1.5F, 3.0F, LEG, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(104, 34).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, LEG, 3.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-3.25F, 24.0F - LEG, 8.0F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(3.25F, 24.0F - LEG, 8.0F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-3.25F, 24.0F - LEG, -8.0F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(3.25F, 24.0F - LEG, -8.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * A pair of moose antlers on {@code parent}, cut from the plain patch of antler (velvet or bone) at ({@code u}, {@code v}):
     * from each side of the crown a short beam reaches out sideways and opens into a broad flat palm, spread wide and laid back
     * like a cupped hand, fringed with points along its rim, with a small brow palm reaching forward. In velvet the palms are
     * smaller, rounded and pointless.
     */
    private static void palms(PartDefinition parent, int u, int v, boolean velvet) {
        float width = velvet ? 5.0F : 11.0F;
        float height = velvet ? 4.0F : 7.0F;
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            PartDefinition beam = parent.addOrReplaceChild(name + "_beam", CubeListBuilder.create()
                            .texOffs(u, v).addBox(side < 0 ? -3.0F : 0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 2.0F, -2.5F, 0.5F, 0.0F, 0.0F, -side * 0.2F));
            // The palm spreads outward from the end of the beam, laid well back and tipped up at its outer edge.
            PartDefinition palm = beam.addOrReplaceChild("palm", CubeListBuilder.create()
                            .texOffs(u, v + 2).addBox(side < 0 ? -width : 0.0F, -height, -0.5F, width, height, 1.0F),
                    PartPose.offsetAndRotation(side * 2.5F, 0.5F, 0.0F, -1.05F, side * 0.15F, -side * 0.3F));
            // A little brow palm reaching forward off the beam.
            beam.addOrReplaceChild("brow", CubeListBuilder.create()
                            .texOffs(u + 16, v).addBox(-0.5F, -0.5F, -3.0F, 1.0F, velvet ? 1.0F : 2.0F, 3.0F),
                    PartPose.offsetAndRotation(side * 2.0F, 0.0F, 0.0F, -0.3F, -side * 0.3F, 0.0F));
            if (velvet) {
                continue;
            }
            // Points along the rim of the palm (its top edge, laid back), and one off its outer end.
            for (int i = 0; i < 6; i++) {
                float x = side < 0 ? -1.0F - i * 2.0F : i * 2.0F;
                palm.addOrReplaceChild("point_" + i, CubeListBuilder.create()
                                .texOffs(u + 2 * i, v + 11).addBox(0.0F, -2.5F, -0.5F, 1.0F, 2.5F, 1.0F),
                        PartPose.offsetAndRotation(x, -height, 0.0F, 0.0F, 0.0F, side * (0.05F + 0.08F * i)));
            }
            palm.addOrReplaceChild("point_outer", CubeListBuilder.create()
                            .texOffs(u + 12, v + 11).addBox(side < 0 ? -2.0F : 0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F),
                    PartPose.offset(side < 0 ? -width : width, -2.0F, 0.0F));
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MooseEntity moose, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot = -NECK_TILT + HEAD_DROOP + headPitch * Mth.DEG_TO_RAD * 0.5F;
        float stride = limbSwing * 0.6F;
        float swing = 1.1F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        neck.xRot = NECK_TILT + Mth.sin(stride * 2.0F) * 0.04F * limbSwingAmount;
        // The bell sways as it walks; the ears flick now and then.
        bell.xRot = -0.2F + Mth.sin(stride * 2.0F) * 0.15F * limbSwingAmount;
        bell.zRot = Mth.sin(ageInTicks * 0.05F) * 0.06F;
        float twitch = Mth.sin(ageInTicks * 0.07F + moose.getId()) > 0.93F ? 0.4F : 0.0F;
        rightEar.zRot += twitch;
        leftEar.zRot -= twitch;
        tail.xRot = 0.25F + Math.max(0.0F, Mth.sin(ageInTicks * 0.1F)) * 0.2F;

        BigDeerEntity.Antlers antlers = young || !moose.isBull() ? BigDeerEntity.Antlers.NONE : moose.getAntlers();
        velvet.visible = antlers == BigDeerEntity.Antlers.VELVET;
        hard.visible = antlers == BigDeerEntity.Antlers.HARD;
        bell.visible = !young;

        // Charging, it drops its head and lays its ears back.
        if (moose.isAggressive()) {
            neck.xRot = NECK_TILT + 0.3F;
            head.xRot += 0.35F;
            rightEar.zRot = -0.3F;
            leftEar.zRot = 0.3F;
        }
        // A calf: a big head on long legs.
        if (young) {
            head.xScale = 1.35F;
            head.yScale = 1.35F;
            head.zScale = 1.35F;
        }
    }
}
