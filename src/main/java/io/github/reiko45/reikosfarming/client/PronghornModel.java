package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.ranch.PronghornEntity;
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
 * A pronghorn: slight and long-legged, with a slim neck, a narrow head with big dark eyes, pointed ears, and the white rump
 * patch whose hair stands up (flares) when it's alarmed. A buck carries short black horns, curved in at the tips, each with one
 * prong forward; a new sheath grows short and pale. Texture 128x64.
 */
public class PronghornModel extends HierarchicalModel<PronghornEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pronghorn"), "main");

    private static final float NECK_TILT = 0.45F;
    private static final float HEAD_DROOP = 0.25F;
    /** How much bigger the rump patch shows when its hair stands up. */
    private static final float FLARE = 1.35F;

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart velvet;
    private final ModelPart hard;
    private final ModelPart rump;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public PronghornModel(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.velvet = head.getChild("horns_new");
        this.hard = head.getChild("horns");
        this.rump = root.getChild("rump");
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
                        .texOffs(0, 0).addBox(-3.5F, 5.0F, -7.0F, 7.0F, 7.0F, 14.0F),
                PartPose.ZERO);
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-2.0F, -8.0F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 7.0F, -5.5F, NECK_TILT, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(16, 21).addBox(-2.0F, -2.0F, -2.5F, 4.0F, 4.0F, 5.0F)
                        .texOffs(34, 21).addBox(-1.5F, -1.0F, -6.5F, 3.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -8.0F, -0.5F, -NECK_TILT + HEAD_DROOP, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(48, 21).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.6F, -1.5F, 1.5F, -0.2F, 0.0F, -0.5F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(48, 21).mirror().addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.6F, -1.5F, 1.5F, -0.2F, 0.0F, 0.5F));
        PartDefinition horns = head.addOrReplaceChild("horns", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition newHorns = head.addOrReplaceChild("horns_new", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            PartDefinition horn = horns.addOrReplaceChild(name + "_horn", CubeListBuilder.create()
                            .texOffs(100, 12).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 1.1F, -1.8F, -0.5F, -0.15F, 0.0F, side * 0.12F));
            horn.addOrReplaceChild("tip", CubeListBuilder.create()
                            .texOffs(104, 12).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, -0.9F, 0.0F, -side * 0.5F));
            horn.addOrReplaceChild("prong", CubeListBuilder.create()
                            .texOffs(108, 12).addBox(-0.5F, -1.5F, -0.5F, 1.0F, 1.5F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -2.8F, 0.0F, 1.1F, 0.0F, 0.0F));
            newHorns.addOrReplaceChild(name + "_horn", CubeListBuilder.create()
                            .texOffs(100, 0).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 2.5F, 1.0F),
                    PartPose.offsetAndRotation(side * 1.1F, -1.8F, -0.5F, -0.1F, 0.0F, side * 0.12F));
        }
        // The white rump patch over the hindquarters, and the short tail in it.
        root.addOrReplaceChild("rump", CubeListBuilder.create()
                        .texOffs(60, 21).addBox(-3.0F, -2.5F, 0.0F, 6.0F, 5.0F, 1.0F),
                PartPose.offset(0.0F, 8.0F, 6.6F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(56, 21).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 5.5F, 7.5F, 0.3F, 0.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 36).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 36).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.0F, 12.0F, 5.5F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.0F, 12.0F, 5.5F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.0F, 12.0F, -5.5F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.0F, 12.0F, -5.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PronghornEntity pronghorn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot = -NECK_TILT + HEAD_DROOP + headPitch * Mth.DEG_TO_RAD * 0.6F;
        float stride = limbSwing * 0.6662F;
        float swing = 1.4F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        neck.xRot = NECK_TILT + Mth.sin(stride * 2.0F) * 0.05F * limbSwingAmount;
        float twitch = Mth.sin(ageInTicks * 0.09F + pronghorn.getId()) > 0.92F ? 0.35F : 0.0F;
        rightEar.zRot -= twitch;
        leftEar.zRot += twitch;

        BigDeerEntity.Antlers horns = young || !pronghorn.isBull() ? BigDeerEntity.Antlers.NONE : pronghorn.getAntlers();
        velvet.visible = horns == BigDeerEntity.Antlers.VELVET;
        hard.visible = horns == BigDeerEntity.Antlers.HARD;

        // Alarmed: the rump hair stands up in a great white rosette, the tail lifts, and the head comes up.
        if (pronghorn.isFlaring()) {
            rump.xScale = FLARE;
            rump.yScale = FLARE;
            rump.z += 0.4F;
            tail.xRot = 1.2F;
            neck.xRot = NECK_TILT - 0.3F;
        }
        if (young) {
            head.xScale = 1.35F;
            head.yScale = 1.35F;
            head.zScale = 1.35F;
        }
    }
}
