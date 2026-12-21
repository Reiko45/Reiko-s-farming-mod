package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.ranch.MuleDeerEntity;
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
 * A mule deer: a stocky deer on slim legs, with a short neck, a blunt grey face, great broad ears held out to the sides, a white
 * rump and a thin white tail tipped black. A buck's antlers rise and spread from the crown, each beam forking in two and each
 * branch forking again. Texture 128x64.
 */
public class MuleDeerModel extends HierarchicalModel<MuleDeerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mule_deer"), "main");

    private static final float NECK_TILT = 0.55F;
    private static final float HEAD_DROOP = 0.2F;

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

    public MuleDeerModel(ModelPart root) {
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
                        .texOffs(0, 0).addBox(-4.0F, 5.0F, -8.0F, 8.0F, 8.0F, 16.0F),
                PartPose.ZERO);
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-2.5F, -9.0F, -2.5F, 5.0F, 10.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 7.0F, -6.5F, NECK_TILT, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(20, 24).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F)
                        .texOffs(40, 24).addBox(-1.5F, -1.0F, -7.5F, 3.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -9.0F, -0.5F, -NECK_TILT + HEAD_DROOP, 0.0F, 0.0F));
        // The great ears, broad and held out to either side.
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(56, 24).addBox(-4.0F, -1.5F, -0.5F, 4.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, -2.0F, 1.0F, 0.0F, 0.2F, 0.25F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(56, 24).mirror().addBox(0.0F, -1.5F, -0.5F, 4.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, -2.0F, 1.0F, 0.0F, -0.2F, -0.25F));
        antlers(head.addOrReplaceChild("antlers_hard", CubeListBuilder.create(), PartPose.ZERO), 96, 12, false);
        antlers(head.addOrReplaceChild("antlers_velvet", CubeListBuilder.create(), PartPose.ZERO), 96, 0, true);
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(66, 24).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 6.0F, 8.0F, 0.25F, 0.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 40).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.5F, 13.0F, 6.5F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.5F, 13.0F, 6.5F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.5F, 13.0F, -6.5F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.5F, 13.0F, -6.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * A pair of mule deer antlers on {@code parent}, cut from the plain patch at ({@code u}, {@code v}): each beam rises up and
     * out from the crown, a short brow tine at its base, then forks; each branch forks again near its tip. Velvet antlers fork
     * only once, and are thicker.
     */
    private static void antlers(PartDefinition parent, int u, int v, boolean velvet) {
        float thick = velvet ? 1.4F : 1.0F;
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            PartDefinition beam = parent.addOrReplaceChild(name + "_beam", CubeListBuilder.create()
                            .texOffs(u, v).addBox(-0.5F, -4.0F, -0.5F, thick, 4.0F, thick),
                    PartPose.offsetAndRotation(side * 1.3F, -2.3F, 0.5F, -0.45F, 0.0F, side * 0.55F));
            beam.addOrReplaceChild("brow", CubeListBuilder.create()
                            .texOffs(u + 4, v).addBox(-0.5F, -1.5F, -0.5F, 1.0F, 1.5F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -0.8F, 0.0F, 1.0F, 0.0F, 0.0F));
            // The fork: one branch forward and up, one back and out.
            float[][] branches = {{0.55F, -0.15F}, {-0.45F, 0.35F}};
            for (int i = 0; i < branches.length; i++) {
                float length = velvet ? 3.0F : 5.0F;
                PartDefinition branch = beam.addOrReplaceChild("branch_" + i, CubeListBuilder.create()
                                .texOffs(u + 8 + 4 * i, v).addBox(-0.5F, -length, -0.5F, thick, length, thick),
                        PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, branches[i][0], 0.0F, side * branches[i][1]));
                if (!velvet) {
                    for (int j = 0; j < 2; j++) {
                        branch.addOrReplaceChild("tine_" + j, CubeListBuilder.create()
                                        .texOffs(u + 16 + 4 * (i * 2 + j), v).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                                PartPose.offsetAndRotation(0.0F, -length + 0.5F, 0.0F, j == 0 ? 0.45F : -0.4F, 0.0F, side * (j == 0 ? -0.2F : 0.25F)));
                    }
                }
            }
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MuleDeerEntity deer, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot = -NECK_TILT + HEAD_DROOP + headPitch * Mth.DEG_TO_RAD * 0.6F;
        float stride = limbSwing * 0.6662F;
        float swing = 1.3F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        neck.xRot = NECK_TILT + Mth.sin(stride * 2.0F) * 0.05F * limbSwingAmount;
        // The big ears swivel now and then; the tail flicks.
        float twitch = Mth.sin(ageInTicks * 0.07F + deer.getId()) > 0.9F ? 0.45F : 0.0F;
        rightEar.yRot += twitch;
        leftEar.yRot -= twitch;
        tail.xRot = 0.25F + Math.max(0.0F, Mth.sin(ageInTicks * 0.1F)) * 0.25F;

        BigDeerEntity.Antlers antlers = young || !deer.isBull() ? BigDeerEntity.Antlers.NONE : deer.getAntlers();
        velvet.visible = antlers == BigDeerEntity.Antlers.VELVET;
        hard.visible = antlers == BigDeerEntity.Antlers.HARD;

        // Stotting or leaping a fence: all four legs gathered under it, neck up and tail raised.
        if (deer.isLeaping() || deer.isStotting() && !deer.onGround()) {
            rightFrontLeg.xRot = -0.5F;
            leftFrontLeg.xRot = -0.5F;
            rightHindLeg.xRot = 0.5F;
            leftHindLeg.xRot = 0.5F;
            neck.xRot = NECK_TILT - 0.15F;
            tail.xRot = 0.9F;
        }
        if (young) {
            head.xScale = 1.4F;
            head.yScale = 1.4F;
            head.zScale = 1.4F;
        }
    }
}
