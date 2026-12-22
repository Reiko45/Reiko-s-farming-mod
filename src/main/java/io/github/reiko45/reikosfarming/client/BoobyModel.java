package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.island.BoobyEntity;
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
 * A blue-footed booby: a white belly, a streaked head, brown wings, a long pointed blue-grey bill, and those feet. He lifts them one after the
 * other and then points at the sky with his bill, his tail and both wings; it goes into the sea like a dart; and it sits on its eggs with its feet
 * under it. Texture 128x128.
 */
public class BoobyModel extends ShoreBirdModel<BoobyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("blue_footed_booby"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.62F;

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightFoot;
    private final ModelPart leftFoot;

    public BoobyModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.tail = body.getChild("tail");
        this.rightFoot = rightLeg.getChild("right_foot");
        this.leftFoot = leftLeg.getChild("left_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -6.0F, 8.0F, 8.0F, 12.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(88, 0).addBox(-3.5F, -4.9F, -5.2F, 7.0F, 2.0F, 10.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                        .texOffs(70, 32).addBox(-3.5F, -3.0F, -7.5F, 7.0F, 6.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F))
                        .texOffs(88, 32).addBox(-3.0F, -3.1F, 5.3F, 6.0F, 5.0F, 3.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                        .texOffs(20, 20).addBox(-3.0F, 2.8F, -4.8F, 6.0F, 2.0F, 9.0F, new CubeDeformation(0.0F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 14.6F, 0.6F, -0.55F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(70, 0).addBox(-2.0F, -7.8F, -2.4F, 4.0F, 9.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.4F))
                        .texOffs(50, 20).addBox(-3.0F, -2.8F, -2.9F, 6.0F, 5.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -5.2F, 0.36F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(74, 20).addBox(-2.5F, -3.4F, -3.1F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F))
                        .texOffs(98, 14).addBox(-2.0F, -3.8F, -2.2F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(106, 32).addBox(-1.5F, -1.9F, -7.5F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F))
                        .texOffs(42, 42).addBox(-1.0F, -1.25F, -10.7F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.2F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -7.4F, -0.3F, -0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 42).addBox(-1.0F, -0.2F, -5.6F, 2.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(66, 42).addBox(-1.0F, -0.3F, -7.9F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F)),
                PartPose.offset(0.0F, 0.5F, -2.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 0).addBox(left ? -0.7F : -1.3F, -0.8F, -1.5F, 2.0F, 6.0F, 13.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                            .texOffs(0, 20).addBox(left ? -0.75F : -1.25F, 0.1F, 9.3F, 2.0F, 4.0F, 8.0F, new CubeDeformation(-0.35F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(3.9F * out, -2.8F, -4.0F, -0.05F, -0.04F * out, -0.07F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 32).addBox(left ? -0.9F : -12.1F, -0.5F, -1.6F, 13.0F, 1.0F, 9.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                            .texOffs(70, 14).addBox(left ? -0.5F : -10.5F, -1.0F, -2.3F, 11.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F)),
                    PartPose.offset(3.2F * out, -2.8F, -3.6F));
            PartDefinition tip = wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 20).addBox(left ? -0.3F : -8.7F, -0.5F, -1.5F, 9.0F, 1.0F, 7.0F, new CubeDeformation(-0.1F)),
                    PartPose.offset(11.6F * out, 0.0F, 0.0F));
            tip.addOrReplaceChild(side + "finger_0", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 28).addBox(left ? -0.8F : -7.2F, -0.5F, -0.85F, 8.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.25F, -0.15F)),
                    PartPose.offsetAndRotation(8.0F * out, -0.12F, -0.7F, 0.0F, -0.06F * out, -0.03F * out));
            tip.addOrReplaceChild(side + "finger_1", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 42).addBox(left ? -0.8F : -5.2F, -0.5F, -0.85F, 6.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.25F, -0.15F)),
                    PartPose.offsetAndRotation(8.0F * out, 0.0F, 0.8F, 0.0F, -0.15F * out, -0.03F * out));
            tip.addOrReplaceChild(side + "finger_2", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 28).addBox(left ? -0.8F : -3.2F, -0.5F, -0.85F, 4.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.25F, -0.15F)),
                    PartPose.offsetAndRotation(8.0F * out, 0.12F, 2.3F, 0.0F, -0.24F * out, -0.03F * out));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(44, 32).addBox(-3.0F, -0.5F, -0.9F, 6.0F, 1.0F, 7.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(114, 14).addBox(-1.5F, -0.5F, 5.2F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, 6.4F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 42).addBox(-1.5F, -1.8F, -1.4F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F)),
                    PartPose.offset(2.1F * out, 18.0F, 1.4F));
            // Painted white: how blue they are is up to what it eats.
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 42).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                            .texOffs(24, 42).addBox(-2.0F, 3.95F, -3.6F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.05F, -0.2F))
                            .texOffs(92, 42).addBox(-3.0F, 3.975F, -5.05F, 6.0F, 1.0F, 2.0F, new CubeDeformation(-0.26F, 0.065F, 0.09F)),
                    PartPose.offsetAndRotation(0.0F, 1.0F, 0.1F, 0.0F, -0.22F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected float stride() {
        return 1.15F;
    }

    @Override
    public void setupAnim(BoobyEntity booby, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(booby, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float headScale = booby.isBaby() ? 1.35F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
    }

    @Override
    protected void fly(BoobyEntity booby, float spread, float age, float pitch) {
        boolean diving = booby.getAction() == BoobyEntity.Action.DIVING;
        float stoop = diving ? into(booby, 8.0F) : 0.0F;
        body.xRot = Mth.lerp(spread, body.xRot, pitch * Mth.lerp(stoop, 0.5F, 1.0F));
        neck.xRot = Mth.lerp(spread, neck.xRot, 1.31F + 0.2F * stoop);
        neck.y += 1.2F * spread;
        head.xRot = Mth.lerp(spread, head.xRot, -1.32F - 0.2F * stoop);
        tail.xRot = Mth.lerp(spread, tail.xRot, 0.02F);
        trail(spread, 1.42F);
        rightLeg.y -= 0.2F * spread;
        leftLeg.y -= 0.2F * spread;
        rightLeg.z += 3.0F * spread;
        leftLeg.z += 3.0F * spread;
        rightFoot.xRot += 1.3F * spread;
        leftFoot.xRot += 1.3F * spread;
        float beat = beating(age, 0.045F) * (1.0F - stoop);
        wings(spread, 0.12F + Mth.sin(age * 0.55F) * 0.42F * beat, 0.05F + Mth.sin(age * 0.55F - 0.9F) * 0.35F * beat);
        // Folded back along its body on the way down, till there's nothing left of it but the point.
        rightWing.yRot = 1.12F * stoop;
        leftWing.yRot = -1.12F * stoop;
        rightTip.yRot += 0.3F * stoop;
        leftTip.yRot -= 0.3F * stoop;
        body.y -= Mth.sin(age * 0.55F) * 0.5F * beat * spread;
        body.zRot = -Mth.clamp(Mth.degreesDifference(booby.yRotO, booby.getYRot()) * 0.09F, -0.4F, 0.4F) * spread;
    }

    @Override
    protected void stand(BoobyEntity booby, float step, float moving, float age, float yaw, float pitch) {
        // It waddles, and has to lift those feet.
        body.zRot = Mth.sin(step) * 0.13F * moving;
        neck.zRot = -body.zRot;
        rightFoot.xRot -= rightLeg.xRot * 0.5F;
        leftFoot.xRot -= leftLeg.xRot * 0.5F;
        if (booby.isInWater()) {
            rightLeg.xRot = 0.7F + Mth.sin(age * 0.3F) * 0.4F;
            leftLeg.xRot = 0.7F - Mth.sin(age * 0.3F) * 0.4F;
            body.xRot += 0.4F;
            neck.xRot -= 0.35F;
        }
        neck.yRot = yaw * 0.4F;
        head.yRot += yaw * 0.6F;
        head.xRot += pitch * 0.7F;
        head.zRot = Mth.sin(age * 0.04F) * Math.max(0.0F, Mth.sin(age * 0.013F)) * 0.35F; // it looks at things with its head on one side
        switch (booby.getAction()) {
            case DANCING -> dance(booby.actionTicks(partialTick), age);
            case SITTING -> sit(into(booby, 12.0F));
            default -> {
            }
        }
    }

    /** One foot, the other foot, one foot, the other foot, and then everything that has a point to it goes up. */
    private void dance(float ticks, float age) {
        float on = Mth.clamp(ticks / 10.0F, 0.0F, 1.0F);
        float round = ticks % BoobyEntity.DANCE_ROUND;
        float sky = Mth.clamp((round - 46.0F) / 8.0F, 0.0F, 1.0F) * Mth.clamp((BoobyEntity.DANCE_ROUND - round) / 6.0F, 0.0F, 1.0F);
        float swing = Mth.sin(round * Mth.PI / 11.5F);
        float right = Math.max(0.0F, swing) * on * (1.0F - sky);
        float left = Math.max(0.0F, -swing) * on * (1.0F - sky);
        body.zRot = (left - right) * -0.16F;
        body.xRot += 0.3F * sky - 0.12F * on * (1.0F - sky);
        lift(rightLeg, rightFoot, right);
        lift(leftLeg, leftFoot, left);
        neck.xRot -= 0.5F * sky;
        head.xRot = Mth.lerp(on, head.xRot, -0.12F + 0.35F * Math.max(right, left) - 0.95F * sky);
        tail.xRot += 0.9F * sky;
        if (sky > 0.02F) {
            show(true);
            float quiver = Mth.sin(age * 1.3F) * 0.03F * sky;
            wings(0.55F + 0.35F * sky, 0.9F * sky + quiver, 0.2F * sky);
            rightWing.xRot = -0.9F * sky;
            leftWing.xRot = -0.9F * sky;
            rightWing.yRot = 0.9F * sky;
            leftWing.yRot = -0.9F * sky;
        }
    }

    /** Up it goes, out in front, with the web spread for everyone to see. */
    private static void lift(ModelPart leg, ModelPart foot, float up) {
        leg.xRot -= 0.95F * up;
        leg.y -= 1.8F * up;
        leg.z -= 1.0F * up;
        foot.xRot -= 0.25F * up;
    }

    private void sit(float down) {
        body.y += 3.6F * down;
        body.xRot += 0.42F * down;
        neck.xRot -= 0.3F * down;
        rightLeg.y -= 0.6F * down;
        leftLeg.y -= 0.6F * down;
    }

    @Override
    public void translateToMouth(BoobyEntity booby, PoseStack pose) {
        through(pose, neck, head);
        pose.translate(0.0F, 0.4F / 16.0F, -7.0F / 16.0F);
    }
}
