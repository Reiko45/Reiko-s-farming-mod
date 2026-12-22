package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kelpcoast.KelpCoast;
import io.github.reiko45.reikosfarming.kelpcoast.SeaLionEntity;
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
 * A sea lion: sleek, with a neck, ears, and long front flippers it props itself up on; a bull has a bump on his forehead. It sits up straight
 * and walks on all fours on land; lies flat out to bask; flies through the water on its front flippers; and balances a ball on the end of its
 * nose. Texture 128x128.
 */
public class SeaLionModel extends HierarchicalModel<SeaLionEntity> implements MouthItemLayer.Mouth<SeaLionEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sea_lion"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.72F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart crest;
    private final ModelPart jaw;
    private final ModelPart rightWhiskers;
    private final ModelPart leftWhiskers;
    private final ModelPart rightArm;
    private final ModelPart rightHand;
    private final ModelPart leftArm;
    private final ModelPart leftHand;
    private final ModelPart rear;
    private final ModelPart rightFluke;
    private final ModelPart leftFluke;

    public SeaLionModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.crest = head.getChild("crest");
        this.jaw = head.getChild("jaw");
        this.rightWhiskers = head.getChild("right_whiskers");
        this.leftWhiskers = head.getChild("left_whiskers");
        this.rightArm = chest.getChild("right_arm");
        this.rightHand = rightArm.getChild("right_hand");
        this.leftArm = chest.getChild("left_arm");
        this.leftHand = leftArm.getChild("left_hand");
        this.rear = body.getChild("rear");
        this.rightFluke = rear.getChild("right_fluke");
        this.leftFluke = rear.getChild("left_fluke");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -5.4F, -5.6F, 12.0F, 11.0F, 13.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F))
                        .texOffs(46, 24).addBox(-6.5F, -4.4F, -4.6F, 13.0F, 9.0F, 11.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 17.4F, 4.6F, -0.06F, 0.0F, 0.0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-6.0F, -5.6F, -8.8F, 12.0F, 11.0F, 11.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(0, 46).addBox(-6.5F, -4.2F, -7.5F, 13.0F, 8.0F, 9.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F))
                        .texOffs(50, 0).addBox(-4.5F, -6.6F, -8.3F, 9.0F, 13.0F, 10.0F, new CubeDeformation(-0.065F, -0.265F, -0.265F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -3.4F, -0.95F, 0.0F, 0.0F));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-4.5F, -4.5F, -8.3F, 9.0F, 9.0F, 10.0F, new CubeDeformation(-0.3F))
                        .texOffs(94, 24).addBox(-3.5F, -5.1F, -7.6F, 7.0F, 10.0F, 9.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -7.4F, -0.12F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(76, 46).addBox(-3.5F, -3.8F, -5.7F, 7.0F, 7.0F, 7.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F))
                        .texOffs(80, 63).addBox(-3.0F, -4.4F, -4.8F, 6.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F))
                        .texOffs(0, 74).addBox(-2.5F, -1.6F, -8.7F, 5.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F))
                        .texOffs(106, 19).addBox(-1.5F, -1.9F, -9.5F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.8F, -7.4F, 1.0F, 0.0F, 0.0F));
        // A bull's bump: only grown bulls have it.
        head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(16, 63).addBox(-2.0F, -2.2F, -3.2F, 4.0F, 3.0F, 6.0F, new CubeDeformation(-0.065F, -0.165F, -0.365F)),
                PartPose.offset(0.0F, -3.4F, -1.8F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(18, 74).addBox(-2.0F, -0.3F, -3.7F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F)),
                PartPose.offset(0.0F, 2.0F, -4.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Little rolled-up ears, that a seal doesn't have.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 19).addBox(left ? -0.3F : -0.7F, -0.4F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(3.2F * out, -0.8F, -0.4F, 0.35F, 0.0F, 0.4F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 19).addBox(left ? -0.1F : -2.9F, -1.0F, -0.39F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.39F, -0.39F))
                            .texOffs(46, 44).addBox(left ? -0.2F : -3.8F, -0.1F, -0.04F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.39F, -0.39F))
                            .texOffs(56, 44).addBox(left ? 0.0F : -3.0F, 0.8F, 0.31F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.39F, -0.39F)),
                    PartPose.offsetAndRotation(2.1F * out, 0.4F, -7.6F, 0.1F, 0.4F * out, 0.12F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = chest.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 46).addBox(left ? -2.1F : -1.9F, -2.2F, -2.4F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                            .texOffs(0, 63).addBox(-1.5F, 3.7F, -2.4F, 3.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(4.9F * out, 2.8F, -5.4F, 0.86F, 0.0F, -0.1F * out));
            // The flipper itself, bent out flat at the wrist to stand on.
            arm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 63).addBox(left ? -1.9F : -5.1F, -1.0F, -2.6F, 7.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F))
                            .texOffs(52, 74).addBox(left ? 4.3F : -7.3F, -0.5F, -0.7F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(0.4F * out, 8.8F, 0.4F, 0.0F, 0.0F, 0.1F * out));
        }
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(44, 46).addBox(-4.5F, -4.4F, -1.3F, 9.0F, 9.0F, 7.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F))
                        .texOffs(36, 63).addBox(-3.0F, -2.8F, 4.8F, 6.0F, 6.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(68, 74).addBox(-1.0F, -0.8F, 6.9F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.3F)),
                PartPose.offset(0.0F, 0.6F, 6.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Hind flippers, turned forward under it on land: that's why it can walk.
            rear.addOrReplaceChild(side + "fluke", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 74).addBox(-2.0F, -1.7F, -1.2F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                            .texOffs(104, 63).addBox(left ? -2.4F : -2.6F, -0.6F, 1.7F, 5.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F))
                            .texOffs(88, 19).addBox(left ? -2.7F : -3.3F, -0.1F, 6.5F, 6.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(2.4F * out, 3.4F, 5.0F, 0.0F, 1.05F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SeaLionEntity lion, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = ageInTicks - lion.tickCount;
        float age = ageInTicks + lion.getId() * 23.0F;
        float time = lion.actionTicks(partialTick);
        // resetPose leaves scale and visibility alone.
        crest.visible = lion.isBull() && !lion.isBaby();
        float headScale = lion.isBaby() ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float quiver = Mth.sin(age * 0.5F) * Math.max(0.0F, Mth.sin(age * 0.045F)) * 0.12F;
        rightWhiskers.xRot += quiver;
        leftWhiskers.xRot += quiver;
        SeaLionEntity.Action action = lion.getAction();
        if (action == SeaLionEntity.Action.LEAPING || lion.isInWater() && !lion.onGround()) {
            float rise = action == SeaLionEntity.Action.LEAPING ? -(float) Mth.clamp(lion.getDeltaMovement().y * 2.4, -1.0, 1.0) : headPitch * Mth.DEG_TO_RAD;
            swim(age, Math.min(1.0F, limbSwingAmount * 1.4F), rise);
            return;
        }
        float going = Math.min(1.0F, limbSwingAmount * 2.0F);
        float lie = action == SeaLionEntity.Action.BASKING ? into(time, 16.0F) : 0.0F;
        float up = 1.0F - lie;
        neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.45F * up;
        head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.35F * up;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F * up;
        chest.xRot += Mth.sin(age * 0.07F) * 0.015F;
        walk(limbSwing * 1.1F, going);
        switch (action) {
            case BASKING -> bask(lie, age);
            case BALANCING -> balance(into(time, 8.0F), age);
            case TOSSING -> {
                // Head down, and up: there goes the ball.
                float dip = Mth.sin(Mth.clamp(time / 5.0F, 0.0F, 1.0F) * Mth.PI) * 0.7F;
                float flick = Mth.sin(Mth.clamp((time - 4.0F) / 8.0F, 0.0F, 1.0F) * Mth.PI) * 0.9F;
                balance(1.0F, age);
                head.xRot += dip - flick * 0.4F;
                neck.xRot += dip * 0.4F - flick * 0.3F;
            }
            default -> {
                // Now and then it throws its head up and barks.
                float bark = Math.max(0.0F, Mth.sin(age * 0.021F) - 0.93F) * 14.0F * (1.0F - going);
                neck.xRot -= bark * 0.12F;
                head.xRot -= bark * 0.35F;
                jaw.xRot += bark * (0.25F + 0.25F * Mth.sin(age * 0.9F));
            }
        }
    }

    /** It rows itself along with its front flippers, like wings, and steers with the back ones. */
    private void swim(float age, float going, float rise) {
        float beat = age * (0.11F + 0.2F * going);
        float flap = Mth.sin(beat);
        body.y -= 2.0F;
        body.xRot += rise + Mth.sin(beat - 0.5F) * 0.07F;
        body.zRot += Mth.sin(age * 0.023F) * 0.35F * going;
        chest.xRot += 0.95F - Mth.sin(beat - 0.2F) * 0.05F;
        neck.xRot += 0.1F;
        head.xRot -= 0.92F;
        float out = 1.05F + flap * (0.25F + 0.35F * going);
        rightArm.xRot -= 0.5F + 0.2F * going;
        leftArm.xRot -= 0.5F + 0.2F * going;
        rightArm.zRot += out;
        leftArm.zRot -= out;
        rightHand.zRot -= 1.35F - flap * 0.3F;
        leftHand.zRot += 1.35F - flap * 0.3F;
        rightFluke.yRot += 0.95F;
        leftFluke.yRot -= 0.95F;
        rear.xRot += Mth.sin(beat - 1.0F) * 0.1F;
        rightFluke.xRot += Mth.sin(beat - 1.6F) * 0.22F;
        leftFluke.xRot += Mth.sin(beat - 1.6F) * 0.22F;
    }

    /** On all fours: first one side, then the other, its head swinging against them. */
    private void walk(float step, float going) {
        float side = Mth.sin(step) * going;
        body.zRot += side * 0.06F;
        body.y -= Math.abs(Mth.cos(step)) * 0.6F * going;
        chest.yRot += side * 0.08F;
        neck.zRot -= side * 0.1F;
        rightArm.xRot += side * 0.45F;
        leftArm.xRot -= side * 0.45F;
        rightArm.zRot += Math.max(0.0F, Mth.cos(step)) * 0.12F * going;
        leftArm.zRot -= Math.max(0.0F, -Mth.cos(step)) * 0.12F * going;
        rear.yRot -= side * 0.12F;
        rightFluke.yRot -= side * 0.3F;
        leftFluke.yRot -= side * 0.3F;
    }

    /** Flat out in the sun; now and then a flipper goes up, or its head. */
    private void bask(float lie, float age) {
        float look = Math.max(0.0F, Mth.sin(age * 0.011F) - 0.8F) * 5.0F;
        chest.xRot += (0.93F - look * 0.3F) * lie;
        neck.xRot += (0.24F - look * 0.25F) * lie;
        head.xRot += (-1.02F + look * 0.3F) * lie;
        rightArm.y -= 1.6F * lie;
        leftArm.y -= 1.6F * lie;
        rightArm.xRot -= 0.8F * lie;
        leftArm.xRot -= 0.8F * lie;
        rightArm.zRot += 0.75F * lie;
        leftArm.zRot -= 0.75F * lie;
        rightHand.zRot -= 0.65F * lie;
        leftHand.zRot += 0.65F * lie;
        float wave = Math.max(0.0F, Mth.sin(age * 0.017F + 2.0F) - 0.85F) * 6.0F * lie;
        rightArm.zRot += wave * (0.8F + Mth.sin(age * 0.3F) * 0.2F);
    }

    /** Nose to the sky, and a little to and fro under the ball to keep it there. */
    private void balance(float up, float age) {
        chest.xRot -= 0.12F * up;
        neck.xRot += (-0.1F + Mth.sin(age * 0.19F) * 0.04F) * up;
        neck.zRot += Mth.sin(age * 0.13F) * 0.08F * up;
        head.xRot -= 0.95F * up;
        head.zRot -= Mth.sin(age * 0.13F) * 0.06F * up;
        rightArm.xRot += 0.1F * up;
        leftArm.xRot += 0.1F * up;
    }

    private static float into(float time, float ticks) {
        return (float) Mth.smoothstep(Mth.clamp(time / ticks, 0.0F, 1.0F));
    }

    @Override
    public void translateToMouth(SeaLionEntity lion, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        chest.translateAndRotate(pose);
        neck.translateAndRotate(pose);
        head.translateAndRotate(pose);
        if (lion.getCarried().is(KelpCoast.BEACH_BALL.get())) {
            // Right on the end of its nose, a hair off it as it bounces.
            pose.translate(0.0F, -0.6F / 16.0F, -13.9F / 16.0F);
        } else {
            pose.translate(0.0F, 1.8F / 16.0F, -8.0F / 16.0F);
        }
    }
}
