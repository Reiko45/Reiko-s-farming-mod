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
 * A Corgi: long and low on short legs, with a fox-like head, big pointed ears that stand straight up, a deep chest with a
 * white bib (where its collar sits), fluffy pale trousers and a short tufted tail.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Its short legs patter quickly; it darts its head in to
 * nip at the heels of cattle it drives; and told to stay it lies flat on its belly with its back legs stretched out behind
 * (the "sploot").
 */
public class CorgiModel extends HierarchicalModel<FarmDogEntity> implements MouthItemLayer.Mouth<FarmDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("corgi"), "main");

    private static final float BODY_Y = 18.5F;
    private static final float LEG_Y = 21.0F;
    private static final float HEAD_Y = 15.0F;
    private static final float HEAD_Z = -7.0F;
    private static final float FRONT_LEG_Z = -4.0F;
    private static final float HIND_LEG_Z = 4.0F;
    private static final float LEG_X = 2.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart tail;

    public CorgiModel(ModelPart root) {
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
                        // The broad skull, and the short, pointed muzzle.
                        .texOffs(0, 0).addBox(-3.0F, -2.5F, -5.0F, 6.0F, 5.0F, 5.0F)
                        .texOffs(22, 0).addBox(-1.5F, 0.5F, -8.0F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, HEAD_Y, HEAD_Z));
        // Big ears standing straight up, narrowing in steps to a point, set wide and tipped a little out.
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 2.0F, 1.0F)
                        .texOffs(42, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F)
                        .texOffs(34, 3).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-1.7F, -2.5F, -1.5F, -0.1F, 0.0F, -0.35F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(34, 0).mirror().addBox(-1.5F, -2.0F, -0.5F, 3.0F, 2.0F, 1.0F)
                        .texOffs(42, 0).mirror().addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F)
                        .texOffs(34, 3).mirror().addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(1.7F, -2.5F, -1.5F, -0.1F, 0.0F, 0.35F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The long body, and the deep chest.
                        .texOffs(0, 10).addBox(-3.0F, -2.5F, -6.0F, 6.0F, 5.0F, 12.0F)
                        .texOffs(36, 10).addBox(-3.5F, -3.5F, -7.5F, 7.0F, 6.0F, 3.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(0, 28).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        CubeListBuilder mirroredFrontLeg = CubeListBuilder.create().texOffs(0, 28).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        CubeListBuilder hindLeg = CubeListBuilder.create().texOffs(8, 28).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        CubeListBuilder mirroredHindLeg = CubeListBuilder.create().texOffs(8, 28).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        root.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-LEG_X, LEG_Y, FRONT_LEG_Z));
        root.addOrReplaceChild("left_front_leg", mirroredFrontLeg, PartPose.offset(LEG_X, LEG_Y, FRONT_LEG_Z));
        root.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-LEG_X, LEG_Y, HIND_LEG_Z));
        root.addOrReplaceChild("left_hind_leg", mirroredHindLeg, PartPose.offset(LEG_X, LEG_Y, HIND_LEG_Z));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(36, 19).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 16.5F, 6.0F, -0.3F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void translateToMouth(FarmDogEntity dog, PoseStack pose) {
        head.translateAndRotate(pose);
        pose.translate(0.0F, 2.0F / 16.0F, -7.2F / 16.0F);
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
            // The sploot: flat on its belly, front legs out in front, hind legs stretched out straight behind, head up.
            body.y = 21.5F;
            head.y = 18.0F;
            for (ModelPart front : new ModelPart[] {rightFrontLeg, leftFrontLeg}) {
                front.y = 23.0F;
                front.z = -5.0F;
                front.xRot = -Mth.HALF_PI;
            }
            for (ModelPart hind : new ModelPart[] {rightHindLeg, leftHindLeg}) {
                hind.y = 23.0F;
                hind.z = 5.0F;
                hind.xRot = Mth.HALF_PI;
            }
            tail.y = 19.5F;
        } else {
            // Short legs patter: quicker, shorter steps than a Farm Dog's.
            float stride = Mth.cos(limbSwing * 0.9F) * 1.2F * limbSwingAmount;
            rightFrontLeg.xRot = stride;
            leftHindLeg.xRot = stride;
            leftFrontLeg.xRot = -stride;
            rightHindLeg.xRot = -stride;
            // A little bounce in its step.
            float bounce = Math.abs(Mth.sin(limbSwing * 0.9F)) * 0.6F * limbSwingAmount;
            body.y -= bounce;
            head.y -= bounce;
            tail.y -= bounce;
        }

        // The tufted stub wags (its whole back end does, near enough): faster on the job.
        if (dog.isTame()) {
            float wagSpeed = working ? 1.1F : 0.5F;
            tail.yRot = Mth.sin(ageInTicks * wagSpeed) * (working ? 0.5F : 0.3F);
        }

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (sniffing) {
            // Nose to the ground, twitching.
            head.y += 2.0F;
            head.xRot = 0.8F + Mth.sin(ageInTicks * 1.3F) * 0.05F;
            head.yRot += Mth.sin(ageInTicks * 0.4F) * 0.2F;
        }
        float bark = dog.getBarkAnimation(partialTick);
        if (bark > 0.0F) {
            head.xRot -= 0.4F * Mth.sin(bark * Mth.PI);
        }
        float nip = dog.getNipAnimation(partialTick);
        if (nip > 0.0F) {
            // A dart down and forward at the heels, and back.
            float lunge = Mth.sin(nip * Mth.PI);
            head.z -= 2.0F * lunge;
            head.y += 1.0F * lunge;
            head.xRot += 0.5F * lunge;
        }
    }
}
