package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wetland.StorkEntity;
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
 * A stork: white (or black) with black wing tips, on red legs, with a long straight red bill. It greets its mate by laying its head right
 * back on its shoulders and clattering its bill, then swinging it over to the front and down. Texture 128x128.
 */
public class StorkModel extends WaderModel<StorkEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("stork"), "main");

    private static final float[] PROBING = {1.95F, 0.1F, 0.0F, -0.05F, -0.8F};
    private static final float[] RESTING = {-0.05F, -0.55F, 0.1F, 0.75F, 0.75F};
    private static final float[] FLYING = {1.5F, 0.0F, 0.05F, 0.0F, -1.5F};
    private static final float[] THROWN_BACK = {-0.25F, -0.75F, -0.8F, -0.75F, -0.55F};
    private static final float[] SWUNG_DOWN = {0.9F, 0.1F, 0.1F, 0.2F, 0.1F};

    public StorkModel(ModelPart root) {
        super(root, 4, 12.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -4.9F, -6.0F, 10.0F, 9.0F, 11.0F, new CubeDeformation(-0.4F, -0.1F, 0.0F))
                        .texOffs(72, 0).addBox(-4.0F, -5.6F, -5.0F, 8.0F, 1.0F, 12.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                        .texOffs(52, 33).addBox(-4.0F, 3.8F, -5.0225F, 8.0F, 1.0F, 10.0F, new CubeDeformation(-0.3F, 0.0F, -0.0225F))
                        .texOffs(24, 45).addBox(-4.0F, -3.8F, -8.4F, 8.0F, 7.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F))
                        .texOffs(0, 55).addBox(-3.0F, -3.0F, -10.25F, 6.0F, 5.0F, 3.0F, new CubeDeformation(-0.245F, 0.0F, -0.45F))
                        .texOffs(88, 33).addBox(-4.0F, -4.4F, 4.3F, 8.0F, 7.0F, 4.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, -3.4F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(82, 20).addBox(-2.5F, -6.7F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F))
                        .texOffs(0, 45).addBox(-3.0F, -4.0225F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F, -0.0225F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -5.6F, 0.66F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, -0.42F, 0.0F, 0.0F));
        PartDefinition neck3 = neck2.addOrReplaceChild("neck_3", CubeListBuilder.create()
                        .texOffs(66, 45).addBox(-1.5F, -5.2F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.05F, -0.2F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -4.8F, 0.0F, -0.22F, 0.0F, 0.0F));
        PartDefinition neck4 = neck3.addOrReplaceChild("neck_4", CubeListBuilder.create()
                        .texOffs(78, 45).addBox(-1.5F, -5.1F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, 0.02F, 0.0F, 0.0F));
        PartDefinition head = neck4.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(46, 45).addBox(-2.0F, -3.4F, -3.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F))
                        .texOffs(42, 15).addBox(-1.5F, -4.0F, -1.9F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(66, 55).addBox(-1.0F, -2.5F, -7.5F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, -0.1F))
                        .texOffs(80, 55).addBox(-1.0F, -2.4225F, -11.9F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.4225F, -0.3F))
                        .texOffs(56, 15).addBox(-0.5F, -1.8F, -15.1F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, 0.0F, -0.2F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(18, 63).addBox(-1.0F, -0.05F, -4.9F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F))
                        .texOffs(32, 63).addBox(-1.0F, -0.1F, -9.2F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.1F, -0.4F))
                        .texOffs(66, 15).addBox(-0.5F, -0.2F, -12.2F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, -0.9F, -2.6F));
        neck2.addOrReplaceChild("ruff", CubeListBuilder.create()
                        .texOffs(18, 55).addBox(-1.5F, -0.3F, -0.5F, 3.0F, 7.0F, 1.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(122, 55).addBox(-1.0F, 5.4F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, -1.6F, -0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(90, 45).addBox(-3.0F, -1.4F, -0.2F, 6.0F, 3.0F, 5.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                        .texOffs(0, 63).addBox(-2.5F, -0.9F, 3.9F, 5.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, 7.0F, -0.3F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 0).addBox(left ? -0.6F : -1.4F, -0.1F, -0.4F, 2.0F, 6.0F, 9.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                            .texOffs(102, 20).addBox(left ? -0.65F : -1.35F, 1.4F, 6.4F, 2.0F, 5.0F, 7.0F, new CubeDeformation(-0.35F, 0.0F, -0.2F))
                            .texOffs(0, 20).addBox(left ? -0.55F : -1.45F, 4.3F, 1.2F, 2.0F, 3.0F, 10.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                            .texOffs(112, 45).addBox(left ? -0.2F : -0.8F, 2.7F, 12.0F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.05F, -0.1F, -0.2F)),
                    PartPose.offsetAndRotation(4.4F * out, -4.6F, -5.8F, -0.1F, 0.06F * out, -0.04F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 15).addBox(left ? 0.0F : -14.0F, -1.0F, -0.7F, 14.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(26, 55).addBox(left ? 0.0F : -14.0F, -0.5F, 0.9F, 14.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, -0.12F, -0.3F))
                            .texOffs(0, 33).addBox(left ? 0.0F : -14.0F, 0.0F, 0.0F, 14.0F, 0.0F, 12.0F),
                    PartPose.offset(4.2F * out, -4.2F, -5.0F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 63).addBox(left ? -0.23F : -10.77F, -1.0F, -0.7F, 11.0F, 2.0F, 2.0F, new CubeDeformation(-0.23F, -0.44F, -0.2F))
                            .texOffs(94, 55).addBox(left ? -0.25F : -8.75F, -0.5F, 0.66F, 9.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F, -0.2F, -0.34F))
                            .texOffs(24, 20).addBox(left ? 0.0F : -17.0F, 0.0F, 0.0F, 17.0F, 0.0F, 12.0F),
                    PartPose.offset(14.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 33).addBox(-2.0F, -3.28F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.35F, -0.2F, 0.0F))
                            .texOffs(46, 63).addBox(-1.5F, 1.94F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.444F, -0.3F, -0.22F))
                            .texOffs(120, 20).addBox(-1.0F, 4.12F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.375F, -0.12F, -0.375F)),
                    PartPose.offset(2.3F * out, 1.6F, 0.4F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 0).addBox(-1.0F, -0.35F, -1.0F, 2.0F, 12.0F, 2.0F, new CubeDeformation(-0.425F, -0.35F, -0.425F))
                            .texOffs(96, 63).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F)),
                    PartPose.offset(0.0F, 11.0F, 0.0F));
            PartDefinition foot = shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 63).addBox(-0.5F, -0.475F, -4.25F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.08F, -0.175F, -0.45F)),
                    PartPose.offset(0.0F, 11.3F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 15).addBox(-0.5F, -0.5325F, -3.648F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.2225F, -0.152F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 15).addBox(-0.5F, -0.5325F, -3.648F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.2675F, -0.152F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 10).addBox(-0.5F, -0.5325F, -1.755F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.3125F, -0.045F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void fly(StorkEntity stork, float spread, float age, float pitch) {
        // It soars, and flaps only now and then.
        float beat = Mth.sin(age * 0.36F) * beating(age, 0.045F);
        wings(spread, 0.12F + beat * 0.45F, 0.05F + Mth.sin(age * 0.36F - 0.9F) * 0.28F * beating(age, 0.045F));
        body.y -= beat;
        body.xRot = pitch * 0.35F * spread;
        neck(spread, FLYING);
        trail(spread, 1.5F);
    }

    @Override
    protected void stand(StorkEntity stork, float step, float moving, float age, float yaw, float pitch) {
        stepping(step, moving);
        float into = into(stork, 14.0F);
        switch (stork.getAction()) {
            case PROBING -> {
                body.xRot = 0.45F * into;
                neck(into, PROBING);
                probe(age, into);
            }
            case STRIKING -> {
                body.xRot = 0.45F * into(stork, 5.0F);
                neck(into(stork, 5.0F), PROBING);
                jaw.xRot += 0.2F;
            }
            case RESTING -> {
                onOneLeg(into, age);
                neck(into, RESTING);
            }
            case CLATTERING -> {
                float at = stork.actionTicks(partialTick);
                float back = during(at, 0.0F, StorkEntity.CLATTER_TIME * 0.62F);
                float down = during(at, StorkEntity.CLATTER_TIME * 0.62F, StorkEntity.CLATTER_TIME + 4.0F);
                neck(back, THROWN_BACK);
                neck(down, SWUNG_DOWN);
                jaw.xRot += (0.09F + 0.09F * Mth.sin(at * 2.4F)) * Math.max(back, down);
                body.xRot = -0.08F * back + 0.12F * down;
            }
            default -> {
                nod(step, moving);
                look(yaw, pitch);
            }
        }
    }
}
