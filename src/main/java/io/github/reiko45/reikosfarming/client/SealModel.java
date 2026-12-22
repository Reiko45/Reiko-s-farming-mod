package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.seal.SealEntity;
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
 * A seal: a fat, round body tapering in two joints to its hind flippers, a round head with a whiskery muzzle, and short front
 * flippers. On land it humps along like a caterpillar; it basks bent up like a banana, head and tail in the air; it rears up to
 * clap; and in the water it glides nose first, sculling with its hind end. Texture 64x32.
 */
public class SealModel extends HierarchicalModel<SealEntity> implements MouthItemLayer.Mouth<SealEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("seal"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rear;
    private final ModelPart rightHind;
    private final ModelPart leftHind;
    private final ModelPart rightFlipper;
    private final ModelPart leftFlipper;
    private float partialTick;

    public SealModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rear = body.getChild("rear");
        this.rightHind = rear.getChild("right_hind_flipper");
        this.leftHind = rear.getChild("left_hind_flipper");
        this.rightFlipper = body.getChild("right_flipper");
        this.leftFlipper = body.getChild("left_flipper");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.5F, -7.0F, 8.0F, 7.0F, 10.0F),
                PartPose.offset(0.0F, 20.4F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 17).addBox(-2.5F, -2.8F, -4.0F, 5.0F, 5.0F, 5.0F)
                        .texOffs(48, 17).addBox(-1.5F, -0.3F, -6.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -1.6F, -6.8F));
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-3.0F, -2.5F, 0.0F, 6.0F, 5.0F, 8.0F),
                PartPose.offset(0.0F, 0.8F, 2.6F));
        rear.addOrReplaceChild("right_hind_flipper", CubeListBuilder.create().texOffs(36, 0).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(-1.4F, 0.8F, 7.5F, 0.0F, -0.25F, 0.0F));
        rear.addOrReplaceChild("left_hind_flipper", CubeListBuilder.create().texOffs(36, 0).mirror().addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(1.4F, 0.8F, 7.5F, 0.0F, 0.25F, 0.0F));
        body.addOrReplaceChild("right_flipper", CubeListBuilder.create().texOffs(36, 7).addBox(-5.0F, 0.0F, 0.0F, 5.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(-3.6F, 2.2F, -4.0F, 0.0F, 0.5F, -0.15F));
        body.addOrReplaceChild("left_flipper", CubeListBuilder.create().texOffs(36, 7).mirror().addBox(0.0F, 0.0F, 0.0F, 5.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(3.6F, 2.2F, -4.0F, 0.0F, -0.5F, 0.15F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(SealEntity seal, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(SealEntity seal, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale alone; a pup's head is big for it.
        float headScale = seal.isBaby() ? 1.35F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        if (seal.isInWater()) {
            float scull = ageInTicks * (0.12F + Math.min(0.5F, limbSwingAmount * 0.6F));
            body.xRot = headPitch * Mth.DEG_TO_RAD;
            body.yRot = Mth.sin(scull) * 0.08F;
            rear.yRot = -Mth.sin(scull) * 0.35F;
            rightHind.yRot += -Mth.sin(scull - 0.8F) * 0.4F;
            leftHind.yRot += -Mth.sin(scull - 0.8F) * 0.4F;
            rightFlipper.yRot = 1.1F;
            leftFlipper.yRot = -1.1F;
            rightFlipper.zRot = -0.3F + Mth.sin(ageInTicks * 0.1F) * 0.1F;
            leftFlipper.zRot = -rightFlipper.zRot;
            head.yRot = 0.0F;
            return;
        }
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F - 0.15F;
        // Humping along: the front comes up and forward, then the hind end's drawn after it.
        float moving = Math.min(1.0F, limbSwingAmount * 2.5F);
        float hump = Mth.sin(limbSwing * 1.6F);
        body.xRot = (hump * 0.16F - 0.08F) * moving;
        body.y -= (hump + 1.0F) * 0.5F * moving;
        rear.xRot = -Mth.sin(limbSwing * 1.6F + 0.6F) * 0.35F * moving - 0.05F;
        head.xRot -= body.xRot;
        rightFlipper.yRot += Mth.cos(limbSwing * 1.6F) * 0.5F * moving;
        leftFlipper.yRot -= Mth.cos(limbSwing * 1.6F) * 0.5F * moving;

        float bask = seal.bask(partialTick);
        if (bask > 0.0F) {
            // Bent like a banana, now and then stretching its hind flippers.
            float breath = Mth.sin(ageInTicks * 0.06F);
            body.xRot = Mth.lerp(bask, body.xRot, -0.22F + breath * 0.02F);
            body.y += 0.2F * bask;
            rear.xRot = Mth.lerp(bask, rear.xRot, 0.75F + breath * 0.04F);
            float fan = Math.max(0.0F, Mth.sin(ageInTicks * 0.05F)) * 0.35F;
            rightHind.xRot = 0.35F * bask;
            leftHind.xRot = 0.35F * bask;
            rightHind.yRot = -0.25F - fan * bask;
            leftHind.yRot = 0.25F + fan * bask;
            head.xRot = Mth.lerp(bask, head.xRot, -0.35F);
            rightFlipper.yRot = Mth.lerp(bask, rightFlipper.yRot, 1.2F);
            leftFlipper.yRot = Mth.lerp(bask, leftFlipper.yRot, -1.2F);
        }
        if (seal.getAction() == SealEntity.Action.CLAPPING) {
            // Reared up, slapping its flippers together in front.
            float clap = Mth.abs(Mth.sin(ageInTicks * 0.4F));
            body.xRot = -0.65F;
            body.y -= 2.6F;
            rear.xRot = 0.65F;
            head.xRot = 0.35F;
            rightFlipper.yRot = -1.5F + clap * 0.9F;
            leftFlipper.yRot = -rightFlipper.yRot;
            rightFlipper.zRot = 0.0F;
            leftFlipper.zRot = 0.0F;
        }
    }

    @Override
    public void translateToMouth(SealEntity seal, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 1.2F / 16.0F, -5.6F / 16.0F);
    }
}
