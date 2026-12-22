package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.showybird.CockatooEntity;
import io.github.reiko45.reikosfarming.showybird.LandBird;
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
 * A cockatoo, with a crest of five long feathers that lies back along its head till something excites it, and then goes up like a fan. To
 * music it bobs, sways, and stamps its feet. Texture 128x64.
 */
public class CockatooModel extends LandBirdModel<CockatooEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("cockatoo"), "main");

    private static final float[] FLYING = {1.1F, -1.05F};
    private static final float[] PICKING = {1.55F, 0.1F};
    private static final float[] NAPPING = {0.7F, 0.35F};
    /** How far each feather of its crest goes up, from the front one back. */
    private static final float[] CREST = {1.75F, 1.35F, 1.0F, 0.65F, 0.35F};

    private final ModelPart[] crest = new ModelPart[CREST.length];

    public CockatooModel(ModelPart root) {
        super(root, 1, 4.0F);
        for (int i = 0; i < crest.length; i++) {
            crest[i] = head.getChild("crest_" + (i + 1));
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -4.1F, -5.1F, 7.0F, 8.0F, 10.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                        .texOffs(52, 0).addBox(-3.0F, -4.5F, -4.2F, 6.0F, 1.0F, 10.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F))
                        .texOffs(82, 18).addBox(-3.0F, 3.35F, -4.2F, 6.0F, 1.0F, 8.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(52, 27).addBox(-3.0F, -3.1F, -6.3F, 6.0F, 6.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F))
                        .texOffs(110, 18).addBox(-3.0F, -3.6F, 4.1F, 6.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 14.2F, 0.6F, -0.86F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-2.5F, -2.7F, -2.4F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -4.6F, 0.86F, 0.0F, 0.0F));
        PartDefinition head = neck1.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(84, 0).addBox(-2.5F, -3.2F, -3.1F, 5.0F, 5.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(48, 36).addBox(-2.0F, -3.0F, 2.0F, 4.0F, 5.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.4F))
                        .texOffs(56, 13).addBox(-2.0F, -3.75F, -2.2F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.15F, 0.0F))
                        .texOffs(118, 27).addBox(-2.9775F, -1.0225F, -2.4F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.2225F, -0.2225F, -0.4F))
                        .texOffs(60, 36).addBox(1.9775F, -1.0225F, -2.4F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.2225F, -0.2225F, -0.4F)),
                PartPose.offset(0.0F, -2.0F, 0.0F));
        PartDefinition bill = head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(100, 36).addBox(-1.5F, -0.9F, -2.4F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, -2.7F, 0.42F, 0.0F, 0.0F));
        bill.addOrReplaceChild("bill_tip", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-1.0F, -1.0F, -1.35F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.3F, -0.05F))
                        .texOffs(122, 9).addBox(-0.5F, 0.1F, -1.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.7F, -1.9F, 0.75F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(8, 43).addBox(-1.0F, -0.95F, -1.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.25F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, -2.6F, 0.1F, 0.0F, 0.0F));
        head.addOrReplaceChild("crest_1", CubeListBuilder.create()
                        .texOffs(18, 36).addBox(-1.0F, -0.5F, -0.2F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                        .texOffs(122, 0).addBox(-0.5F, -0.7F, 4.1F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, -2.6F, -0.25F, 0.0F, 0.0F));
        head.addOrReplaceChild("crest_2", CubeListBuilder.create()
                        .texOffs(34, 27).addBox(-1.0F, -0.5F, -0.2F, 2.0F, 1.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F))
                        .texOffs(122, 3).addBox(-0.5F, -0.7F, 5.1F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -3.35F, -1.5F, -0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("crest_3", CubeListBuilder.create()
                        .texOffs(68, 27).addBox(-0.5F, -0.5F, -0.2F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.0F, -0.2F, -0.2F))
                        .texOffs(122, 6).addBox(-0.5F, -0.7F, 5.1F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.25F, -0.3F)),
                PartPose.offset(0.0F, -3.35F, -0.4F));
        head.addOrReplaceChild("crest_4", CubeListBuilder.create()
                        .texOffs(34, 36).addBox(-0.5F, -0.5F, -0.2F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(48, 43).addBox(-0.5F, -0.7F, 4.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.7F, 0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("crest_5", CubeListBuilder.create()
                        .texOffs(112, 36).addBox(-0.5F, -0.5F, -0.3F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(54, 43).addBox(-0.5F, -0.7F, 3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.145F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.9F, 1.7F, 0.25F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 36).addBox(-2.0F, -1.0F, 0.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(96, 27).addBox(-2.5F, -0.4F, 3.4F, 5.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F, -0.15F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 6.0F, 0.2F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 0).addBox(left ? -0.7F : -1.3F, -0.4F, -0.1F, 2.0F, 6.0F, 7.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F))
                            .texOffs(106, 0).addBox(left ? -0.7F : -1.3F, 0.7F, 5.6F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.35F, -0.3F, -0.2F))
                            .texOffs(84, 27).addBox(left ? -0.2F : -0.8F, 2.1F, 10.3F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.05F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(3.2F * out, -3.4F, -4.4F, -0.05F, 0.06F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 13).addBox(left ? 0.0F : -10.0F, -1.0F, -0.7F, 10.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(70, 36).addBox(left ? 0.0F : -10.0F, -0.5F, 0.725F, 10.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.12F, -0.475F))
                            .texOffs(44, 18).addBox(left ? 0.0F : -10.0F, 0.0F, 0.0F, 10.0F, 0.0F, 9.0F),
                    PartPose.offset(3.0F * out, -3.2F, -4.0F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 13).addBox(left ? -0.47F : -8.53F, -1.0F, -0.7F, 9.0F, 2.0F, 2.0F, new CubeDeformation(-0.47F, -0.44F, -0.2F))
                            .texOffs(34, 13).addBox(left ? -0.25F : -6.75F, -0.5F, 0.62F, 7.0F, 1.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.38F))
                            .texOffs(0, 18).addBox(left ? 0.0F : -13.0F, 0.0F, 0.0F, 13.0F, 0.0F, 9.0F),
                    PartPose.offset(10.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 27).addBox(-1.5F, -2.71F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.05F, -0.4F, -0.3F))
                            .texOffs(72, 13).addBox(-1.0F, 1.435F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.014F, -0.035F, -0.344F)),
                    PartPose.offset(1.9F * out, 19.2F, 1.2F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 43).addBox(-1.0F, -1.95F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.05F, -0.35F)),
                    PartPose.offset(0.0F, 4.7F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 43).addBox(-0.5F, -0.76F, -2.75F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.14F, -0.05F))
                            .texOffs(52, 11).addBox(-0.5F, -0.67F, -3.6F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.38F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 43).addBox(-0.5F, -0.76F, -2.642F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.185F, -0.158F))
                            .texOffs(56, 11).addBox(-0.5F, -0.67F, -3.384F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.38F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back_out", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 43).addBox(-0.5F, -0.7825F, -2.4125F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.2525F, -0.3875F))
                            .texOffs(60, 11).addBox(-0.5F, -0.67F, -2.925F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.6916F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back_in", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 43).addBox(-0.5F, -0.7825F, -1.71F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.08F, -0.2975F, -0.09F))
                            .texOffs(64, 11).addBox(-0.5F, -0.67F, -2.52F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.5916F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(CockatooEntity bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(bird, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float up = bird.crest(partialTick);
        for (int i = 0; i < crest.length; i++) {
            crest[i].xRot += CREST[i] * up;
        }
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
        return 0.75F;
    }

    /** Down with its head on the beat, a sway to one side and then the other, and up with a foot; every so often its wings go too. */
    @Override
    protected void act(CockatooEntity bird, float into, float at, float age, float yaw, float pitch) {
        if (bird.getAction() != LandBird.Action.DANCING) {
            super.act(bird, into, at, age, yaw, pitch);
            return;
        }
        float beat = Mth.abs(Mth.sin(at * 0.314F));
        float sway = Mth.sin(at * 0.157F);
        look(yaw, pitch);
        neck[0].xRot += (0.55F * beat - 0.15F) * into;
        head.xRot += (0.35F * beat - 0.2F) * into;
        head.zRot = 0.35F * sway * into;
        body.y += (1.1F * beat - 0.3F) * into;
        body.zRot = 0.2F * sway * into;
        body.xRot -= 0.1F * into;
        rightLeg.xRot = -Math.max(0.0F, sway) * 0.8F * into;
        leftLeg.xRot = -Math.max(0.0F, -sway) * 0.8F * into;
        rightLeg.y -= Math.max(0.0F, sway) * 1.6F * into;
        leftLeg.y -= Math.max(0.0F, -sway) * 1.6F * into;
        float fling = Mth.clamp((Mth.sin(at * 0.0393F) - 0.55F) * 5.0F, 0.0F, 1.0F) * into;
        if (fling > 0.05F) {
            show(true);
            wings(fling, 0.75F * fling + 0.25F * beat, 0.1F);
        }
        jaw.xRot += 0.18F * beat * into;
    }
}
