package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.river.RiverDolphinEntity;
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
 * A river dolphin: pink, with a long thin beak, a round forehead, a low ridge along its back instead of a fin, and a neck that turns, which
 * no sea dolphin's does. It winds along, looking this way and that; rolls onto its side; clicks with its forehead wobbling; and tosses
 * whatever it has found. Texture 128x128.
 */
public class RiverDolphinModel extends SeaAnimalModel<RiverDolphinEntity> implements MouthItemLayer.Mouth<RiverDolphinEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("river_dolphin"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.68F;

    private final ModelPart head;
    private final ModelPart melon;
    private final ModelPart beak;
    private final ModelPart jaw;
    private final ModelPart rightFlipper;
    private final ModelPart leftFlipper;
    private final ModelPart tail;
    private final ModelPart stock;
    private final ModelPart fluke;

    public RiverDolphinModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.melon = head.getChild("melon");
        this.beak = head.getChild("beak");
        this.jaw = beak.getChild("jaw");
        this.rightFlipper = body.getChild("right_flipper");
        this.leftFlipper = body.getChild("left_flipper");
        this.tail = body.getChild("tail");
        this.stock = tail.getChild("stock");
        this.fluke = stock.getChild("fluke");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -5.8F, -9.3F, 12.0F, 12.0F, 19.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(44, 68).addBox(-5.0F, -5.2F, -11.0F, 10.0F, 11.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(62, 0).addBox(-7.0F, -4.0F, -7.5F, 14.0F, 9.0F, 15.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F))
                        .texOffs(0, 31).addBox(-5.0F, -6.8F, -8.6F, 10.0F, 2.0F, 17.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                        .texOffs(0, 50).addBox(-5.0F, 5.2F, -8.4F, 10.0F, 2.0F, 16.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(70, 68).addBox(-1.0F, -8.1F, -1.6F, 2.0F, 2.0F, 11.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F))
                        .texOffs(104, 24).addBox(-1.0F, -9.3F, 1.2F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 14.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(52, 50).addBox(-4.5F, -4.1F, -5.0F, 9.0F, 9.0F, 7.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(20, 83).addBox(-5.0F, 0.5F, -3.2F, 10.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                        .texOffs(62, 24).addBox(-3.5F, -4.8F, -3.4F, 7.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -10.6F, 0.05F, 0.0F, 0.0F));
        // A forehead that bulges, for its clicks; it can't see much in a brown river.
        head.addOrReplaceChild("melon", CubeListBuilder.create()
                        .texOffs(96, 68).addBox(-4.0F, -3.2F, -3.8F, 8.0F, 6.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(42, 93).addBox(-3.0F, -4.0F, -2.8F, 6.0F, 2.0F, 4.0F, new CubeDeformation(-0.365F, -0.165F, 0.035F))
                        .texOffs(62, 93).addBox(-3.0F, -2.2F, -5.0F, 6.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, -1.6F, -3.8F));
        // A long beak, with bristles on it to feel about in the mud.
        PartDefinition beak = head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(92, 31).addBox(-2.0F, -1.9F, -16.0F, 4.0F, 3.0F, 13.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                        .texOffs(50, 83).addBox(-2.5F, -2.1F, -5.0F, 5.0F, 3.0F, 6.0F, new CubeDeformation(-0.165F, -0.165F, 0.035F)),
                PartPose.offsetAndRotation(0.0F, 1.8F, -4.6F, 0.04F, 0.0F, 0.0F));
        beak.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(84, 50).addBox(-1.5F, -0.4F, -16.2F, 3.0F, 2.0F, 13.0F, new CubeDeformation(-0.15F, -0.3F, -0.2F))
                        .texOffs(0, 93).addBox(-2.0F, -0.1F, -5.0F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.035F, 0.035F, -0.365F)),
                PartPose.offset(0.0F, 0.8F, 0.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Big broad flippers, for turning between the trees of a flooded wood.
            PartDefinition flipper = body.addOrReplaceChild(side + "flipper", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 83).addBox(left ? -1.1F : -5.9F, -1.0F, -2.6F, 7.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(5.6F * out, 3.6F, -6.2F, 0.15F, -0.34F * out, 0.5F * out));
            flipper.addOrReplaceChild(side + "flipper_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 83).addBox(left ? -0.4F : -4.6F, -1.0F, -2.5F, 5.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.45F, -0.3F)),
                    PartPose.offsetAndRotation(5.2F * out, 0.0F, 0.6F, 0.0F, -0.18F * out, -0.22F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(54, 31).addBox(-5.0F, -5.0F, -1.2F, 10.0F, 10.0F, 9.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F))
                        .texOffs(0, 83).addBox(-1.0F, -6.4F, -1.3F, 2.0F, 2.0F, 8.0F, new CubeDeformation(-0.265F, 0.035F, -0.265F)),
                PartPose.offset(0.0F, 0.0F, 9.0F));
        PartDefinition stock = tail.addOrReplaceChild("stock", CubeListBuilder.create()
                        .texOffs(0, 68).addBox(-3.0F, -3.5F, -0.6F, 6.0F, 7.0F, 8.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                        .texOffs(28, 68).addBox(-1.0F, -4.5F, -0.2F, 2.0F, 9.0F, 6.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, -0.2F, 7.2F));
        PartDefinition fluke = stock.addOrReplaceChild("fluke", CubeListBuilder.create()
                        .texOffs(86, 24).addBox(-2.0F, -1.0F, -1.2F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 6.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            fluke.addOrReplaceChild(side + "lobe", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 93).addBox(left ? -0.5F : -5.5F, -0.5F, -1.2F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                            .texOffs(78, 93).addBox(left ? 4.9F : -8.9F, -0.5F, 0.3F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F)),
                    PartPose.offsetAndRotation(1.2F * out, 0.0F, 0.6F, 0.0F, -0.3F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void swim(RiverDolphinEntity dolphin, float stroke, float going, float age) {
        // Down and up, not from side to side: it swims with its back.
        float beat = age * 0.13F + stroke * 0.55F;
        float swing = 0.05F + 0.2F * going;
        body.xRot += Mth.sin(beat) * swing * 0.15F;
        tail.xRot += Mth.sin(beat - 0.6F) * swing;
        stock.xRot += Mth.sin(beat - 1.2F) * swing * 1.2F;
        fluke.xRot += Mth.sin(beat - 1.9F) * swing * 1.6F;
        rightFlipper.zRot += Mth.sin(age * 0.08F) * 0.14F;
        leftFlipper.zRot -= Mth.sin(age * 0.08F) * 0.14F;
        // It feels its way with its beak, and swims on its side as often as not.
        float look = Mth.sin(age * 0.047F) * Math.max(0.0F, Mth.sin(age * 0.013F + 1.0F));
        head.yRot += look * 0.5F * (1.0F - 0.5F * going);
        body.zRot += Mth.sin(age * 0.021F) * Math.max(0.0F, Mth.sin(age * 0.009F)) * 0.9F * going;
        float bulge = 0.0F;
        switch (dolphin.getAction()) {
            case BREATHING -> body.xRot -= 0.16F * into(dolphin, 10.0F);
            case CLICKING -> {
                float up = into(dolphin, 6.0F);
                bulge = Mth.sin(age * 0.9F) * 0.12F * up;
                jaw.xRot += (0.14F + Mth.sin(age * 1.3F) * 0.1F) * up;
                head.zRot += Mth.sin(age * 0.2F) * 0.2F * up;
            }
            case PLAYING -> {
                // Up it goes, and round.
                float up = into(dolphin, 8.0F);
                body.zRot += dolphin.actionTicks(partialTick) * 0.16F * up;
                head.xRot -= (0.2F + Mth.sin(age * 0.5F) * 0.25F) * up;
                jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.5F)) * 0.3F * up;
            }
            default -> {
            }
        }
        // resetPose leaves scale alone.
        melon.xScale = 1.0F + bulge;
        melon.yScale = 1.0F - bulge * 0.6F;
        melon.zScale = 1.0F + bulge * 0.8F;
        if (!dolphin.getCarried().isEmpty()) {
            jaw.xRot += 0.16F;
        }
    }

    @Override
    public void translateToMouth(RiverDolphinEntity dolphin, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        beak.translateAndRotate(pose);
        pose.translate(0.0F, 0.9F / 16.0F, -14.0F / 16.0F);
    }
}
