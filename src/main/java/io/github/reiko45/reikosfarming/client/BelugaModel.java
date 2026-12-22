package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.BelugaEntity;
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
 * A beluga: white all over, round in the forehead and smiling, with a neck that bends, which no other whale's does, so that it can turn its
 * head and look at you. Its forehead bulges and wobbles as it sings, and it purses its lips to blow a ring of bubbles. Texture 256x128.
 */
public class BelugaModel extends SeaAnimalModel<BelugaEntity> implements MouthItemLayer.Mouth<BelugaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("beluga"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.9F;

    private final ModelPart head;
    private final ModelPart melon;
    private final ModelPart beak;
    private final ModelPart jaw;
    private final ModelPart rightFlipper;
    private final ModelPart leftFlipper;
    private final ModelPart tail;
    private final ModelPart tailEnd;
    private final ModelPart fluke;

    public BelugaModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.melon = head.getChild("melon");
        this.beak = head.getChild("beak");
        this.jaw = beak.getChild("jaw");
        this.rightFlipper = body.getChild("right_flipper");
        this.leftFlipper = body.getChild("left_flipper");
        this.tail = body.getChild("tail");
        this.tailEnd = tail.getChild("tail_end");
        this.fluke = tailEnd.getChild("fluke");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-9.0F, -8.2F, -11.0F, 18.0F, 17.0F, 21.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(0, 38).addBox(-7.0F, -9.0F, -9.75F, 14.0F, 2.0F, 19.0F, new CubeDeformation(0.0F, 0.0F, -0.25F))
                        .texOffs(66, 38).addBox(-7.0F, 7.8F, -9.75F, 14.0F, 2.0F, 19.0F, new CubeDeformation(0.0F, 0.0F, -0.25F))
                        .texOffs(78, 0).addBox(-10.0F, -6.0F, -9.0F, 20.0F, 13.0F, 17.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(224, 38).addBox(-1.0F, -10.0F, -2.0F, 2.0F, 2.0F, 11.0F, new CubeDeformation(0.035F, -0.065F, 0.035F)),
                PartPose.offset(0.0F, 14.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(198, 0).addBox(-6.5F, -5.6F, -7.0F, 13.0F, 12.0F, 8.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                        .texOffs(0, 59).addBox(-7.0F, -4.4F, -2.7F, 14.0F, 10.0F, 4.0F, new CubeDeformation(-0.165F, 0.035F, -0.265F))
                        .texOffs(78, 30).addBox(-5.0F, -6.4F, -5.6F, 10.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, -0.2F, -11.0F));
        // The melon: it's soft, and it changes shape as it sings.
        head.addOrReplaceChild("melon", CubeListBuilder.create()
                        .texOffs(188, 38).addBox(-5.5F, -4.9F, -5.1F, 11.0F, 8.0F, 7.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(110, 30).addBox(-4.5F, -5.9F, -4.3F, 9.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(170, 30).addBox(-4.5F, -4.0F, -6.0F, 9.0F, 6.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, -1.8F, -5.6F));
        // The corners of its mouth turn up.
        PartDefinition beak = head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(36, 59).addBox(-5.0F, -2.0F, -4.7F, 10.0F, 4.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(214, 23).addBox(-4.0F, -1.6F, -5.6F, 8.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 2.8F, -6.0F, 0.05F, 0.0F, 0.0F));
        beak.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(140, 30).addBox(-4.5F, 0.9F, -4.0F, 9.0F, 2.0F, 6.0F, new CubeDeformation(-0.065F, 0.035F, 0.035F))
                        .texOffs(170, 23).addBox(-3.5F, 0.4F, -3.6F, 7.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 1.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Broad flippers, like paddles.
            PartDefinition flipper = body.addOrReplaceChild(side + "flipper", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 59).addBox(left ? -1.0F : -6.0F, -1.0F, -3.3F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(7.4F * out, 4.8F, -6.5F, 0.1F, -0.3F * out, 0.4F * out));
            flipper.addOrReplaceChild(side + "flipper_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(192, 30).addBox(left ? -0.4F : -3.6F, -1.0F, -3.0F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(5.8F * out, 0.0F, 0.4F, 0.0F, -0.1F * out, -0.42F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(152, 0).addBox(-6.5F, -6.6F, -1.3F, 13.0F, 13.0F, 10.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(70, 59).addBox(-5.0F, -7.4F, -1.0F, 10.0F, 2.0F, 8.0F, new CubeDeformation(0.035F)),
                PartPose.offset(0.0F, 0.0F, 9.0F));
        PartDefinition tailEnd = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(132, 38).addBox(-4.0F, -4.5F, -0.7F, 8.0F, 9.0F, 9.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(166, 38).addBox(-2.0F, -5.1F, -0.3F, 4.0F, 10.0F, 7.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F)),
                PartPose.offset(0.0F, -0.2F, 7.8F));
        PartDefinition fluke = tailEnd.addOrReplaceChild("fluke", CubeListBuilder.create()
                        .texOffs(152, 23).addBox(-2.0F, -1.0F, -0.8F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 7.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            fluke.addOrReplaceChild(side + "lobe", CubeListBuilder.create().mirror(left)
                            .texOffs(134, 59).addBox(left ? -0.5F : -6.5F, -1.0F, -1.9F, 7.0F, 2.0F, 7.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                            .texOffs(194, 23).addBox(left ? 5.4F : -10.4F, -0.5F, -0.4F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.4F, -0.05F, 0.0F)),
                    PartPose.offsetAndRotation(1.9F * out, 0.0F, 1.0F, 0.0F, -0.3F * out, -0.02F * out));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    protected void swim(BelugaEntity beluga, float stroke, float going, float age) {
        // Down and up, not from side to side: a whale swims with its back.
        float beat = age * 0.1F + stroke * 0.55F;
        float swing = 0.05F + 0.2F * going;
        body.xRot += Mth.sin(beat) * swing * 0.15F;
        tail.xRot += Mth.sin(beat - 0.6F) * swing;
        tailEnd.xRot += Mth.sin(beat - 1.2F) * swing * 1.2F;
        fluke.xRot += Mth.sin(beat - 1.9F) * swing * 1.6F;
        rightFlipper.zRot += Mth.sin(age * 0.07F) * 0.1F;
        leftFlipper.zRot -= Mth.sin(age * 0.07F) * 0.1F;
        // It looks about it as it goes along.
        head.yRot += Mth.sin(age * 0.043F) * Math.max(0.0F, Mth.sin(age * 0.011F)) * 0.45F * (1.0F - 0.6F * going);
        head.xRot += Mth.sin(age * 0.031F) * 0.08F;
        float bulge = 0.0F;
        switch (beluga.getAction()) {
            case BREATHING -> body.xRot -= 0.12F * into(beluga, 12.0F);
            case SINGING -> {
                float up = into(beluga, 8.0F);
                bulge = Mth.sin(age * 0.55F) * 0.1F * up;
                jaw.xRot += (0.18F + Mth.sin(age * 0.8F) * 0.1F) * up;
                head.zRot += Mth.sin(age * 0.17F) * 0.16F * up;
            }
            case RINGING -> {
                // It draws itself up, takes aim, and lets go.
                float up = into(beluga, 14.0F);
                body.xRot -= 0.3F * up;
                head.xRot += 0.32F * up;
                bulge = -0.12F * up;
                jaw.xRot += 0.12F * up;
                tail.xRot += 0.35F * up;
            }
            default -> {
            }
        }
        // resetPose leaves scale alone.
        melon.xScale = 1.0F + bulge;
        melon.yScale = 1.0F - bulge * 0.6F;
        melon.zScale = 1.0F + bulge * 0.8F;
        if (!beluga.getCarried().isEmpty()) {
            jaw.xRot += 0.22F;
        }
    }

    @Override
    public void translateToMouth(BelugaEntity beluga, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        beak.translateAndRotate(pose);
        pose.translate(0.0F, 2.2F / 16.0F, -8.4F / 16.0F);
    }
}
