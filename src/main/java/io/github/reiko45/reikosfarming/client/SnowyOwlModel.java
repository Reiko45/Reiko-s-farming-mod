package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.SnowyOwlEntity;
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
 * A snowy owl: a round white head, two yellow eyes, and feathers down to its claws; the male nearly pure white, the female barred with brown,
 * a chick in grey fluff. It turns its head right round without moving the rest of it; beats along slowly and glides with its feet tucked up;
 * settles down over its eggs; and spreads itself out over them with its head down when anyone comes near. Texture 128x128.
 */
public class SnowyOwlModel extends ShoreBirdModel<SnowyOwlEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("snowy_owl"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.5F;

    private final ModelPart head;
    private final ModelPart mouse;
    private final ModelPart tail;

    public SnowyOwlModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.mouse = head.getChild("face").getChild("beak").getChild("mouse");
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -7.7F, -5.4F, 12.0F, 15.0F, 11.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(32, 45).addBox(-5.0F, -5.4F, -6.5F, 10.0F, 11.0F, 2.0F)
                        .texOffs(88, 26).addBox(-5.0F, -6.7F, 4.7F, 10.0F, 12.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F))
                        .texOffs(0, 26).addBox(-6.5F, -4.4F, -4.3F, 13.0F, 10.0F, 9.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(56, 45).addBox(-5.0F, 6.0F, -4.5F, 10.0F, 2.0F, 9.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 14.4F, 0.4F, 0.06F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(70, 0).addBox(-6.0F, -7.4F, -5.3F, 12.0F, 9.0F, 11.0F, new CubeDeformation(-0.165F, 0.035F, -0.065F))
                        .texOffs(0, 58).addBox(-5.0F, -8.7F, -4.3F, 10.0F, 2.0F, 9.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F))
                        .texOffs(44, 26).addBox(-7.0F, -6.6F, -3.7F, 14.0F, 8.0F, 8.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F))
                        .texOffs(82, 58).addBox(-5.0F, -6.2F, 4.7F, 10.0F, 7.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, -7.4F, -0.4F));
        // Two yellow eyes in a white face.
        PartDefinition face = head.addOrReplaceChild("face", CubeListBuilder.create()
                        .texOffs(38, 58).addBox(-5.0F, -4.2F, -1.0F, 10.0F, 8.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, -2.7F, -5.2F));
        PartDefinition beak = face.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(116, 50).addBox(-1.0F, -1.0F, -1.4F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(116, 45).addBox(-1.5F, -1.6F, -1.1F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.035F, -0.365F, -0.365F)),
                PartPose.offsetAndRotation(0.0F, 0.9F, -0.7F, 0.12F, 0.0F, 0.0F));
        // What it has caught, by the scruff.
        beak.addOrReplaceChild("mouse", CubeListBuilder.create()
                        .texOffs(116, 0).addBox(-1.5F, -0.8F, -1.6F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F))
                        .texOffs(116, 16).addBox(-1.0F, 3.4F, -1.05F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, -0.05F))
                        .texOffs(46, 22).addBox(-2.1F, 2.7F, -0.75F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, -0.25F))
                        .texOffs(52, 22).addBox(0.1F, 2.7F, -0.75F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, -0.25F))
                        .texOffs(124, 16).addBox(-0.5F, -2.1F, 0.35F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.1F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 1.5F, -1.4F, 0.0F, 0.0F, 0.12F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 0).addBox(left ? -1.0F : -2.0F, -0.3F, -4.5F, 3.0F, 13.0F, 9.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F))
                            .texOffs(112, 26).addBox(left ? -0.7F : -1.3F, 11.4F, -2.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(6.5F * out, -5.4F, 0.8F, 0.06F, 0.0F, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Long, broad wings, for flying without a sound.
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 45).addBox(left ? -0.8F : -13.2F, -1.6F, -1.0F, 14.0F, 11.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F)),
                    PartPose.offset(5.0F * out, -4.6F, 2.2F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 45).addBox(left ? 0.0F : -10.0F, -1.6F, -0.5F, 10.0F, 10.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.05F))
                            .texOffs(116, 8).addBox(left ? 9.7F : -14.7F, -1.0F, -0.5F, 5.0F, 7.0F, 1.0F, new CubeDeformation(-0.3F, -0.2F, -0.15F)),
                    PartPose.offset(13.0F * out, 0.0F, 0.0F));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(62, 58).addBox(-4.0F, -1.3F, -0.95F, 8.0F, 8.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 6.6F, 3.8F, 0.35F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Feathered down to the claws.
            parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 58).addBox(-2.0F, -2.0F, -1.9F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                            .texOffs(0, 69).addBox(-2.0F, 1.35F, -3.4F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.35F, -0.2F))
                            .texOffs(58, 22).addBox(left ? 0.9F : -1.9F, 2.0F, -4.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.4F))
                            .texOffs(64, 22).addBox(-0.5F, 2.0F, -4.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.4F))
                            .texOffs(70, 22).addBox(left ? -1.9F : 0.9F, 2.0F, -4.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.4F)),
                    PartPose.offset(2.6F * out, 21.0F, -0.6F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected float stride() {
        return 1.5F;
    }

    @Override
    protected void fly(SnowyOwlEntity owl, float spread, float age, float pitch) {
        carrying(owl);
        rightLeg.visible = true;
        leftLeg.visible = true;
        body.xRot = Mth.lerp(spread, body.xRot, 1.32F + pitch * 0.5F);
        head.xRot = -1.25F * spread;
        head.y += 1.5F * spread;
        head.z += 0.6F * spread;
        tail.xRot = Mth.lerp(spread, tail.xRot, 0.0F);
        trail(spread, 1.4F);
        rightLeg.y -= 4.0F * spread;
        leftLeg.y -= 4.0F * spread;
        rightLeg.z += 6.0F * spread;
        leftLeg.z += 6.0F * spread;
        // A few deep, slow beats, and a long glide.
        float beating = beating(age, 0.055F);
        float beat = Mth.sin(age * 0.42F) * beating;
        float tip = Mth.sin(age * 0.42F - 0.8F) * beating;
        open(spread, 0.16F + beat * 0.62F, 0.06F + tip * 0.42F);
        body.y -= beat * 0.8F * spread;
    }

    /** Lifts its wings at the shoulder and at the joint; its back's level, so up is out from its back. */
    private void open(float spread, float up, float tip) {
        rightWing.xScale = 0.3F + 0.7F * spread;
        leftWing.xScale = rightWing.xScale;
        rightWing.yRot = up;
        leftWing.yRot = -up;
        rightTip.yRot = tip;
        leftTip.yRot = -tip;
    }

    @Override
    protected void stand(SnowyOwlEntity owl, float step, float moving, float age, float yaw, float pitch) {
        carrying(owl);
        SnowyOwlEntity.Action action = owl.getAction();
        boolean brooding = action == SnowyOwlEntity.Action.BROODING;
        // Sat down, its feet are under it. resetPose leaves visibility alone.
        rightLeg.visible = !brooding;
        leftLeg.visible = !brooding;
        body.zRot = Mth.sin(step) * 0.1F * moving;
        head.yRot = yaw;
        head.xRot = pitch * 0.6F;
        head.zRot = -body.zRot;
        // It bobs its head to judge how far off a thing is.
        float bob = Math.max(0.0F, Mth.sin(age * 0.023F) - 0.8F) * 5.0F;
        head.y += Mth.sin(age * 0.35F) * 0.5F * bob;
        head.zRot += Mth.sin(age * 0.17F) * 0.25F * bob;
        if (brooding) {
            float down = into(owl, 10.0F);
            body.y += 3.4F * down;
            rightFolded.zRot += 0.14F * down;
            leftFolded.zRot -= 0.14F * down;
        } else if (action == SnowyOwlEntity.Action.THREATENING) {
            // Leaning forward, wings out and tipped up, swaying.
            float big = into(owl, 7.0F);
            show(true);
            float sway = Mth.sin(age * 0.28F);
            body.xRot += 0.5F * big;
            body.zRot = sway * 0.08F * big;
            head.xRot += -0.35F * big;
            head.y += 1.0F * big;
            open(big, -0.35F * big, -0.45F * big);
            rightWing.zRot = (0.22F + sway * 0.05F) * big;
            leftWing.zRot = -(0.22F - sway * 0.05F) * big;
            rightTip.zRot = -0.3F * big;
            leftTip.zRot = 0.3F * big;
        }
    }

    private void carrying(SnowyOwlEntity owl) {
        mouse.visible = !owl.getCarried().isEmpty();
        mouse.zRot += Mth.sin(owl.tickCount * 0.3F) * 0.06F;
    }

    @Override
    public void translateToMouth(SnowyOwlEntity owl, PoseStack pose) {
        through(pose, head);
        pose.translate(0.0F, -1.2F / 16.0F, -7.0F / 16.0F);
    }
}
