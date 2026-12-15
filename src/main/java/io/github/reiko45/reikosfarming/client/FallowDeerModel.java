package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deer.FallowDeerEntity;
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
 * A fallow deer: a slim body on four long legs, a neck held up and forward, a narrow head with a muzzle and big ears, a long
 * tail, and for a buck his antlers: a beam up from each side of the head with a brow tine forward and a broad flat palm at the
 * top, swept back and out. In velvet they're smaller and soft brown.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It walks with a quadruped's gait, flicks its tail as it
 * goes, and in the air, over a fence, it stretches out: front legs tucked forward and hind legs kicked back. Fawns are the same
 * model drawn small, with a bigger head.
 */
public class FallowDeerModel extends HierarchicalModel<FallowDeerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("fallow_deer"), "main");

    private static final float NECK_LEAN = 0.55F;

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart antlers;
    private final ModelPart velvet;
    private final ModelPart tail;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public FallowDeerModel(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.antlers = head.getChild("antlers");
        this.velvet = head.getChild("velvet");
        this.tail = root.getChild("tail");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    /** Texture 64x64. */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-3.5F, -4.0F, -7.5F, 7.0F, 7.0F, 15.0F),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 8.0F, -6.0F, NECK_LEAN, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(14, 0).addBox(-2.0F, -3.0F, -2.5F, 4.0F, 4.0F, 5.0F)
                        .texOffs(14, 10).addBox(-1.5F, -1.5F, -5.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, -NECK_LEAN, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(28, 10).addBox(-3.0F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-1.5F, -2.5F, 1.0F, 0.0F, 0.0F, 0.35F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(28, 10).mirror().addBox(0.0F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(1.5F, -2.5F, 1.0F, 0.0F, 0.0F, -0.35F));
        // Hard antlers: a beam, a brow tine forward, and the broad palm swept back at the top.
        PartDefinition antlers = head.addOrReplaceChild("antlers", CubeListBuilder.create(), PartPose.offset(0.0F, -3.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            antlers.addOrReplaceChild(side < 0 ? "right" : "left", CubeListBuilder.create().mirror(side > 0)
                            .texOffs(36, 0).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                            .texOffs(36, 7).addBox(-0.5F, -2.0F, -2.5F, 1.0F, 1.0F, 2.0F)
                            .texOffs(36, 14).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 4.0F, 5.0F),
                    PartPose.offsetAndRotation(side * 1.2F, 0.0F, 0.5F, -0.3F, 0.0F, side * 0.5F));
        }
        // Antlers in velvet: shorter, with a small palm just starting.
        PartDefinition velvet = head.addOrReplaceChild("velvet", CubeListBuilder.create(), PartPose.offset(0.0F, -3.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            velvet.addOrReplaceChild(side < 0 ? "right" : "left", CubeListBuilder.create().mirror(side > 0)
                            .texOffs(0, 20).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                            .texOffs(6, 20).addBox(-0.5F, -2.0F, -2.5F, 1.0F, 1.0F, 2.0F)
                            .texOffs(14, 20).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 3.0F, 3.0F),
                    PartPose.offsetAndRotation(side * 1.2F, 0.0F, 0.5F, -0.3F, 0.0F, side * 0.5F));
        }
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 7.0F, 7.5F, 0.2F, 0.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(48, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(48, 0).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F);
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.0F, 13.0F, -5.5F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.0F, 13.0F, -5.5F));
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.0F, 13.0F, 5.5F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.0F, 13.0F, 5.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(FallowDeerEntity deer, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean adultBuck = deer.isBuck() && !young;
        antlers.visible = adultBuck && deer.getAntlers() == FallowDeerEntity.Antlers.HARD;
        velvet.visible = adultBuck && deer.getAntlers() == FallowDeerEntity.Antlers.VELVET;

        float step = limbSwing * 0.6662F;
        float swing = Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(step) * 1.2F * swing;
        leftHindLeg.xRot = Mth.cos(step + Mth.PI) * 1.2F * swing;
        rightFrontLeg.xRot = Mth.cos(step + Mth.PI) * 1.2F * swing;
        leftFrontLeg.xRot = Mth.cos(step) * 1.2F * swing;

        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot = -NECK_LEAN + headPitch * Mth.DEG_TO_RAD;
        // The ears turn now and then, and the tail flicks as it walks.
        float twitch = Mth.sin(ageInTicks * 0.09F + deer.getId()) > 0.92F ? 0.35F : 0.0F;
        rightEar.zRot += twitch;
        leftEar.zRot -= twitch;
        tail.xRot = 0.2F + swing * 0.5F + Mth.sin(ageInTicks * 0.6F) * 0.15F * swing;

        // In the air, over a fence: stretched out, front legs tucked forward and hind legs kicked back.
        if (deer.isLeaping()) {
            rightFrontLeg.xRot = -1.2F;
            leftFrontLeg.xRot = -1.1F;
            rightHindLeg.xRot = 1.0F;
            leftHindLeg.xRot = 0.9F;
            neck.xRot = NECK_LEAN + 0.2F;
        }

        // A fawn: a big head.
        if (young) {
            head.xScale = 1.35F;
            head.yScale = 1.35F;
            head.zScale = 1.35F;
        }
    }
}
