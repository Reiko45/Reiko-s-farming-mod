package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.steppe.GreatBustardEntity;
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
 * A great bustard: a big barrel of a bird on strong legs, barred black on rust above and white below, with a grey head, and in his case a set of
 * long white whiskers. It walks with its bill in the air; flies with slow, heavy beats, neck and legs stretched out; picks at the crops;
 * sinks down over its eggs; and he turns himself into a ball of white foam with two whiskers sticking out of the top. Texture 128x128.
 */
public class GreatBustardModel extends ShoreBirdModel<GreatBustardEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("great_bustard"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.7F;

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightWhiskers;
    private final ModelPart leftWhiskers;
    private final ModelPart tail;
    private final ModelPart tailFoam;
    private final ModelPart foam;

    public GreatBustardModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightWhiskers = head.getChild("right_whiskers");
        this.leftWhiskers = head.getChild("left_whiskers");
        this.tail = body.getChild("tail");
        this.tailFoam = tail.getChild("tail_foam");
        this.foam = body.getChild("foam");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(62, 0).addBox(-6.0F, -5.6F, -7.6F, 12.0F, 11.0F, 15.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(0, 52).addBox(-5.0F, -6.6F, -6.6F, 10.0F, 2.0F, 13.0F, new CubeDeformation(-0.2F))
                        .texOffs(38, 93).addBox(-5.0F, -4.4F, -9.0F, 10.0F, 9.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(62, 93).addBox(-4.5F, -4.4F, 6.5F, 9.0F, 8.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(46, 67).addBox(-4.5F, 4.6F, -5.5F, 9.0F, 2.0F, 11.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 11.4F, 1.0F, -0.14F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 80).addBox(-2.5F, -12.0F, -2.4F, 5.0F, 8.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(100, 52).addBox(-3.0F, -6.0F, -2.8F, 6.0F, 8.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, -6.6F, 0.42F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(102, 80).addBox(-2.5F, -3.8F, -4.1F, 5.0F, 5.0F, 7.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(46, 105).addBox(-2.0F, -4.6F, -2.9F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                        .texOffs(116, 8).addBox(-1.0F, -1.6F, -7.2F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -11.8F, -0.2F, -0.35F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(116, 20).addBox(-1.0F, -0.35F, -3.4F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, -0.15F, -0.4F)),
                PartPose.offset(0.0F, 0.3F, -3.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // His whiskers, that stand straight up when he shows off.
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 105).addBox(-0.5F, -0.4F, -0.1F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.15F, -0.1F, -0.1F))
                            .texOffs(64, 105).addBox(left ? 0.0F : -1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F))
                            .texOffs(116, 14).addBox(left ? -0.7F : -0.3F, 0.2F, -0.2F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(1.7F * out, 0.2F, -3.0F, -0.5F, 0.35F * out, -0.25F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 28).addBox(left ? -1.2F : -1.8F, -0.8F, -1.6F, 3.0F, 9.0F, 15.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                            .texOffs(86, 93).addBox(left ? -0.8F : -1.2F, 0.6F, 11.8F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(5.7F * out, -4.4F, -5.4F, -0.02F, -0.05F * out, -0.08F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 52).addBox(left ? -0.9F : -14.1F, -1.0F, -2.0F, 15.0F, 2.0F, 12.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                    PartPose.offset(4.6F * out, -4.2F, -5.4F));
            PartDefinition tip = wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 80).addBox(left ? -0.6F : -9.4F, -0.5F, -2.0F, 10.0F, 1.0F, 11.0F, new CubeDeformation(-0.4F, -0.05F, -0.2F)),
                    PartPose.offset(13.6F * out, 0.0F, 0.0F));
            tip.addOrReplaceChild(side + "finger_0", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 48).addBox(left ? -0.85F : -6.15F, -0.5F, -0.9F, 7.0F, 1.0F, 2.0F, new CubeDeformation(-0.45F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(8.6F * out, 0.0F, -0.6F, 0.0F, 0.12F * out, -0.05F * out));
            tip.addOrReplaceChild(side + "finger_1", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 48).addBox(left ? -0.4F : -6.6F, -0.5F, -0.9F, 7.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(8.6F * out, 0.0F, 1.7F, 0.0F, -0.08F * out, -0.05F * out));
            tip.addOrReplaceChild(side + "finger_2", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 48).addBox(left ? -0.85F : -6.15F, -0.5F, -0.9F, 7.0F, 1.0F, 2.0F, new CubeDeformation(-0.45F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(8.6F * out, 0.0F, 4.0F, 0.0F, -0.28F * out, -0.05F * out));
            tip.addOrReplaceChild(side + "finger_3", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 48).addBox(left ? -0.8F : -5.2F, -0.5F, -0.9F, 6.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(8.6F * out, 0.0F, 6.3F, 0.0F, -0.48F * out, -0.05F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 93).addBox(-4.5F, -1.0F, -1.0F, 9.0F, 2.0F, 10.0F, new CubeDeformation(-0.265F, -0.365F, -0.165F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 8.4F, 0.12F, 0.0F, 0.0F));
        // The white under his tail, turned over onto his back.
        tail.addOrReplaceChild("tail_foam", CubeListBuilder.create()
                        .texOffs(62, 80).addBox(-6.0F, -1.1F, -2.4F, 12.0F, 4.0F, 8.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(0, 105).addBox(-4.5F, 1.8F, -1.8F, 9.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                PartPose.offset(0.0F, 1.0F, 2.0F));
        // What's left of him when he does: nothing but white feathers.
        body.addOrReplaceChild("foam", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.0F, -7.4F, -7.2F, 16.0F, 13.0F, 15.0F, new CubeDeformation(-0.365F, -0.165F, -0.165F))
                        .texOffs(36, 28).addBox(-9.5F, -5.6F, -5.1F, 19.0F, 9.0F, 11.0F, new CubeDeformation(-0.265F, 0.035F, -0.065F))
                        .texOffs(0, 67).addBox(-6.5F, -8.9F, -4.9F, 13.0F, 3.0F, 10.0F, new CubeDeformation(-0.3F))
                        .texOffs(96, 28).addBox(-6.0F, -6.4F, -10.0F, 12.0F, 11.0F, 4.0F, new CubeDeformation(-0.165F, -0.365F, -0.265F))
                        .texOffs(86, 67).addBox(-6.0F, -6.2F, 7.0F, 12.0F, 10.0F, 3.0F, new CubeDeformation(-0.365F, -0.365F, 0.035F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 93).addBox(-2.0F, -2.6F, -1.9F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                            .texOffs(116, 0).addBox(-1.0F, 1.5F, -0.95F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F))
                            .texOffs(78, 105).addBox(-1.0F, 6.25F, -3.9F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.45F, -0.3F))
                            .texOffs(96, 43).addBox(left ? 0.35F : -2.35F, 6.75F, -3.2F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.45F, 0.0F, -0.4F))
                            .texOffs(108, 43).addBox(left ? -2.35F : 0.35F, 6.75F, -3.2F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.45F, 0.0F, -0.4F)),
                    PartPose.offset(2.8F * out, 16.2F, 1.6F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected float stride() {
        return 1.1F;
    }

    @Override
    public void setupAnim(GreatBustardEntity bustard, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // resetPose leaves scale and visibility alone.
        foam.visible = false;
        tailFoam.visible = false;
        rightLeg.visible = true;
        leftLeg.visible = true;
        rightWhiskers.visible = bustard.isMale() && !bustard.isBaby();
        leftWhiskers.visible = rightWhiskers.visible;
        float headScale = bustard.isBaby() ? 1.35F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        super.setupAnim(bustard, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }

    @Override
    protected void fly(GreatBustardEntity bustard, float spread, float age, float pitch) {
        body.xRot = Mth.lerp(spread, body.xRot, pitch * 0.4F);
        neck.xRot = Mth.lerp(spread, neck.xRot, 1.17F);
        neck.y += 1.5F * spread;
        head.xRot = Mth.lerp(spread, head.xRot, -1.1F);
        tail.xRot = Mth.lerp(spread, tail.xRot, 0.0F);
        trail(spread, 1.45F);
        rightLeg.y -= 2.0F * spread;
        leftLeg.y -= 2.0F * spread;
        rightLeg.z += 4.0F * spread;
        leftLeg.z += 4.0F * spread;
        // It never stops beating: it's too heavy to glide for long.
        float beat = Mth.sin(age * 0.46F);
        wings(spread, 0.12F + beat * 0.5F, 0.04F + Mth.sin(age * 0.46F - 0.9F) * 0.36F);
        body.y -= beat * 0.9F * spread;
    }

    @Override
    protected void stand(GreatBustardEntity bustard, float step, float moving, float age, float yaw, float pitch) {
        // A slow, stately walk, its head keeping still while the rest of it catches up.
        neck.xRot += Mth.sin(step * 2.0F) * 0.07F * moving;
        neck.yRot = yaw * 0.5F;
        head.yRot = yaw * 0.5F;
        head.xRot += pitch * 0.6F;
        body.zRot = Mth.sin(step) * 0.05F * moving;
        switch (bustard.getAction()) {
            case PECKING -> peck(into(bustard, 5.0F), age);
            case BROODING -> brood(into(bustard, 12.0F));
            case FOAM -> foam(into(bustard, 22.0F), age);
            default -> {
            }
        }
    }

    private void peck(float down, float age) {
        float jab = Math.max(0.0F, Mth.sin(age * 0.7F));
        body.xRot += 0.42F * down;
        neck.xRot += (1.05F + jab * 0.25F) * down;
        head.xRot += (0.05F + jab * 0.2F) * down;
    }

    private void brood(float down) {
        rightLeg.visible = false;
        leftLeg.visible = false;
        body.y += 6.6F * down;
        body.xRot += 0.14F * down;
        neck.xRot -= 0.1F * down;
        rightFolded.zRot += 0.12F * down;
        leftFolded.zRot -= 0.12F * down;
    }

    /** Head back between his shoulders, tail over onto his back, and every white feather he has turned out. */
    private void foam(float out, float age) {
        foam.visible = true;
        tailFoam.visible = true;
        boolean over = out > 0.55F;
        rightFolded.visible = !over;
        leftFolded.visible = !over;
        // They stand up all over him, and shiver.
        float shiver = 1.0F + Mth.sin(age * 1.9F) * 0.012F;
        float size = Mth.lerp(out, 0.72F, 1.0F) * shiver;
        foam.xScale = size;
        foam.yScale = Mth.lerp(out, 0.66F, 1.0F) * (2.0F - shiver);
        foam.zScale = size;
        body.xRot += 0.1F * out;
        body.zRot += Mth.sin(age * 0.22F) * 0.05F * out;
        neck.xRot -= 0.6F * out;
        neck.y += 2.4F * out;
        neck.z += 0.4F * out;
        head.xRot += 0.3F * out;
        head.yRot = 0.0F;
        tail.xRot = Mth.lerp(out, tail.xRot, 2.5F);
        tail.y -= 5.6F * out;
        tail.z -= 0.6F * out;
        rightWhiskers.xRot += 1.45F * out;
        leftWhiskers.xRot += 1.45F * out;
    }

    @Override
    public void translateToMouth(GreatBustardEntity bustard, PoseStack pose) {
        through(pose, neck, head);
        pose.translate(0.0F, 0.2F / 16.0F, -6.4F / 16.0F);
    }
}
