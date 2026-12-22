package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.showybird.KookaburraEntity;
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
 * A kookaburra: a big square head, a dark stripe through its eye and a bill like a pair of tongs, on not much of a body. It throws its
 * head back to laugh with its tail cocked up, and swings its dinner from side to side against its perch. Texture 128x64.
 */
public class KookaburraModel extends LandBirdModel<KookaburraEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("kookaburra"), "main");

    private static final float[] FLYING = {1.1F, -1.1F};
    private static final float[] PICKING = {1.4F, -0.05F};
    private static final float[] NAPPING = {0.6F, 0.3F};

    private final ModelPart tuft;

    public KookaburraModel(ModelPart root) {
        super(root, 1, 7.5F);
        this.tuft = head.getChild("tuft");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -4.1F, -4.6F, 7.0F, 8.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(76, 0).addBox(-3.0F, -4.5F, -4.1F, 6.0F, 1.0F, 10.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(0, 17).addBox(-3.0F, 3.35F, -4.3F, 6.0F, 1.0F, 8.0F, new CubeDeformation(-0.1F, -0.05F, -0.3F))
                        .texOffs(108, 26).addBox(-3.0F, -3.1F, -6.1F, 6.0F, 6.0F, 2.0F, new CubeDeformation(-0.1F))
                        .texOffs(54, 26).addBox(-3.0F, -3.2F, 3.8F, 6.0F, 5.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 14.6F, 0.6F, -0.72F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(54, 17).addBox(-3.0F, -2.8F, -2.5F, 6.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, -4.4F, 0.72F, 0.0F, 0.0F));
        PartDefinition head = neck1.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-3.0F, -4.5F, -3.4F, 6.0F, 6.0F, 7.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(0, 34).addBox(-2.5F, -5.2F, -2.6225F, 5.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.0225F))
                        .texOffs(114, 17).addBox(-2.5F, -4.2F, 2.9F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F)),
                PartPose.offset(0.0F, -2.2F, 0.0F));
        PartDefinition bill = head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(72, 26).addBox(-1.5F, -1.05F, -5.3F, 3.0F, 2.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.3F)),
                PartPose.offset(0.0F, -1.3F, -3.2F));
        bill.addOrReplaceChild("bill_tip", CubeListBuilder.create()
                        .texOffs(94, 34).addBox(-1.0F, -0.85F, -2.65F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.1F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(90, 26).addBox(-1.5F, -0.4F, -5.6F, 3.0F, 2.0F, 6.0F, new CubeDeformation(-0.25F, -0.4F, -0.2F))
                        .texOffs(104, 34).addBox(-1.0F, -0.08F, -7.2F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, -0.3F, -3.0F));
        head.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(80, 34).addBox(-2.0F, -0.9F, -0.3F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, 3.2F, 0.32F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(34, 26).addBox(-2.0F, -1.0F, -0.3F, 4.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                        .texOffs(28, 17).addBox(-2.5F, -0.4F, 3.7F, 5.0F, 1.0F, 8.0F, new CubeDeformation(-0.4F, -0.15F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, 5.8F, 0.16F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 0).addBox(left ? -0.7F : -1.3F, 0.0F, -0.1F, 2.0F, 5.0F, 7.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F))
                            .texOffs(108, 0).addBox(left ? -0.7F : -1.3F, 0.9775F, 5.6F, 2.0F, 4.0F, 5.0F, new CubeDeformation(-0.35F, -0.0225F, 0.0F))
                            .texOffs(34, 34).addBox(left ? -0.2F : -0.8F, 1.9F, 9.5F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(3.3F * out, -3.4F, -4.2F, -0.05F, 0.05F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 13).addBox(left ? 0.0F : -9.0F, -1.0F, -0.7F, 9.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(54, 34).addBox(left ? 0.0F : -9.0F, -0.5F, 1.0F, 9.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.12F, -0.2F))
                            .texOffs(0, 26).addBox(left ? 0.0F : -9.0F, 0.0F, 0.0F, 9.0F, 0.0F, 8.0F),
                    PartPose.offset(3.1F * out, -3.2F, -3.8F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 13).addBox(left ? -0.09F : -6.91F, -1.0F, -0.7F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.09F, -0.44F, -0.2F))
                            .texOffs(72, 13).addBox(left ? -0.25F : -5.75F, -0.5F, 0.94F, 6.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.2F, -0.06F))
                            .texOffs(76, 17).addBox(left ? 0.0F : -11.0F, 0.0F, 0.0F, 11.0F, 0.0F, 8.0F),
                    PartPose.offset(9.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 34).addBox(-1.5F, -2.19F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F))
                            .texOffs(44, 34).addBox(-1.0F, 0.865F, -1.5F, 2.0F, 3.0F, 3.0F, new CubeDeformation(-0.116F, -0.465F, -0.48F)),
                    PartPose.offset(1.9F * out, 19.4F, 0.8F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 13).addBox(-1.0F, -1.85F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.15F, -0.4F)),
                    PartPose.offset(0.0F, 4.5F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 13).addBox(-0.5F, -0.76F, -2.55F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.185F, -0.25F))
                            .texOffs(122, 3).addBox(-0.5F, -0.67F, -3.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 13).addBox(-0.5F, -0.76F, -2.775F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.14F, -0.025F))
                            .texOffs(122, 5).addBox(-0.5F, -0.67F, -3.65F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 13).addBox(-0.5F, -0.7825F, -2.55F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.2525F, -0.25F))
                            .texOffs(122, 7).addBox(-0.5F, -0.67F, -3.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 0).addBox(-0.5F, -0.7825F, -1.7125F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.08F, -0.2975F, -0.0875F))
                            .texOffs(108, 9).addBox(-0.5F, -0.67F, -2.525F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected float[] flying() {
        return FLYING;
    }

    @Override
    protected float[] picking() {
        return PICKING;
    }

    @Override
    protected float[] napping() {
        return NAPPING;
    }

    @Override
    protected float pace() {
        return 0.8F;
    }

    @Override
    protected void act(KookaburraEntity bird, float into, float at, float age, float yaw, float pitch) {
        switch (bird.getAction()) {
            case CALLING -> {
                // It starts with a chuckle, throws its head right back, and shakes all over.
                float laugh = swell(at, KookaburraEntity.LAUGH_TIME, 16.0F);
                float ha = Mth.abs(Mth.sin(at * 0.75F));
                neck[0].xRot -= 0.2F * laugh;
                head.xRot -= (0.95F + 0.08F * ha) * laugh;
                jaw.xRot += (0.3F + 0.32F * ha) * laugh;
                tail.xRot += (0.6F + 0.2F * ha) * laugh;
                body.y -= 0.3F * ha * laugh;
                tuft.xRot += 0.4F * laugh;
            }
            case WHACKING -> {
                // Up on one side, over its head and down on the other.
                float blow = at / KookaburraEntity.WHACK_EVERY;
                float side = Mth.cos(blow * Mth.PI);
                float lift = 1.0F - Mth.square(side);
                body.zRot = 0.18F * side * into;
                neck[0].yRot = 0.75F * side * into;
                neck[0].xRot += (0.55F - 0.75F * lift) * into;
                head.yRot = 0.45F * side * into;
                head.xRot += (0.35F - 0.55F * lift) * into;
                head.zRot = 0.35F * side * into;
            }
            default -> super.act(bird, into, at, age, yaw, pitch);
        }
    }
}
