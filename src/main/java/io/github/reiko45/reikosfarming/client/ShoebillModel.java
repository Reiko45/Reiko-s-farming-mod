package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wetland.ShoebillEntity;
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
 * A shoebill: slate grey, heavy, and as tall as a child, with a great hooked bill like a clog. It stands still and stares; it bows, bill
 * clattering and head shaking, to whoever bows to it; and falls on a fish with its whole weight, wings and all. Texture 128x128.
 */
public class ShoebillModel extends WaderModel<ShoebillEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("shoebill"), "main");

    private static final float[] BOWED = {1.6F, 0.3F, 0.2F, -0.5F};
    private static final float[] STARING = {0.75F, -0.55F, 0.1F, 0.35F};
    private static final float[] STRIKING = {1.6F, 0.05F, 0.0F, -0.75F};
    private static final float[] FLYING = {0.5F, -1.0F, 0.4F, 0.45F};
    private static final float[] RESTING = {0.35F, -0.75F, 0.45F, 0.55F};

    public ShoebillModel(ModelPart root) {
        super(root, 3, 8.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -5.3F, -6.4F, 11.0F, 10.0F, 12.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(68, 0).addBox(-4.5F, -6.35F, -5.5F, 9.0F, 2.0F, 13.0F, new CubeDeformation(-0.3F, -0.45F, -0.3F))
                        .texOffs(44, 35).addBox(-4.5F, 3.75F, -5.2F, 9.0F, 2.0F, 10.0F, new CubeDeformation(-0.3F, -0.45F, 0.0F))
                        .texOffs(24, 48).addBox(-4.5F, -4.2F, -8.8F, 9.0F, 8.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(62, 60).addBox(-3.5F, -3.5F, -10.05F, 7.0F, 6.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.05F))
                        .texOffs(82, 35).addBox(-4.5F, -4.7F, 5.0F, 9.0F, 8.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                PartPose.offset(0.0F, -2.6F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-3.0F, -5.8F, -3.1F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -5.4F, 0.6F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(108, 35).addBox(-2.5F, -4.6F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition neck3 = neck2.addOrReplaceChild("neck_3", CubeListBuilder.create()
                        .texOffs(66, 48).addBox(-2.5F, -4.3F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, -3.8F, 0.0F));
        PartDefinition head = neck3.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 35).addBox(-3.0F, -5.2F, -3.4F, 6.0F, 6.0F, 7.0F, new CubeDeformation(0.0F, -0.2F, -0.4F))
                        .texOffs(74, 16).addBox(-2.5F, -5.7F, -2.3F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F))
                        .texOffs(42, 60).addBox(-2.5F, -3.6F, -7.3F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(22, 69).addBox(-3.0F, -3.3F, -10.5F, 6.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F))
                        .texOffs(104, 69).addBox(-2.5F, -2.9F, -11.9F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(0, 60).addBox(-1.0F, -4.0F, -10.7F, 2.0F, 1.0F, 8.0F, new CubeDeformation(-0.3F, -0.1F, -0.1F))
                        .texOffs(120, 8).addBox(-1.0F, -2.7F, -12.8F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.3F, -0.1F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, 0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 69).addBox(-3.0F, -0.3F, -4.5775F, 6.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, -0.2225F))
                        .texOffs(94, 16).addBox(-3.0F, -0.3775F, -7.9F, 6.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.4225F, -0.145F))
                        .texOffs(84, 76).addBox(-2.0F, -0.05F, -9.1F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.05F, -0.4F))
                        .texOffs(100, 48).addBox(-3.0F, -0.6475F, -7.9F, 6.0F, 1.0F, 8.0F, new CubeDeformation(-0.3F, -0.2975F, -0.3F)),
                PartPose.offset(0.0F, -0.9F, -2.6F));
        head.addOrReplaceChild("crest_0", CubeListBuilder.create()
                        .texOffs(118, 69).addBox(-0.5F, -0.5F, -0.08F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.15F, -0.08F)),
                PartPose.offsetAndRotation(-1.4F, -4.6F, 2.6F, -0.5F, -0.308F, 0.0F));
        head.addOrReplaceChild("crest_1", CubeListBuilder.create()
                        .texOffs(84, 69).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.15F, -0.4F)),
                PartPose.offsetAndRotation(-0.5F, -4.6F, 2.6F, -0.6F, -0.11F, 0.0F));
        head.addOrReplaceChild("crest_2", CubeListBuilder.create()
                        .texOffs(94, 69).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.15F, -0.4F)),
                PartPose.offsetAndRotation(0.5F, -4.6F, 2.6F, -0.5F, 0.11F, 0.0F));
        head.addOrReplaceChild("crest_3", CubeListBuilder.create()
                        .texOffs(60, 76).addBox(-0.5F, -0.5F, -0.08F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.15F, -0.08F)),
                PartPose.offsetAndRotation(1.4F, -4.6F, 2.6F, -0.6F, 0.308F, 0.0F));
        neck1.addOrReplaceChild("plume_0", CubeListBuilder.create()
                        .texOffs(120, 22).addBox(-0.5F, -0.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.0F, -0.1F)),
                PartPose.offsetAndRotation(-1.6F, -2.2F, -2.6F, -0.52F, 0.0F, 0.0F));
        neck1.addOrReplaceChild("plume_1", CubeListBuilder.create()
                        .texOffs(116, 22).addBox(-0.5F, -0.2F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.2F, -2.6F, -0.52F, 0.0F, 0.0F));
        neck1.addOrReplaceChild("plume_2", CubeListBuilder.create()
                        .texOffs(124, 22).addBox(-0.5F, -0.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.0F, -0.1F)),
                PartPose.offsetAndRotation(1.6F, -2.2F, -2.6F, -0.52F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(20, 60).addBox(-3.0F, -1.45F, -0.2F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.35F, -0.2F))
                        .texOffs(68, 69).addBox(-2.5F, -0.9F, 4.1F, 5.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.2F, 7.8F, -0.3F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 0).addBox(left ? -0.6F : -1.4F, -0.2F, 0.0F, 2.0F, 7.0F, 9.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                            .texOffs(26, 35).addBox(left ? -0.65F : -1.35F, 1.3F, 6.7F, 2.0F, 6.0F, 7.0F, new CubeDeformation(-0.35F, -0.1F, -0.3F))
                            .texOffs(86, 48).addBox(left ? -0.25F : -0.75F, 3.0F, 11.4F, 1.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(5.0F * out, -5.0F, -6.0F, -0.12F, 0.05F * out, -0.04F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 76).addBox(left ? 0.0F : -15.0F, -1.0F, -0.7F, 15.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.15F, 0.0F))
                            .texOffs(80, 60).addBox(left ? 0.0F : -15.0F, -0.5F, 1.125F, 15.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, -0.12F, -0.075F))
                            .texOffs(60, 22).addBox(left ? 0.0F : -15.0F, 0.0F, 0.0F, 15.0F, 0.0F, 13.0F),
                    PartPose.offset(4.8F * out, -4.4F, -5.2F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 76).addBox(left ? -0.23F : -10.77F, -1.0F, -0.7F, 11.0F, 2.0F, 2.0F, new CubeDeformation(-0.23F, -0.32F, -0.2F))
                            .texOffs(46, 16).addBox(left ? -0.25F : -8.75F, -0.5F, 0.84F, 9.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F, -0.2F, -0.16F))
                            .texOffs(0, 22).addBox(left ? 0.0F : -17.0F, 0.0F, 0.0F, 17.0F, 0.0F, 13.0F),
                    PartPose.offset(15.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 48).addBox(-2.0F, -3.3F, -2.5F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                            .texOffs(114, 16).addBox(-1.5F, 2.1F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.284F, -0.3F, -0.092F))
                            .texOffs(120, 0).addBox(-1.0F, 4.4F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.25F, 0.0F, -0.25F)),
                    PartPose.offset(2.7F * out, 2.2F, 0.4F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(-1.0F, -0.35F, -1.0F, 2.0F, 12.0F, 2.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F))
                            .texOffs(68, 76).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                    PartPose.offset(0.0F, 10.4F, 0.0F));
            PartDefinition foot = shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 69).addBox(-0.5F, -0.475F, -5.45F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.08F, -0.175F, -0.25F)),
                    PartPose.offset(0.0F, 11.3F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 29).addBox(-0.5F, -0.5325F, -4.792F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.2225F, -0.008F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 69).addBox(-0.5F, -0.5325F, -4.792F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.2675F, -0.008F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 76).addBox(-0.5F, -0.5325F, -2.57F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.3125F, -0.23F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** It flies with its neck drawn in, like a heron, not stretched out like a stork. */
    @Override
    protected void fly(ShoebillEntity shoebill, float spread, float age, float pitch) {
        float beat = Mth.sin(age * 0.3F) * beating(age, 0.05F);
        wings(spread, 0.1F + beat * 0.42F, Mth.sin(age * 0.3F - 0.9F) * 0.26F);
        body.y -= beat;
        body.xRot = pitch * 0.35F * spread;
        neck(spread, FLYING);
        trail(spread, 1.5F);
    }

    @Override
    protected void stand(ShoebillEntity shoebill, float step, float moving, float age, float yaw, float pitch) {
        stepping(step, moving);
        float at = shoebill.actionTicks(partialTick);
        float into = into(shoebill, 14.0F);
        switch (shoebill.getAction()) {
            case BOWING -> {
                float down = during(at, 0.0F, ShoebillEntity.BOW_TIME);
                neck(down, BOWED);
                body.xRot = 0.3F * down;
                head.yRot = Mth.sin(at * 0.55F) * 0.35F * down;
                jaw.xRot += (0.08F + 0.08F * Mth.sin(at * 2.2F)) * down;
            }
            case STARING -> {
                neck(into, STARING);
                look(yaw, pitch);
            }
            case STRIKING -> {
                // Down in a blink, and up again slowly.
                float down = (float) (Mth.smoothstep(Mth.clamp((at - 2.0F) / 4.0F, 0.0F, 1.0F)) * Mth.smoothstep(Mth.clamp((ShoebillEntity.STRIKE_TIME - at) / 9.0F, 0.0F, 1.0F)));
                neck(down, STRIKING);
                body.xRot = 0.8F * down;
                jaw.xRot += 0.5F * down * Mth.clamp((9.0F - at) / 3.0F, 0.0F, 1.0F);
                show(down > 0.05F);
                if (down > 0.05F) {
                    wings(down * 0.9F, 0.6F, 0.1F);
                }
            }
            case RESTING -> {
                neck(into, RESTING);
                body.y += Mth.sin(age * 0.05F) * 0.12F;
            }
            default -> {
                nod(step, moving * 0.5F);
                look(yaw, pitch);
            }
        }
    }
}
