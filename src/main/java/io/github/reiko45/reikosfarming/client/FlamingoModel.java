package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.shorebird.FlamingoEntity;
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
 * A flamingo: a small body on two very long legs, a neck in four joints that can curl right over, and a bill bent in the middle. It feeds
 * with its head upside down in the water, sleeps on one leg with its head on its back, flies as straight as a stick, and dances.
 * Texture 128x64.
 */
public class FlamingoModel extends ShoreBirdModel<FlamingoEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("flamingo"), "main");

    /** The turns of its four neck joints, and its head, for each thing it does. */
    private static final float[] FEEDING = {1.8F, 0.1F, 0.45F, 0.0F, 0.7F};
    private static final float[] RESTING = {0.4F, -0.9F, -1.0F, -1.1F, -2.45F};
    private static final float[] TALL = {0.0F, 0.0F, 0.0F, 0.0F, -0.25F};
    private static final float[] SALUTING = {0.2F, -0.1F, 0.0F, 0.3F, -0.05F};
    private static final float[] FLYING = {1.5F, 0.0F, 0.05F, 0.05F, -0.9F};

    private final ModelPart[] neck = new ModelPart[4];
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightShin;
    private final ModelPart leftShin;

    public FlamingoModel(ModelPart root) {
        super(root);
        ModelPart part = body;
        for (int i = 0; i < neck.length; i++) {
            part = part.getChild("neck_" + (i + 1));
            neck[i] = part;
        }
        this.head = part.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightShin = rightLeg.getChild("right_shin");
        this.leftShin = leftLeg.getChild("left_shin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-3.5F, -4.0F, -5.0F, 7.0F, 7.0F, 10.0F)
                        .texOffs(94, 20).addBox(-2.5F, -3.3F, -6.0F, 5.0F, 5.0F, 1.0F)
                        .texOffs(54, 20).addBox(-2.5F, -3.5F, 5.0F, 5.0F, 4.0F, 3.0F),
                PartPose.offset(0.0F, 1.5F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(106, 0).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.7F, -4.8F, 0.75F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(70, 20).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, -0.95F, 0.0F, 0.0F));
        PartDefinition neck3 = neck2.addOrReplaceChild("neck_3", CubeListBuilder.create()
                        .texOffs(78, 20).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition neck4 = neck3.addOrReplaceChild("neck_4", CubeListBuilder.create()
                        .texOffs(86, 20).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition head = neck4.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(38, 20).addBox(-1.5F, -2.5F, -2.5F, 3.0F, 3.0F, 5.0F)
                        .texOffs(118, 20).addBox(-1.0F, -1.9F, -5.2F, 2.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, 0.35F, 0.0F, 0.0F));
        head.addOrReplaceChild("bend", CubeListBuilder.create()
                        .texOffs(106, 20).addBox(-1.0F, -0.6F, -3.2F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0.0F, -1.2F, -4.8F, 0.95F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(36, 28).addBox(-0.5F, 0.0F, -3.0F, 1.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.4F, 0.2F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 28).addBox(-2.0F, -0.5F, 0.0F, 4.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, 7.6F, -0.45F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_folded_wing", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 6.0F, 14.0F),
                PartPose.offsetAndRotation(-3.4F, -4.3F, -4.4F, -0.16F, -0.05F, 0.0F));
        body.addOrReplaceChild("left_folded_wing", CubeListBuilder.create().mirror()
                        .texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 1.0F, 6.0F, 14.0F),
                PartPose.offsetAndRotation(3.4F, -4.3F, -4.4F, -0.16F, 0.05F, 0.0F));
        PartDefinition rightWing = body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(68, 0).addBox(-10.0F, 0.0F, 0.0F, 10.0F, 0.0F, 9.0F),
                PartPose.offset(-3.4F, -4.3F, -4.4F));
        rightWing.addOrReplaceChild("right_tip", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-11.0F, 0.0F, 0.0F, 11.0F, 0.0F, 8.0F),
                PartPose.offset(-10.0F, 0.0F, 0.0F));
        PartDefinition leftWing = body.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                        .texOffs(68, 0).addBox(0.0F, 0.0F, 0.0F, 10.0F, 0.0F, 9.0F),
                PartPose.offset(3.4F, -4.3F, -4.4F));
        leftWing.addOrReplaceChild("left_tip", CubeListBuilder.create().mirror()
                        .texOffs(0, 20).addBox(0.0F, 0.0F, 0.0F, 11.0F, 0.0F, 8.0F),
                PartPose.offset(10.0F, 0.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(14, 28).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 3.0F, 2.0F)
                        .texOffs(118, 0).addBox(-0.5F, 2.0F, -0.5F, 1.0F, 8.0F, 1.0F),
                PartPose.offset(-1.6F, 4.0F, 0.5F));
        rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(64, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F)
                        .texOffs(122, 0).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.35F))
                        .texOffs(22, 28).addBox(-1.5F, 9.8F, -3.0F, 3.0F, 0.0F, 4.0F),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                        .texOffs(14, 28).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 3.0F, 2.0F)
                        .texOffs(118, 0).addBox(-0.5F, 2.0F, -0.5F, 1.0F, 8.0F, 1.0F),
                PartPose.offset(1.6F, 4.0F, 0.5F));
        leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().mirror()
                        .texOffs(64, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F)
                        .texOffs(122, 0).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.35F))
                        .texOffs(22, 28).addBox(-1.5F, 9.8F, -3.0F, 3.0F, 0.0F, 4.0F),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected float stride() {
        return 0.55F;
    }

    /** Curls its neck to {@code pose}, {@code amount} of the way from how it was. */
    private void neck(float amount, float[] pose) {
        for (int i = 0; i < neck.length; i++) {
            neck[i].xRot = Mth.lerp(amount, neck[i].xRot, pose[i]);
        }
        head.xRot = Mth.lerp(amount, head.xRot, pose[neck.length]);
    }

    @Override
    protected void fly(FlamingoEntity flamingo, float spread, float age, float pitch) {
        float beat = Mth.sin(age * 0.42F);
        wings(spread, 0.12F + beat * 0.5F, -0.1F + Mth.sin(age * 0.42F - 0.9F) * 0.35F);
        body.y -= beat * 0.8F;
        body.xRot = pitch * 0.4F * spread;
        neck(spread, FLYING);
        trail(spread, 1.5F);
    }

    @Override
    protected void stand(FlamingoEntity flamingo, float step, float moving, float age, float yaw, float pitch) {
        // Its knees (they're its ankles, really) bend backwards as it lifts its feet.
        rightShin.xRot = Math.max(0.0F, -Mth.sin(step)) * 0.8F * moving;
        leftShin.xRot = Math.max(0.0F, Mth.sin(step)) * 0.8F * moving;
        float into = into(flamingo, 14.0F);
        switch (flamingo.getAction()) {
            case FILTERING -> {
                neck(into, FEEDING);
                body.xRot = 0.22F * into;
                // Sweeping from side to side, its bill going like a sewing machine.
                neck[0].yRot = Mth.sin(age * 0.09F) * 0.3F * into;
                jaw.xRot += (0.12F + Mth.sin(age * 1.7F) * 0.1F) * into;
            }
            case RESTING -> {
                neck(into, RESTING);
                head.yRot = Mth.PI * into;
                rightLeg.xRot = 0.55F * into;
                rightShin.xRot = -2.3F * into;
                body.y += Mth.sin(age * 0.05F) * 0.12F;
            }
            case DANCING -> dance(flamingo, into);
            default -> {
                neck[0].xRot += Mth.sin(step * 2.0F) * 0.08F * moving;
                neck[3].xRot -= Mth.sin(step * 2.0F) * 0.08F * moving;
                neck[3].yRot = yaw * 0.3F;
                head.yRot = yaw * 0.5F;
                head.xRot += pitch * 0.4F;
            }
        }
    }

    /** All together, by the world's clock: necks up and heads flicking from side to side, then a flash of black and scarlet wings. */
    private void dance(FlamingoEntity flamingo, float into) {
        long time = flamingo.level().getGameTime();
        float beat = (time % 240L + partialTick) / 60.0F;
        neck(into, TALL);
        if ((int) beat % 2 == 0) {
            float flick = Mth.sin(beat * Mth.TWO_PI * 3.0F);
            head.yRot = Mth.clamp(flick * 2.2F, -1.0F, 1.0F) * 0.95F * into;
        } else {
            float salute = Mth.sin((beat - (int) beat) * Mth.PI);
            float out = Mth.clamp(salute * 2.0F, 0.0F, 1.0F) * into;
            show(out > 0.05F);
            wings(out, 0.3F, -0.1F);
            neck(out, SALUTING);
        }
    }

    @Override
    public void translateToMouth(FlamingoEntity flamingo, PoseStack pose) {
        through(pose, neck[0], neck[1], neck[2], neck[3], head);
        pose.translate(0.0F, 0.0F, -6.0F / 16.0F);
    }
}
