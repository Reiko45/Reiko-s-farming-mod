package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.NarwhalEntity;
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
 * A narwhal: pale, spattered with dark spots that crowd together along its back, with no fin there but a low ridge, and a long twisted tusk.
 * It lies at the surface to breathe, crosses its tusk with another's, up out of the water, and jabs it from side to side into a shoal.
 * Texture 256x128.
 */
public class NarwhalModel extends SeaAnimalModel<NarwhalEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("narwhal"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.95F;

    private final ModelPart head;
    private final ModelPart tusk;
    private final ModelPart rightFlipper;
    private final ModelPart leftFlipper;
    private final ModelPart tail;
    private final ModelPart tailEnd;
    private final ModelPart fluke;

    public NarwhalModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.tusk = head.getChild("tusk");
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
                        .texOffs(0, 0).addBox(-8.5F, -8.0F, -12.0F, 17.0F, 16.0F, 26.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(166, 0).addBox(-7.0F, -9.0F, -11.0F, 14.0F, 2.0F, 24.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(0, 42).addBox(-7.0F, 7.0F, -11.0F, 14.0F, 2.0F, 24.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(86, 0).addBox(-9.5F, -6.6F, -10.0F, 19.0F, 13.0F, 21.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(0, 68).addBox(-1.0F, -10.0F, -2.0F, 2.0F, 2.0F, 13.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 14.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(124, 42).addBox(-7.0F, -6.4F, -5.6F, 14.0F, 13.0F, 7.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(166, 26).addBox(-5.5F, -7.2F, -4.6F, 11.0F, 2.0F, 6.0F, new CubeDeformation(-0.065F, 0.035F, 0.035F))
                        .texOffs(60, 68).addBox(-5.5F, -5.5F, -7.4F, 11.0F, 11.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(160, 68).addBox(-4.0F, -4.1F, -8.5F, 8.0F, 7.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                PartPose.offset(0.0F, 0.4F, -12.5F));
        // The tusk's a tooth, a little off to one side, and twisted.
        PartDefinition tusk = head.addOrReplaceChild("tusk", CubeListBuilder.create()
                        .texOffs(222, 42).addBox(-1.5F, -1.5F, -12.2F, 3.0F, 3.0F, 13.0F, new CubeDeformation(-0.05F, -0.05F, -0.2F)),
                PartPose.offsetAndRotation(1.4F, 0.6F, -6.4F, -0.03F, 0.02F, 0.0F));
        PartDefinition tuskMid = tusk.addOrReplaceChild("tusk_mid", CubeListBuilder.create()
                        .texOffs(30, 68).addBox(-1.5F, -1.5F, -12.0F, 3.0F, 3.0F, 12.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, -12.0F));
        tuskMid.addOrReplaceChild("tusk_tip", CubeListBuilder.create()
                        .texOffs(88, 68).addBox(-1.0F, -1.0F, -10.0F, 2.0F, 2.0F, 10.0F, new CubeDeformation(-0.25F, -0.25F, 0.0F))
                        .texOffs(242, 0).addBox(-0.5F, -0.5F, -13.45F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.45F)),
                PartPose.offset(0.0F, 0.0F, -12.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Short flippers, curled up at the tips.
            PartDefinition flipper = body.addOrReplaceChild(side + "flipper", CubeListBuilder.create().mirror(left)
                            .texOffs(200, 26).addBox(left ? -1.0F : -6.0F, -1.0F, -2.8F, 7.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(7.0F * out, 4.4F, -7.5F, 0.1F, -0.28F * out, 0.42F * out));
            flipper.addOrReplaceChild(side + "flipper_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 34).addBox(left ? -0.2F : -3.8F, -1.0F, -2.4F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.35F, -0.2F)),
                    PartPose.offsetAndRotation(5.8F * out, 0.0F, 0.4F, 0.0F, -0.1F * out, -0.5F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(76, 42).addBox(-6.5F, -6.7F, -1.0F, 13.0F, 13.0F, 11.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(112, 68).addBox(-1.0F, -7.5F, -1.0F, 2.0F, 2.0F, 8.0F, new CubeDeformation(-0.065F, -0.265F, 0.035F)),
                PartPose.offset(0.0F, -0.2F, 13.6F));
        PartDefinition tailEnd = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(166, 42).addBox(-4.0F, -4.6F, -0.4F, 8.0F, 9.0F, 9.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(200, 42).addBox(-2.0F, -5.3F, 0.0F, 4.0F, 10.0F, 7.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, -0.4F, 9.6F));
        // Its tail flukes are rounder behind than in front.
        PartDefinition fluke = tailEnd.addOrReplaceChild("fluke", CubeListBuilder.create()
                        .texOffs(104, 34).addBox(-2.0F, -1.0F, -0.8F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 8.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            fluke.addOrReplaceChild(side + "lobe", CubeListBuilder.create().mirror(left)
                            .texOffs(132, 68).addBox(left ? -0.4F : -6.6F, -1.0F, -1.7F, 7.0F, 2.0F, 7.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F))
                            .texOffs(226, 26).addBox(left ? 5.7F : -10.7F, -0.5F, -0.6F, 5.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, -0.05F, -0.4F))
                            .texOffs(242, 5).addBox(left ? 0.6F : -5.6F, -0.5F, 4.8F, 5.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(1.4F * out, 0.0F, 1.0F, 0.0F, -0.1F * out, -0.02F * out));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    protected void swim(NarwhalEntity narwhal, float stroke, float going, float age) {
        tusk.visible = narwhal.hasTusk();
        // Down and up, not from side to side: a whale swims with its back.
        float beat = age * 0.1F + stroke * 0.55F;
        float swing = 0.05F + 0.2F * going;
        body.xRot += Mth.sin(beat) * swing * 0.15F;
        tail.xRot += Mth.sin(beat - 0.6F) * swing;
        tailEnd.xRot += Mth.sin(beat - 1.2F) * swing * 1.2F;
        fluke.xRot += Mth.sin(beat - 1.9F) * swing * 1.6F;
        rightFlipper.zRot += Mth.sin(age * 0.07F) * 0.1F;
        leftFlipper.zRot -= Mth.sin(age * 0.07F) * 0.1F;
        switch (narwhal.getAction()) {
            case BREATHING -> body.xRot -= 0.12F * into(narwhal, 12.0F);
            case TUSKING -> {
                // Up on its tail with its tusk in the air, rubbing it along the other's.
                float up = into(narwhal, 16.0F);
                body.xRot -= 0.85F * up;
                body.zRot += Mth.sin(age * 0.2F) * 0.1F * up;
                head.yRot += Mth.sin(age * 0.4F) * 0.16F * up;
                tail.xRot += 0.4F * up;
                tailEnd.xRot += 0.3F * up;
            }
            case STUNNING -> {
                float jab = Mth.sin(narwhal.actionTicks(partialTick) * 0.9F);
                body.yRot += jab * 0.22F;
                head.yRot += jab * 0.32F;
            }
            default -> {
            }
        }
    }
}
