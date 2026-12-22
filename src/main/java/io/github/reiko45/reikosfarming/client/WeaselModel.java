package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.smallhunter.WeaselEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A weasel: a long trunk in three lengths on short legs, so it bounds with its back arched, sits bolt upright to look about, and twists
 * and leaps in its war dance; asleep, it's a ring with its tail over its nose. Its renderer draws it at {@value #SCALE}. Texture 128x64.
 */
public class WeaselModel extends PartsModel<WeaselEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("weasel"), "main");
    /** How big it's drawn. */
    public static final float SCALE = 0.45F;

    private final ModelPart hips;
    private final ModelPart middle;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailTip;
    private final ModelPart[] arms;
    private final ModelPart[] legs;

    public WeaselModel(ModelPart root) {
        super(root);
        hips = find("hips");
        middle = find("middle");
        chest = find("chest");
        neck = find("neck");
        head = find("head");
        tail = find("tail");
        tailTip = find("tail_tip");
        arms = pair("arm");
        legs = pair("leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // A long, slinky trunk in three lengths, so it can arch its back as it bounds and sit bolt upright.
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(58, 0).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 6.0F, 7.0F),
                PartPose.offset(0.0F, 17.0F, 7.0F));
        PartDefinition middle = hips.addOrReplaceChild("middle", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-3.0F, -3.0F, -7.5F, 6.0F, 6.0F, 8.0F, new CubeDeformation(-0.25F)),
                PartPose.offset(0.0F, 0.0F, -3.0F));
        PartDefinition chest = middle.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 9.0F),
                PartPose.offset(0.0F, 0.0F, -7.0F));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(102, 5).addBox(-2.5F, -2.5F, -5.0F, 5.0F, 5.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, -7.0F, -0.45F, 0.0F, 0.0F));
        // A flat, wedge-shaped head on a neck as thick as it is, with small round ears.
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(84, 0).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 5.0F, 6.0F)
                        .texOffs(21, 0).addBox(-1.5F, -1.0F, -7.5F, 3.0F, 3.0F, 3.0F)
                        .texOffs(30, 0).addBox(-0.5F, -1.2F, -7.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.0F, -0.5F, -4.5F, 0.45F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(77, 0).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.6F, -2.4F, -1.2F, 0.0F, 0.35F, -0.35F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(77, 0).mirror().addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.6F, -2.4F, -1.2F, 0.0F, -0.35F, 0.35F));
        // Short legs with neat little paws.
        chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.15F))
                        .texOffs(102, 0).addBox(-1.0F, 4.5F, -2.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.1F)),
                PartPose.offset(-2.1F, 1.5F, -5.5F));
        chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 0).mirror().addBox(-1.0F, -1.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.15F))
                        .texOffs(102, 0).addBox(-1.0F, 4.5F, -2.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.1F)),
                PartPose.offset(2.1F, 1.5F, -5.5F));
        // The tail, black at its tip in any coat.
        PartDefinition tail = hips.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(66, 13).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, -1.4F, 3.0F, 0.2F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(78, 11).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, -0.1F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(54, 13).addBox(-1.0F, -1.5F, -2.0F, 2.0F, 5.0F, 4.0F, new CubeDeformation(0.2F))
                        .texOffs(50, 0).addBox(-1.0F, 3.0F, 0.0F, 2.0F, 3.0F, 2.0F)
                        .texOffs(102, 0).addBox(-1.0F, 5.0F, -1.7F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.1F)),
                PartPose.offset(-2.1F, 18.0F, 8.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(54, 13).mirror().addBox(-1.0F, -1.5F, -2.0F, 2.0F, 5.0F, 4.0F, new CubeDeformation(0.2F))
                        .texOffs(50, 0).addBox(-1.0F, 3.0F, 0.0F, 2.0F, 3.0F, 2.0F)
                        .texOffs(102, 0).addBox(-1.0F, 5.0F, -1.7F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.1F)),
                PartPose.offset(2.1F, 18.0F, 8.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(WeaselEntity weasel, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        show(!weasel.isAsleep(), arms);
        show(!weasel.isAsleep(), legs);
        if (weasel.isAsleep()) {
            curl(ageInTicks);
            return;
        }
        tail.yRot = Mth.sin(ageInTicks * 0.15F) * 0.12F;
        if (weasel.isDancing()) {
            // Back arched, tail up, twisting this way and that.
            arch(0.6F + Mth.sin(ageInTicks * 0.9F) * 0.4F);
            root.zRot = Mth.sin(ageInTicks * 0.55F) * 0.4F;
            root.y = -Math.abs(root.zRot) * 6.0F;
            root.x = -Mth.sin(root.zRot) * 20.0F;
            chest.yRot = Mth.sin(ageInTicks * 0.7F) * 0.5F;
            tail.xRot = 1.2F + Mth.sin(ageInTicks * 1.1F) * 0.2F;
            return;
        }
        look(head, netHeadYaw, headPitch);
        float amount = Math.min(1.0F, limbSwingAmount * 1.3F);
        float stride = limbSwing * 0.65F;
        // It bounds: both forefeet, then both hind feet, its back bent between.
        arch((0.5F + Mth.sin(stride) * 0.5F) * amount * 0.8F);
        for (int i = 0; i < 2; i++) {
            arms[i].xRot += Mth.cos(stride + i * 0.3F) * 0.9F * amount;
            legs[i].xRot += Mth.cos(stride + Mth.PI + i * 0.3F) * 0.8F * amount;
        }
        // Stopped, up it goes now and then for a look round.
        float up = Mth.clamp((Mth.sin(ageInTicks * 0.035F + weasel.getId()) - 0.55F) * 5.0F, 0.0F, 1.0F) * (1.0F - Math.min(1.0F, amount * 5.0F));
        if (up > 0.0F && weasel.getCarried().isEmpty()) {
            ease(hips, up, 0.0F, 18.5F, 5.0F, -0.75F, 0.0F, 0.0F);
            easeTurn(middle, up, -0.45F, 0.0F, 0.0F);
            easeTurn(chest, up, -0.1F, 0.0F, 0.0F);
            easeTurn(neck, up, 0.1F, 0.0F, 0.0F);
            head.xRot += up * 0.75F;
            for (ModelPart arm : arms) {
                easeTurn(arm, up, 0.75F, 0.0F, 0.0F);
            }
            tail.xRot += up * 0.45F;
        }
    }

    private void arch(float amount) {
        hips.y -= 1.5F * amount;
        hips.z -= 1.5F * amount;
        hips.xRot -= 0.6F * amount;
        middle.xRot += 0.6F * amount;
        chest.xRot += 0.55F * amount;
        neck.xRot -= 0.15F * amount;
        head.xRot -= 0.35F * amount;
        for (int i = 0; i < 2; i++) {
            arms[i].xRot -= 0.6F * amount;
            legs[i].z -= 2.0F * amount;
            legs[i].xRot -= 0.2F * amount;
        }
        tail.xRot += 0.6F * amount;
    }

    /** Asleep in a ring, the black tip of its tail over its nose. */
    private void curl(float ageInTicks) {
        at(hips, 3.2F, 21.0F, 4.0F);
        turn(hips, 0.0F, 1.5F, 0.0F);
        turn(middle, 0.0F, 0.75F, 0.0F);
        turn(chest, 0.0F, 0.95F, 0.0F);
        turn(neck, 0.1F, 0.9F, 0.0F);
        turn(head, 0.1F, 0.6F, 0.0F);
        turn(tail, -0.05F, -0.75F, 0.0F);
        turn(tailTip, 0.0F, -0.8F, 0.0F);
        middle.yScale = 1.0F + Mth.sin(ageInTicks * 0.08F) * 0.04F;
    }

    /** To its mouth, as posed. */
    public void translateToMouth(PoseStack pose) {
        root.translateAndRotate(pose);
        hips.translateAndRotate(pose);
        middle.translateAndRotate(pose);
        chest.translateAndRotate(pose);
        neck.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 1.8F / 16.0F, -8.0F / 16.0F);
    }
}
