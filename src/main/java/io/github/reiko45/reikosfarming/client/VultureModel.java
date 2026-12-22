package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cleanup.VultureEntity;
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
 * A vulture: hunched, with a bald head, a neck in three joints that comes up out of a ruff, and wings a long way across with fingers at
 * the ends, held in a shallow V as it circles. The lappet-faced vulture has folds of skin down its cheeks, and the king vulture an orange
 * wattle on its bill. Texture 256x128.
 */
public class VultureModel extends LandBirdModel<VultureEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("vulture"), "main");

    private static final float[] FLYING = {1.7F, 0.15F, -0.35F, -1.2F};
    private static final float[] PICKING = {1.85F, 0.35F, 0.1F, -0.6F};
    private static final float[] NAPPING = {1.5F, 0.45F, -0.9F, 0.2F};

    private final ModelPart lappets;
    private final ModelPart caruncle;

    public VultureModel(ModelPart root) {
        super(root, 3, 7.0F);
        this.lappets = head.getChild("lappets");
        this.caruncle = head.getChild("caruncle");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -5.4F, -7.0F, 10.0F, 10.0F, 14.0F)
                        .texOffs(72, 0).addBox(-4.0F, -6.7F, -6.0F, 8.0F, 2.0F, 14.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(210, 0).addBox(-4.0F, 4.0F, -5.7F, 8.0F, 2.0F, 11.0F, new CubeDeformation(0.0F, -0.4F, -0.3F))
                        .texOffs(100, 24).addBox(-4.5F, -4.4F, -9.2F, 9.0F, 8.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F))
                        .texOffs(124, 24).addBox(-4.0F, -5.0F, 6.4F, 8.0F, 8.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 11.4F, 0.6F, -0.62F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(146, 24).addBox(-3.0F, -4.3F, -2.5F, 6.0F, 6.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.8F, -7.0F, 1.15F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(188, 24).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, -0.2F, 0.15F, 0.0F, 0.0F));
        PartDefinition neck3 = neck2.addOrReplaceChild("neck_3", CubeListBuilder.create()
                        .texOffs(234, 24).addBox(-1.5F, -5.1F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition head = neck3.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(168, 24).addBox(-2.0F, -2.75F, -3.2F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.05F, -0.3F))
                        .texOffs(48, 19).addBox(-2.0F, -3.3F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.4F, -0.1F, 0.0F))
                        .texOffs(204, 19).addBox(-1.5F, -2.2F, 2.15F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                        .texOffs(212, 19).addBox(-2.55F, -2.7F, -2.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.2F, -0.2F))
                        .texOffs(220, 19).addBox(1.55F, -2.7F, -2.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, -4.4F, -0.2F));
        PartDefinition bill = head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(188, 38).addBox(-1.0F, -1.0F, -3.4F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(184, 19).addBox(-1.5F, -1.1F, -1.45F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -1.1F, -2.7F, 0.1F, 0.0F, 0.0F));
        bill.addOrReplaceChild("bill_tip", CubeListBuilder.create()
                        .texOffs(228, 19).addBox(-1.0F, -0.95F, -1.7F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.25F, 0.0F))
                        .texOffs(72, 16).addBox(-0.5F, -0.15F, -2.05F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.35F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, -2.9F, 0.6F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(194, 19).addBox(-1.0F, -0.25F, -2.75F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.05F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, -2.5F, 0.08F, 0.0F, 0.0F));
        head.addOrReplaceChild("lappets", CubeListBuilder.create()
                        .texOffs(248, 0).addBox(-2.9F, -1.2F, -0.9F, 1.0F, 4.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, -0.3F))
                        .texOffs(246, 24).addBox(1.9F, -1.2F, -0.9F, 1.0F, 4.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, -0.3F))
                        .texOffs(172, 19).addBox(-2.0F, -3.8F, 1.1F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("caruncle", CubeListBuilder.create()
                        .texOffs(236, 19).addBox(-1.0F, -1.65F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.45F, -0.15F, -0.4F))
                        .texOffs(210, 13).addBox(-0.6F, -0.9F, -1.25F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, 0.0F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -1.9F, -3.2F, 0.2F, 0.0F, 0.25F));
        PartDefinition ruff = neck1.addOrReplaceChild("ruff", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-3.0F, -1.9F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, -0.1F))
                        .texOffs(204, 24).addBox(-4.0F, -0.5F, -3.5F, 8.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.1F, 0.0F, 0.0F));
        ruff.addOrReplaceChild("ruff_back", CubeListBuilder.create()
                        .texOffs(64, 19).addBox(-3.0F, -1.8F, -0.8F, 6.0F, 3.0F, 2.0F, new CubeDeformation(-0.445F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, 2.6F, -0.45F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(74, 38).addBox(-3.0F, -0.95F, 0.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.25F, 0.0F))
                        .texOffs(148, 38).addBox(-3.5F, -0.4F, 4.4F, 7.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, 8.0F, 0.04F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 0).addBox(left ? -0.6F : -1.4F, -0.4F, 0.0F, 2.0F, 9.0F, 10.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                            .texOffs(190, 0).addBox(left ? -0.65F : -1.35F, 1.4F, 8.2F, 2.0F, 7.0F, 8.0F, new CubeDeformation(-0.15F, 0.0F, -0.2F))
                            .texOffs(64, 24).addBox(left ? -0.65F : -1.35F, 3.2F, 14.6F, 2.0F, 5.0F, 7.0F, new CubeDeformation(-0.35F, -0.2F, -0.4F))
                            .texOffs(98, 38).addBox(left ? -1.0F : -2.0F, -0.9F, 0.6F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(4.8F * out, -5.4F, -7.0F, -0.02F, 0.06F * out, -0.06F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 19).addBox(left ? 0.0F : -18.0F, -1.0F, -0.7F, 18.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                            .texOffs(24, 38).addBox(left ? 0.0F : -18.0F, -0.5F, 0.85F, 18.0F, 1.0F, 7.0F, new CubeDeformation(0.0F, -0.12F, -0.35F))
                            .texOffs(0, 24).addBox(left ? 0.0F : -18.0F, 0.0F, 0.0F, 18.0F, 0.0F, 14.0F),
                    PartPose.offset(4.6F * out, -4.8F, -6.4F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(140, 19).addBox(left ? -0.18F : -13.82F, -1.0F, -0.7F, 14.0F, 2.0F, 2.0F, new CubeDeformation(-0.18F, -0.28F, -0.2F))
                            .texOffs(114, 38).addBox(left ? 0.0F : -11.0F, -0.5F, 0.7F, 11.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                            .texOffs(116, 0).addBox(left ? 0.0F : -22.0F, 0.0F, 0.0F, 22.0F, 0.0F, 15.0F),
                    PartPose.offset(18.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 24).addBox(-2.0F, -3.82F, -2.5F, 4.0F, 7.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                            .texOffs(174, 38).addBox(-1.5F, 2.07F, -2.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.14F, -0.17F, -0.436F)),
                    PartPose.offset(2.8F * out, 16.2F, 1.6F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(248, 7).addBox(-1.0F, -3.7F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F)),
                    PartPose.offset(0.0F, 7.7F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 19).addBox(-0.5F, -0.76F, -3.648F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.08F, -0.185F, -0.152F))
                            .texOffs(216, 13).addBox(-0.5F, -0.67F, -4.396F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(200, 38).addBox(-0.5F, -0.76F, -4.49F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.08F, -0.14F, -0.31F))
                            .texOffs(220, 13).addBox(-0.5F, -0.67F, -5.08F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 19).addBox(-0.5F, -0.7825F, -3.648F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.08F, -0.2525F, -0.152F))
                            .texOffs(224, 13).addBox(-0.5F, -0.67F, -4.396F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(244, 19).addBox(-0.5F, -0.7825F, -2.635F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.2975F, -0.165F))
                            .texOffs(228, 13).addBox(-0.5F, -0.67F, -3.37F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(VultureEntity bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(bird, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        lappets.visible = !bird.isBaby() && bird.getKind().equals(VultureEntity.LAPPET_FACED);
        caruncle.visible = !bird.isBaby() && bird.getKind().equals(VultureEntity.KING);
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
        return 0.34F;
    }

    /** It hardly ever beats its wings: it tilts from side to side and lets the air do the work. */
    @Override
    protected void fly(VultureEntity bird, float spread, float age, float pitch) {
        super.fly(bird, spread, age, pitch);
        float hard = Mth.clamp(Mth.sin(age * 0.021F) * 3.0F - 1.9F, 0.0F, 1.0F);
        if (bird.spread(partialTick) < 0.95F) {
            hard = 1.0F;
        }
        float beat = Mth.sin(age * pace()) * hard;
        wings(spread, 0.24F + beat * 0.4F, 0.08F + Mth.sin(age * pace() - 0.9F) * 0.24F * hard);
        body.zRot = Mth.sin(age * 0.05F) * 0.14F * spread * (1.0F - hard);
    }

    @Override
    protected void act(VultureEntity bird, float into, float at, float age, float yaw, float pitch) {
        switch (bird.getAction()) {
            case SUNNING -> {
                show(true);
                wings(into, 0.1F, 0.02F);
                rightWing.xRot = 1.5F * into;
                leftWing.xRot = 1.5F * into;
                body.xRot -= 0.45F * into;
                neck[0].xRot += 0.3F * into;
                head.yRot = Mth.sin(age * 0.03F) * 0.7F * into;
            }
            case FEASTING -> {
                pick(into, age);
                // It tugs.
                float tug = Math.max(0.0F, Mth.sin(at * 0.22F));
                body.xRot -= 0.18F * tug * into;
                neck[0].xRot -= 0.35F * tug * into;
                head.zRot = Mth.sin(at * 1.1F) * 0.25F * tug * into;
                float mantling = 0.45F * into;
                show(true);
                wings(mantling, -0.25F * into, -0.35F * into);
            }
            default -> super.act(bird, into, at, age, yaw, pitch);
        }
    }
}
