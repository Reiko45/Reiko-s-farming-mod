package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wetland.LoonEntity;
import io.github.reiko45.reikosfarming.wetland.MarshBird;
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
 * A loon: long and low in the water, checkered black and white over a white breast, with a dagger of a bill and (the common loon) a red
 * eye. Its legs are so far back that it can hardly stand: ashore it shoves itself along on its belly. It lifts its head to wail, and runs
 * along the water a long way before it's in the air. Texture 128x128.
 */
public class LoonModel extends MarshBirdModel<LoonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("loon"), "main");

    private static final float[] WAILING = {0.2F, -0.05F, -0.65F};
    private static final float[] UNDER = {1.35F, 0.05F, -1.4F};
    private static final float[] FLYING = {1.45F, 0.05F, -1.45F};
    private static final float[] RESTING = {0.1F, -1.2F, -1.2F};
    private static final float[] RUNNING = {0.75F, -0.2F, -0.3F};

    public LoonModel(ModelPart root) {
        super(root, 2, 7.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -3.4F, -5.9F, 10.0F, 6.0F, 12.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(44, 0).addBox(-4.0F, -4.2F, -5.1F, 8.0F, 1.0F, 12.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(84, 0).addBox(-4.0F, 1.8F, -5.2F, 8.0F, 2.0F, 11.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                        .texOffs(74, 18).addBox(-4.0F, -3.1225F, -7.8F, 8.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F, -0.3225F, -0.4F))
                        .texOffs(98, 29).addBox(-3.0F, -2.0F, -8.7F, 6.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(96, 18).addBox(-4.0F, -3.1F, 5.2F, 8.0F, 5.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                        .texOffs(44, 13).addBox(-2.5F, -2.1F, 7.4F, 5.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, 19.4F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(18, 18).addBox(-2.5F, -3.8F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, -6.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(58, 18).addBox(-2.0F, -5.4F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -2.8F, 0.0F, -0.42F, 0.0F, 0.0F));
        PartDefinition head = neck2.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(38, 18).addBox(-2.0F, -3.5F, -3.1F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.1F))
                        .texOffs(58, 13).addBox(-1.5F, -4.05F, -2.2F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.15F, 0.0F))
                        .texOffs(114, 29).addBox(-1.0F, -2.5F, -6.5F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F))
                        .texOffs(106, 37).addBox(-0.5F, -1.95F, -9.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, -0.05F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, -0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(86, 13).addBox(-1.0F, -0.1F, -4.0F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                        .texOffs(114, 37).addBox(-0.5F, -0.2025F, -6.3F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.2475F, -0.3F)),
                PartPose.offset(0.0F, -1.0F, -2.6F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(72, 13).addBox(-2.0F, -0.9F, -0.1F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 8.8F, -0.05F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 18).addBox(left ? -0.75F : -1.25F, -0.1F, 0.0F, 2.0F, 4.0F, 7.0F, new CubeDeformation(-0.35F, -0.1F, 0.0F))
                            .texOffs(0, 29).addBox(left ? -0.25F : -0.75F, 0.3F, 5.8F, 1.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                            .texOffs(118, 18).addBox(left ? -0.3275F : -0.6725F, 0.6F, 9.4F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.1225F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(4.4F * out, -3.4F, -4.6F, -0.02F, -0.05F * out, -0.14F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 37).addBox(left ? 0.0F : -10.0F, -1.0F, -0.7F, 10.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.35F, 0.0F))
                            .texOffs(36, 37).addBox(left ? 0.0F : -10.0F, -0.5F, 1.05F, 10.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, -0.12F, -0.15F))
                            .texOffs(48, 29).addBox(left ? 0.0F : -10.0F, 0.0F, 0.0F, 10.0F, 0.0F, 6.0F),
                    PartPose.offset(4.0F * out, -2.8F, -4.0F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 37).addBox(left ? -0.28F : -7.72F, -1.0F, -0.7F, 8.0F, 2.0F, 2.0F, new CubeDeformation(-0.28F, -0.48F, -0.2F))
                            .texOffs(110, 13).addBox(left ? 0.0F : -6.0F, -0.5F, 0.58F, 6.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.42F))
                            .texOffs(12, 29).addBox(left ? 0.0F : -12.0F, 0.0F, 0.0F, 12.0F, 0.0F, 6.0F),
                    PartPose.offset(10.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 13).addBox(-1.5F, -1.3F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F)),
                    PartPose.offset(3.0F * out, 21.8F, 6.0F));
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 0).addBox(-1.0F, -2.5F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.45F, -0.3F, 0.0F))
                            .texOffs(80, 29).addBox(-2.0F, -0.575F, -4.4F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.275F, -0.4F))
                            .texOffs(0, 37).addBox(left ? 1.0F : -2.0F, -0.63F, -4.65F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F))
                            .texOffs(12, 37).addBox(-0.5F, -0.6525F, -4.6725F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.1725F, -0.1725F))
                            .texOffs(24, 37).addBox(left ? -2.0F : 1.0F, -0.63F, -4.65F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F)),
                    PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, 0.0F, -0.25F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected float stride() {
        return 1.0F;
    }

    @Override
    protected void fly(LoonEntity loon, float spread, float age, float pitch) {
        // Hard at it all the time: its wings are small for its weight. It pats along the water first.
        float beat = Mth.sin(age * 0.85F);
        wings(spread, 0.15F + beat * 0.55F, -0.05F + Mth.sin(age * 0.85F - 0.9F) * 0.35F);
        float running = loon.level().getFluidState(loon.blockPosition().below()).isEmpty() ? 0.0F : spread;
        neck(spread, FLYING);
        neck(running, RUNNING);
        body.xRot = pitch * 0.35F * spread * (1.0F - running) - 0.35F * running;
        if (running > 0.0F) {
            rightLeg.xRot = 0.3F + Mth.sin(age * 1.1F) * 0.9F;
            leftLeg.xRot = 0.3F - Mth.sin(age * 1.1F) * 0.9F;
        } else {
            trail(spread, 1.4F);
            feet(spread, 1.35F);
        }
    }

    @Override
    protected void stand(LoonEntity loon, float step, float moving, float age, float yaw, float pitch) {
        float into = into(loon, 12.0F);
        boolean under = loon.getAction() == MarshBird.Action.SWIMMING;
        if (loon.isInWater()) {
            paddle(age, under ? 0.45F : 0.12F, under ? 1.2F : 0.6F, under ? 1.2F : 0.6F);
        } else {
            // Shoving itself along.
            body.xRot = -0.1F * moving + Mth.sin(step) * 0.08F * moving;
        }
        if (under) {
            neck(1.0F, UNDER);
            body.xRot += pitch * 0.8F;
            return;
        }
        switch (loon.getAction()) {
            case WAILING -> {
                float cry = during(loon.actionTicks(partialTick), 0.0F, LoonEntity.WAIL_TIME);
                neck(cry, WAILING);
                jaw.xRot += 0.32F * cry;
                head.xRot += Mth.sin(age * 0.4F) * 0.04F * cry;
            }
            case RESTING -> {
                neck(into, RESTING);
                head.yRot = 2.7F * into;
            }
            default -> look(yaw, pitch);
        }
    }
}
