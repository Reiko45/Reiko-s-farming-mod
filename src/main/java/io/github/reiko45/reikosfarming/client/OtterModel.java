package io.github.reiko45.reikosfarming.client;


import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.otter.OtterEntity;
import net.minecraft.client.model.HierarchicalModel;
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
 * A river otter: a long, sleek body low on short legs, a flat head with a whiskery muzzle and tiny ears, and a thick tail
 * tapering to a point. It lopes along with its back arching, swims with its legs swept back and its tail sculling, noses down
 * on a dive, toboggans on its belly down a slide, floats on its back to juggle a pebble or eat a fish off its chest, rolls over
 * and over in a romp, and sleeps curled nose to tail. Texture 128x64, drawn twice as fine as usual.
 */
public class OtterModel extends HierarchicalModel<OtterEntity> implements MouthItemLayer.Mouth<OtterEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("otter"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailTip;
    private final ModelPart pebble;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public OtterModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.tail = body.getChild("tail");
        this.tailTip = tail.getChild("tail_tip");
        this.pebble = body.getChild("pebble");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(31, 10).addBox(-2.25F, -2.1F, -6.05F, 4.5F, 4.0F, 2.5F, new CubeDeformation(-0.15F, -0.2F, -0.05F))
                        .texOffs(22, 0).addBox(-2.5F, -2.3F, -4.4F, 5.0F, 4.5F, 4.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(0, 0).addBox(-2.75F, -2.3F, -0.95F, 5.5F, 4.5F, 5.5F, new CubeDeformation(-0.15F, -0.1F, -0.15F))
                        .texOffs(0, 17).addBox(-2.25F, -1.85F, 3.9F, 4.5F, 3.5F, 2.0F, new CubeDeformation(-0.05F, -0.05F, -0.1F))
                        .texOffs(0, 10).addBox(-2.0F, -2.8F, -1.6F, 4.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F))
                        .texOffs(26, 17).addBox(-1.75F, -2.6F, -4.9F, 3.5F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.1F, -0.1F)),
                PartPose.offset(0.0F, 19.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-2.0F, -2.05F, -3.5F, 4.0F, 3.5F, 4.0F, new CubeDeformation(0.0F, -0.05F, -0.1F))
                        .texOffs(10, 23).addBox(-1.75F, -2.6F, -2.7F, 3.5F, 1.0F, 3.0F, new CubeDeformation(-0.05F, -0.2F, -0.1F))
                        .texOffs(41, 17).addBox(-2.5F, -1.15F, -2.45F, 5.0F, 2.5F, 2.5F, new CubeDeformation(-0.1F, -0.15F, -0.05F))
                        .texOffs(34, 23).addBox(-1.5F, -0.9F, -5.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(8, 28).addBox(-1.25F, -1.4F, -4.55F, 2.5F, 1.0F, 1.5F, new CubeDeformation(-0.1F, -0.15F, -0.0F))
                        .texOffs(59, 10).addBox(-0.75F, -1.15F, -5.55F, 1.5F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.05F, -0.15F))
                        .texOffs(44, 23).addBox(-1.25F, 0.7F, -4.75F, 2.5F, 1.0F, 2.5F, new CubeDeformation(-0.05F, -0.2F, -0.15F)),
                PartPose.offset(0.0F, -0.5F, -5.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(59, 12).addBox(-0.75F, -0.65F, -0.5F, 1.5F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F)),
                    PartPose.offsetAndRotation(1.9F * out, -1.6F, -0.7F, 0.0F, -0.25F * out, 0.3F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(13, 17).addBox(-1.75F, -1.2F, -0.7F, 3.5F, 2.5F, 3.0F, new CubeDeformation(-0.05F, 0.0F, 0.0F))
                        .texOffs(45, 10).addBox(-1.5F, -0.95F, 2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.15F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.5F, 5.5F, -0.2F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(0, 23).addBox(-1.0F, -0.775F, -0.25F, 2.0F, 1.5F, 3.0F, new CubeDeformation(0.0F, -0.025F, -0.05F))
                        .texOffs(56, 17).addBox(-0.75F, -0.5F, 2.25F, 1.5F, 1.0F, 2.5F, new CubeDeformation(-0.1F, 0.0F, -0.15F))
                        .texOffs(59, 14).addBox(-0.5F, -0.5F, 4.25F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.2F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, 5.8F, -0.1F, 0.0F, 0.0F));
        body.addOrReplaceChild("pebble", CubeListBuilder.create()
                        .texOffs(16, 28).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 3.0F, -3.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 0).addBox(left ? -0.9F : -1.1F, -1.5F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                            .texOffs(56, 5).addBox(-0.75F, 1.0F, -0.75F, 1.5F, 1.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                            .texOffs(54, 23).addBox(-1.0F, 2.175F, -1.6F, 2.0F, 1.0F, 2.5F, new CubeDeformation(-0.05F, -0.125F, -0.15F))
                            .texOffs(62, 5).addBox(left ? 0.51F : -1.01F, 2.525F, -1.725F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.11F, -0.075F, -0.025F))
                            .texOffs(62, 6).addBox(left ? 0.0033F : -0.5033F, 2.525F, -1.725F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.11F, -0.075F, -0.025F))
                            .texOffs(62, 7).addBox(left ? -0.5033F : 0.0033F, 2.525F, -1.725F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.11F, -0.075F, -0.025F))
                            .texOffs(40, 8).addBox(left ? -1.01F : 0.51F, 2.525F, -1.725F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.11F, -0.075F, -0.025F)),
                    PartPose.offset(1.6F * out, 1.5F, -3.5F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 10).addBox(left ? -0.9F : -1.1F, -1.95F, -1.85F, 2.0F, 3.5F, 3.5F, new CubeDeformation(0.0F, -0.15F, -0.15F))
                            .texOffs(0, 28).addBox(-1.0F, 1.0F, -0.7F, 2.0F, 1.5F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                            .texOffs(23, 23).addBox(-1.25F, 2.175F, -1.85F, 2.5F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.125F, -0.0F))
                            .texOffs(42, 8).addBox(left ? 0.66F : -1.16F, 2.525F, -2.125F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.11F, -0.075F, -0.025F))
                            .texOffs(44, 8).addBox(left ? 0.0533F : -0.5533F, 2.525F, -2.125F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.11F, -0.075F, -0.025F))
                            .texOffs(46, 8).addBox(left ? -0.5533F : 0.0533F, 2.525F, -2.125F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.11F, -0.075F, -0.025F))
                            .texOffs(48, 8).addBox(left ? -1.16F : 0.66F, 2.525F, -2.125F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.11F, -0.075F, -0.025F)),
                    PartPose.offset(1.8F * out, 1.5F, 3.8F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(OtterEntity otter, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves visibility alone, so set it every time.
        pebble.visible = false;
        setLegsVisible(true);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        float moving = Math.min(1.0F, limbSwingAmount * 1.2F);
        boolean wet = otter.isInWater();

        if (otter.isAsleep()) {
            // Curled up nose to tail, legs tucked under.
            body.y += 2.5F;
            body.yRot = 0.15F;
            head.yRot = 1.0F;
            head.xRot = 0.3F;
            tail.yRot = -1.1F;
            tail.xRot = 0.0F;
            tailTip.yRot = -0.9F;
            tailTip.xRot = 0.0F;
            setLegsVisible(false);
            body.yScale = 1.0F + Mth.sin(ageInTicks * 0.09F) * 0.02F;
            return;
        }

        if (wet) {
            // Swimming: legs swept back, the tail and the whole long body sculling from side to side.
            float scull = ageInTicks * 0.5F;
            rightFrontLeg.xRot = 1.2F;
            leftFrontLeg.xRot = 1.2F;
            rightHindLeg.xRot = 1.3F + Mth.sin(scull) * 0.3F;
            leftHindLeg.xRot = 1.3F + Mth.sin(scull + Mth.PI) * 0.3F;
            tail.yRot = Mth.sin(scull) * 0.3F;
            tailTip.yRot = Mth.sin(scull - 1.0F) * 0.4F;
            body.zRot = Mth.sin(scull * 0.5F) * 0.1F;
            tail.xRot = 0.0F;
            head.xRot -= 0.2F;
        } else {
            // A humping lope, front feet together then hind, the back arching.
            float stride = limbSwing * 1.1F;
            float front = Mth.cos(stride) * 1.0F * moving;
            float hind = Mth.cos(stride + Mth.PI) * 1.0F * moving;
            rightFrontLeg.xRot = front;
            leftFrontLeg.xRot = front;
            rightHindLeg.xRot = hind;
            leftHindLeg.xRot = hind;
            body.xRot = Mth.sin(stride) * 0.1F * moving;
            tail.xRot += Mth.sin(stride + 1.0F) * 0.12F * moving;
            tail.yRot = Mth.sin(ageInTicks * 0.1F) * 0.08F;
        }

        switch (otter.getAction()) {
            case DIVING -> {
                // Nose down, heading for the bed.
                body.xRot = 1.0F;
                head.xRot = 0.2F;
                tail.xRot = -0.3F;
            }
            case SLIDING -> {
                // Tobogganing down the bank on its belly, legs trailing, chin up.
                body.y += 2.0F;
                body.xRot = 0.0F;
                rightFrontLeg.xRot = 1.45F;
                leftFrontLeg.xRot = 1.45F;
                rightHindLeg.xRot = 1.5F;
                leftHindLeg.xRot = 1.5F;
                head.xRot = -0.3F;
                tail.xRot = 0.05F;
                tailTip.xRot = 0.0F;
            }
            case JUGGLING -> {
                // On its back, tossing a pebble from paw to paw over its chest.
                onBack(wet);
                head.xRot = 0.6F;
                float toss = ageInTicks * 0.3F;
                rightFrontLeg.xRot = -0.5F + Mth.sin(toss) * 0.5F;
                leftFrontLeg.xRot = -0.5F + Mth.sin(toss + Mth.PI) * 0.5F;
                pebble.visible = true;
                pebble.y = 2.8F + Math.abs(Mth.sin(toss * 0.5F)) * 4.0F;
                pebble.z = -3.0F + Mth.sin(toss * 0.5F) * 0.6F;
                pebble.x = Mth.cos(toss * 0.5F) * 0.8F;
            }
            case EATING -> {
                if (wet) {
                    // Floating on its back, the fish on its chest.
                    onBack(true);
                    head.xRot = 0.9F + Mth.sin(ageInTicks * 1.8F) * 0.08F;
                    rightFrontLeg.xRot = -1.2F;
                    leftFrontLeg.xRot = -1.2F;
                } else {
                    // Hunched over the fish, crunching.
                    body.xRot = -0.4F;
                    body.y -= 0.5F;
                    head.xRot = 0.75F + Mth.sin(ageInTicks * 1.8F) * 0.08F;
                    rightFrontLeg.xRot = -0.9F;
                    leftFrontLeg.xRot = -0.9F;
                }
            }
            case ROMPING -> {
                // Rolling over and over, legs everywhere.
                body.y += wet ? 0.5F : 1.5F;
                body.zRot = ageInTicks * 0.35F;
                float flail = Mth.sin(ageInTicks * 1.2F) * 0.8F;
                rightFrontLeg.xRot = flail;
                leftFrontLeg.xRot = -flail;
                rightHindLeg.xRot = -flail;
                leftHindLeg.xRot = flail;
                tail.yRot = Mth.sin(ageInTicks * 0.9F) * 0.5F;
            }
            default -> {
            }
        }

        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }

    /** Rolled over on its back, floating on the water or lying on the bank. */
    private void onBack(boolean wet) {
        body.zRot = Mth.PI;
        body.xRot = 0.0F;
        body.y += wet ? 0.5F : 2.5F;
        rightHindLeg.xRot = -0.3F;
        leftHindLeg.xRot = -0.3F;
        tail.yRot = 0.0F;
        tail.xRot = 0.15F;
        tailTip.yRot = 0.0F;
    }

    private void setLegsVisible(boolean visible) {
        rightHindLeg.visible = visible;
        leftHindLeg.visible = visible;
        rightFrontLeg.visible = visible;
        leftFrontLeg.visible = visible;
    }

    @Override
    public void translateToMouth(OtterEntity otter, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 1.2F / 16.0F, -5.2F / 16.0F);
    }
}
