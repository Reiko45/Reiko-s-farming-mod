package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.river.ManateeEntity;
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
 * A manatee: a great grey bolster, wrinkled where it folds, with a bristly face that hangs down, two little eyes and one round paddle for a
 * tail. It rocks along slowly; hangs at the surface with its nostrils out; walks along the bottom on its flippers with its lips working; and
 * rolls right over to have its belly rubbed. Texture 256x128.
 */
public class ManateeModel extends SeaAnimalModel<ManateeEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("manatee"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.85F;

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart snout;
    private final ModelPart lips;
    private final ModelPart rightFlipper;
    private final ModelPart rightHand;
    private final ModelPart leftFlipper;
    private final ModelPart leftHand;
    private final ModelPart tail;
    private final ModelPart stock;
    private final ModelPart fan;

    public ManateeModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.snout = head.getChild("snout");
        this.lips = snout.getChild("lips");
        this.rightFlipper = body.getChild("right_flipper");
        this.rightHand = rightFlipper.getChild("right_hand");
        this.leftFlipper = body.getChild("left_flipper");
        this.leftHand = leftFlipper.getChild("left_hand");
        this.tail = body.getChild("tail");
        this.stock = tail.getChild("stock");
        this.fan = stock.getChild("fan");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-9.0F, -8.7F, -11.0F, 18.0F, 17.0F, 22.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(0, 39).addBox(-7.0F, -9.8F, -9.6F, 14.0F, 2.0F, 19.0F)
                        .texOffs(66, 39).addBox(-7.0F, 7.4F, -9.6F, 14.0F, 2.0F, 19.0F)
                        .texOffs(80, 0).addBox(-10.5F, -6.0F, -9.6F, 21.0F, 12.0F, 19.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 14.2F, 1.0F));
        // It has hardly a neck at all: there's just less of it here.
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(160, 0).addBox(-7.5F, -6.8F, -7.0F, 15.0F, 14.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(160, 22).addBox(-6.0F, -7.6F, -6.4F, 12.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(0, 60).addBox(-8.5F, -4.4F, -5.6F, 17.0F, 10.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, -10.4F, 0.06F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(132, 39).addBox(-6.5F, -6.1F, -8.0F, 13.0F, 12.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(84, 60).addBox(-7.5F, -1.6F, -5.8F, 15.0F, 8.0F, 7.0F, new CubeDeformation(-0.065F, -0.365F, -0.165F))
                        .texOffs(0, 76).addBox(-5.0F, -6.8F, -6.6F, 10.0F, 2.0F, 8.0F, new CubeDeformation(0.035F, 0.035F, -0.365F)),
                PartPose.offsetAndRotation(0.0F, 0.8F, -6.6F, 0.12F, 0.0F, 0.0F));
        PartDefinition snout = head.addOrReplaceChild("snout", CubeListBuilder.create()
                        .texOffs(224, 39).addBox(-5.0F, -4.2F, -5.0F, 10.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(168, 60).addBox(-6.0F, -1.4F, -5.4F, 12.0F, 6.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 1.4F, -7.4F, 0.18F, 0.0F, 0.0F));
        // Its lips hang down either side, and pick weed like a pair of hands.
        snout.addOrReplaceChild("lips", CubeListBuilder.create()
                        .texOffs(80, 31).addBox(-4.5F, -0.1F, -2.2F, 9.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 3.6F, -2.0F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Flippers with a joint in them, and nails like an elephant's.
            PartDefinition flipper = body.addOrReplaceChild(side + "flipper", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 31).addBox(left ? -1.0F : -6.0F, -1.5F, -2.3F, 7.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(7.4F * out, 4.6F, -11.0F, 0.2F, -0.55F * out, 0.62F * out));
            flipper.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(132, 31).addBox(left ? -0.6F : -5.4F, -1.0F, -2.8F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, -0.2F)),
                    PartPose.offsetAndRotation(5.6F * out, 0.0F, 0.3F, 0.0F, -0.15F * out, -0.35F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(206, 0).addBox(-7.5F, -7.0F, -1.0F, 15.0F, 13.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(176, 39).addBox(-8.5F, -4.7F, -1.2F, 17.0F, 9.0F, 7.0F, new CubeDeformation(-0.265F, -0.265F, -0.165F))
                        .texOffs(198, 22).addBox(-6.0F, -7.7F, -1.2F, 12.0F, 2.0F, 7.0F, new CubeDeformation(-0.365F, 0.035F, -0.165F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, 10.6F, -0.03F, 0.0F, 0.0F));
        PartDefinition stock = tail.addOrReplaceChild("stock", CubeListBuilder.create()
                        .texOffs(46, 60).addBox(-5.5F, -4.3F, -0.8F, 11.0F, 8.0F, 8.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(128, 60).addBox(-6.5F, -2.7F, 0.9F, 13.0F, 5.0F, 7.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -0.2F, 6.6F, -0.02F, 0.0F, 0.0F));
        // One round paddle for a tail.
        stock.addOrReplaceChild("fan", CubeListBuilder.create()
                        .texOffs(156, 31).addBox(-6.0F, -1.5F, -1.4F, 12.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(204, 60).addBox(-8.5F, -1.0F, 1.3F, 17.0F, 2.0F, 8.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(188, 31).addBox(-6.5F, -1.0F, 8.2F, 13.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(236, 22).addBox(-3.5F, -1.0F, 10.3F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.1F, 7.2F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    protected void swim(ManateeEntity manatee, float stroke, float going, float age) {
        // Down and up, not from side to side: it swims with its back.
        float beat = age * 0.09F + stroke * 0.55F;
        float swing = 0.05F + 0.2F * going;
        body.xRot += Mth.sin(beat) * swing * 0.12F;
        tail.xRot += Mth.sin(beat - 0.6F) * swing * 0.8F;
        stock.xRot += Mth.sin(beat - 1.2F) * swing;
        fan.xRot += Mth.sin(beat - 1.9F) * swing * 1.5F;
        rightFlipper.zRot += Mth.sin(age * 0.06F) * 0.12F;
        leftFlipper.zRot -= Mth.sin(age * 0.06F) * 0.12F;
        rightFlipper.yRot += 0.35F * going;
        leftFlipper.yRot -= 0.35F * going;
        head.yRot += Mth.sin(age * 0.029F) * 0.14F * (1.0F - 0.5F * going);
        // A calf's head is big for it; resetPose leaves scale alone.
        float headScale = manatee.isBaby() ? 1.18F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        switch (manatee.getAction()) {
            case BREATHING -> {
                float up = into(manatee, 14.0F);
                body.xRot -= 0.34F * up;
                head.xRot -= 0.16F * up;
                snout.xRot -= 0.3F * up;
            }
            case GRAZING -> {
                // Head down on the bottom, hand over hand, its lips going all the time.
                float down = into(manatee, 12.0F);
                float walk = Mth.sin(age * 0.16F);
                body.xRot += 0.3F * down;
                neck.xRot += 0.16F * down;
                head.xRot += (0.2F + Mth.sin(age * 0.3F) * 0.05F) * down;
                lips.xRot += (0.25F + Mth.sin(age * 0.9F) * 0.3F) * down;
                rightFlipper.xRot += walk * 0.5F * down;
                leftFlipper.xRot -= walk * 0.5F * down;
                rightFlipper.zRot -= 0.55F * down;
                leftFlipper.zRot += 0.55F * down;
                rightHand.zRot -= 0.3F * down;
                leftHand.zRot += 0.3F * down;
            }
            case ROLLING -> {
                // Over on its back, flippers folded on its chest, and back again.
                float over = into(manatee, 24.0F) * (1.0F - over(manatee, ManateeEntity.ROLL_TIME - 24.0F, 24.0F));
                body.zRot += Mth.PI * over;
                body.xRot *= 1.0F - over;
                rightFlipper.zRot += 0.9F * over;
                leftFlipper.zRot -= 0.9F * over;
                rightHand.zRot += (0.7F + Mth.sin(age * 0.25F) * 0.12F) * over;
                leftHand.zRot -= (0.7F + Mth.sin(age * 0.25F) * 0.12F) * over;
                head.zRot += Mth.sin(age * 0.12F) * 0.12F * over;
                fan.xRot += Mth.sin(age * 0.2F) * 0.2F * over;
            }
            default -> {
            }
        }
    }

    /** From 0 to 1 over {@code time} ticks from {@code from} on, smoothed. */
    private float over(ManateeEntity manatee, float from, float time) {
        return (float) Mth.smoothstep(Mth.clamp((manatee.actionTicks(partialTick) - from) / time, 0.0F, 1.0F));
    }
}
