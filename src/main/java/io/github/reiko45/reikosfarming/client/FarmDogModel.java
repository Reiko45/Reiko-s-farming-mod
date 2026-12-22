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
 * A Farm Dog: a long-coated sheepdog with a thick ruff of fur round its neck and chest (where its collar sits), a
 * narrow muzzle, ears that stand up and tip forward, and a low, bushy tail it carries high when it's working.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It stands about 16 pixels tall to the tops of its
 * ears, and sits back on its haunches when told to stay.
 */
public class FarmDogModel extends HierarchicalModel<FarmDogEntity> implements MouthItemLayer.Mouth<FarmDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("farm_dog"), "main");

    private static final float BODY_Y = 15.0F;
    private static final float LEG_Y = 18.0F;
    private static final float HEAD_Y = 12.0F;
    private static final float HEAD_Z = -6.5F;
    private static final float TAIL_Y = 13.0F;
    private static final float TAIL_Z = 5.5F;
    private static final float FRONT_LEG_Z = -4.0F;
    private static final float HIND_LEG_Z = 4.0F;
    private static final float LEG_X = 1.6F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart tail;

    public FarmDogModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.tail = root.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The skull, and the muzzle under the eyes.
                        .texOffs(0, 0).addBox(-3.0F, -3.5F, -5.0F, 6.0F, 6.0F, 5.0F)
                        .texOffs(22, 0).addBox(-1.5F, -0.5F, -8.0F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, HEAD_Y, HEAD_Z));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(22, 6).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(-2.0F, -3.5F, -2.0F, -0.45F, 0.0F, -0.25F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(22, 6).mirror().addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(2.0F, -3.5F, -2.0F, -0.45F, 0.0F, 0.25F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The body, and the ruff of long fur round the neck and chest.
                        .texOffs(0, 11).addBox(-3.0F, -3.0F, -5.5F, 6.0F, 6.0F, 11.0F)
                        .texOffs(34, 11).addBox(-3.5F, -3.5F, -7.0F, 7.0F, 7.0F, 4.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(34, 22).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(34, 22).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F);
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-LEG_X, LEG_Y, FRONT_LEG_Z));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(LEG_X, LEG_Y, FRONT_LEG_Z));
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-LEG_X, LEG_Y, HIND_LEG_Z));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(LEG_X, LEG_Y, HIND_LEG_Z));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(42, 22).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, TAIL_Y, TAIL_Z, 0.45F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void translateToMouth(FarmDogEntity dog, PoseStack pose) {
        head.translateAndRotate(pose);
        pose.translate(0.0F, 2.0F / 16.0F, -7.0F / 16.0F);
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
        boolean sniffing = dog.getAction() == FarmDogEntity.ACTION_SNIFFING;
        float partialTick = ageInTicks - dog.tickCount;

        if (dog.isInSittingPose()) {
            // Back on its haunches: the body tips up at the front, the hind legs fold forward at its sides, the front legs
            // stand straight under the chest, and the tail lies on the ground behind.
            body.y = 18.4F;
            body.z = 1.6F;
            body.xRot = -0.85F;
            head.y = 11.3F;
            head.z = -1.2F;
            rightFrontLeg.y = 18.0F;
            leftFrontLeg.y = 18.0F;
            rightFrontLeg.z = -3.3F;
            leftFrontLeg.z = -3.3F;
            rightHindLeg.x = -2.6F;
            leftHindLeg.x = 2.6F;
            for (ModelPart hind : new ModelPart[] {rightHindLeg, leftHindLeg}) {
                hind.y = 22.0F;
                hind.z = 2.0F;
                hind.xRot = -1.5F;
            }
            tail.y = 21.2F;
            tail.z = 6.7F;
            tail.xRot = 1.35F;
        } else {
            // A trot: each front leg steps with the hind leg on the other side.
            float stride = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
            rightFrontLeg.xRot = stride;
            leftHindLeg.xRot = stride;
            leftFrontLeg.xRot = -stride;
            rightHindLeg.xRot = -stride;
            tail.xRot = working ? 1.15F : 0.45F + limbSwingAmount * 0.4F;
        }

        // Tail: a lazy wag when it's tame, a quick one on the job.
        if (dog.isTame()) {
            float wagSpeed = working ? 0.9F : 0.35F;
            float wag = working ? 0.5F : 0.25F;
            tail.yRot = Mth.sin(ageInTicks * wagSpeed) * wag;
        }

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (sniffing) {
            // Nose to the ground, twitching.
            head.y += 2.0F;
            head.xRot = 0.95F + Mth.sin(ageInTicks * 1.3F) * 0.05F;
            head.yRot += Mth.sin(ageInTicks * 0.4F) * 0.2F;
        }
        float bark = dog.getBarkAnimation(partialTick);
        if (bark > 0.0F) {
            head.xRot -= 0.4F * Mth.sin(bark * Mth.PI);
        }
    }
}
