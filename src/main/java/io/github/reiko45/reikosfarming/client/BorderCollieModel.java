package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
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
 * A Border Collie: a sleek, leggy sheepdog, slimmer than the Farm Dog, with a narrow head and a long fine muzzle, ears that
 * stand up and fold over at the tips, a white collar of thicker fur round its neck (where its own collar sits), and a long
 * tail carried low that sweeps up at the end.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Driving a flock it creeps along in a crouch, shoulders
 * low and head level with its back, staring them down ("the eye"); told to stay it sits up on its haunches.
 */
public class BorderCollieModel extends HierarchicalModel<FarmDogEntity> implements MouthItemLayer.Mouth<FarmDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("border_collie"), "main");

    private static final float BODY_Y = 14.0F;
    private static final float LEG_Y = 16.0F;
    private static final float HEAD_Y = 11.0F;
    private static final float HEAD_Z = -7.0F;
    private static final float TAIL_Y = 12.5F;
    private static final float TAIL_Z = 5.5F;
    private static final float FRONT_LEG_Z = -4.0F;
    private static final float HIND_LEG_Z = 4.0F;
    private static final float LEG_X = 1.5F;
    private static final float TAIL_DROOP = 0.35F;
    private static final float TAIL_SWEEP = 0.9F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart tail;
    private final ModelPart tailTip;

    public BorderCollieModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.tail = root.getChild("tail");
        this.tailTip = tail.getChild("tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The skull, and the long, fine muzzle under the eyes.
                        .texOffs(0, 0).addBox(-2.5F, -3.0F, -4.0F, 5.0F, 5.0F, 4.0F)
                        .texOffs(18, 0).addBox(-1.5F, 0.0F, -7.0F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, HEAD_Y, HEAD_Z));
        // Ears that stand up and fold over forward at the tips.
        PartDefinition rightEar = head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-1.6F, -3.0F, -1.5F, -0.1F, 0.0F, -0.3F));
        rightEar.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(36, 3).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 1.25F, 0.0F, 0.0F));
        PartDefinition leftEar = head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(36, 0).mirror().addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(1.6F, -3.0F, -1.5F, -0.1F, 0.0F, 0.3F));
        leftEar.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(36, 3).mirror().addBox(-1.0F, -1.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 1.25F, 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The body, and the thicker fur round the neck and chest.
                        .texOffs(0, 10).addBox(-2.5F, -2.5F, -5.5F, 5.0F, 5.0F, 11.0F)
                        .texOffs(32, 10).addBox(-3.0F, -3.0F, -7.0F, 6.0F, 6.0F, 3.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(0, 27).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F);
        CubeListBuilder mirroredFrontLeg = CubeListBuilder.create().texOffs(0, 27).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F);
        CubeListBuilder hindLeg = CubeListBuilder.create().texOffs(8, 27).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F);
        CubeListBuilder mirroredHindLeg = CubeListBuilder.create().texOffs(8, 27).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F);
        root.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-LEG_X, LEG_Y, FRONT_LEG_Z));
        root.addOrReplaceChild("left_front_leg", mirroredFrontLeg, PartPose.offset(LEG_X, LEG_Y, FRONT_LEG_Z));
        root.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-LEG_X, LEG_Y, HIND_LEG_Z));
        root.addOrReplaceChild("left_hind_leg", mirroredHindLeg, PartPose.offset(LEG_X, LEG_Y, HIND_LEG_Z));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(16, 27).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, TAIL_Y, TAIL_Z, TAIL_DROOP, 0.0F, 0.0F));
        tail.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(24, 27).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, TAIL_SWEEP, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void translateToMouth(FarmDogEntity dog, PoseStack pose) {
        head.translateAndRotate(pose);
        pose.translate(0.0F, 1.6F / 16.0F, -6.2F / 16.0F);
    }

    @Override
    public void setupAnim(FarmDogEntity dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float scale = young ? 1.3F : 1.0F; // puppies have big heads
        head.xScale = scale;
        head.yScale = scale;
        head.zScale = scale;

        boolean working = dog.isOnTheJob();
        boolean herding = dog.getAction() == FarmDogEntity.ACTION_HERDING;
        boolean sniffing = dog.getAction() == FarmDogEntity.ACTION_SNIFFING;
        float partialTick = ageInTicks - dog.tickCount;

        if (dog.isInSittingPose()) {
            // Up on its haunches: the body tips up at the front, the front legs stand straight under the chest, the hind legs
            // slant forward from the haunches to the ground, and the tail lies out behind.
            body.y = 18.1F;
            body.z = 1.5F;
            body.xRot = -0.9F;
            head.y = 10.75F;
            head.z = -0.5F;
            rightFrontLeg.z = -3.6F;
            leftFrontLeg.z = -3.6F;
            rightHindLeg.x = -2.4F;
            leftHindLeg.x = 2.4F;
            for (ModelPart hind : new ModelPart[] {rightHindLeg, leftHindLeg}) {
                hind.y = 19.7F;
                hind.z = 3.0F;
                hind.xRot = -1.0F;
            }
            tail.y = 21.5F;
            tail.z = 6.0F;
            tail.xRot = 1.45F;
            tailTip.xRot = -0.2F;
        } else if (herding) {
            // The eye: it creeps after the flock with its shoulders lower than its hips, its front legs bent forward and its
            // hind legs back, its head down level with its back, and its tail low and still.
            float stride = Mth.cos(limbSwing * 0.6662F) * 0.8F * limbSwingAmount;
            body.y += 1.5F;
            body.xRot = 0.1F;
            head.y += 3.6F;
            head.z -= 0.6F;
            rightFrontLeg.y = 18.15F;
            leftFrontLeg.y = 18.15F;
            rightFrontLeg.xRot = -0.75F + stride;
            leftFrontLeg.xRot = -0.75F - stride;
            rightHindLeg.y = 16.8F;
            leftHindLeg.y = 16.8F;
            rightHindLeg.xRot = 0.45F - stride;
            leftHindLeg.xRot = 0.45F + stride;
            tail.y += 1.0F;
            tail.xRot = 0.2F;
            tailTip.xRot = 0.3F;
        } else {
            // A trot: each front leg steps with the hind leg on the other side.
            float stride = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
            rightFrontLeg.xRot = stride;
            leftHindLeg.xRot = stride;
            leftFrontLeg.xRot = -stride;
            rightHindLeg.xRot = -stride;
            tail.xRot = working ? 1.0F : TAIL_DROOP + limbSwingAmount * 0.5F;
        }

        // Tail: a lazy wag when it's tame, a quick one on the job; held still while it eyes a flock.
        if (dog.isTame() && !herding) {
            float wagSpeed = working ? 0.9F : 0.35F;
            float wag = working ? 0.5F : 0.25F;
            tail.yRot = Mth.sin(ageInTicks * wagSpeed) * wag;
        }

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD + (herding ? 0.1F : 0.0F);
        if (sniffing) {
            // Nose to the ground, twitching.
            head.y += 3.0F;
            head.xRot = 0.95F + Mth.sin(ageInTicks * 1.3F) * 0.05F;
            head.yRot += Mth.sin(ageInTicks * 0.4F) * 0.2F;
        }
        float bark = dog.getBarkAnimation(partialTick);
        if (bark > 0.0F) {
            head.xRot -= 0.4F * Mth.sin(bark * Mth.PI);
        }
    }
}
