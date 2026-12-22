package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wetland.CormorantEntity;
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
 * A cormorant: a dark bird bolt upright on webbed feet, with a hooked bill and a bare yellow chin. It swims low in the water, dives with
 * its neck stretched out, and stands with its wings hung open to dry. Texture 128x128.
 */
public class CormorantModel extends MarshBirdModel<CormorantEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("cormorant"), "main");

    private static final float[] AFLOAT = {0.5F, -0.5F, 0.05F, 0.15F, -0.3F};
    private static final float[] UNDER = {1.35F, 0.05F, 0.05F, 0.0F, -1.4F};
    private static final float[] DRYING = {0.45F, -0.5F, 0.1F, 0.45F, -0.1F};
    private static final float[] FLYING = {1.2F, 0.05F, 0.1F, 0.1F, -1.45F};
    private static final float[] RESTING = {0.3F, -0.9F, -0.9F, -1.0F, -1.9F};
    private static final float UPRIGHT = -0.42F;

    private final ModelPart rightTuft;
    private final ModelPart leftTuft;

    public CormorantModel(ModelPart root) {
        super(root, 4, 6.0F);
        this.rightTuft = head.getChild("tuft_0");
        this.leftTuft = head.getChild("tuft_1");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.6F, -5.4F, 8.0F, 8.0F, 11.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(58, 0).addBox(-3.0F, -5.1F, -4.4F, 6.0F, 1.0F, 12.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(94, 0).addBox(-3.0F, 2.35F, -5.0F, 6.0F, 2.0F, 10.0F, new CubeDeformation(0.0F, -0.45F, 0.0F))
                        .texOffs(92, 19).addBox(-3.5F, -3.9225F, -7.0F, 7.0F, 7.0F, 2.0F, new CubeDeformation(-0.4F, -0.1225F, 0.0F))
                        .texOffs(66, 41).addBox(-2.5F, -3.0F, -8.35F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.35F))
                        .texOffs(60, 14).addBox(-3.0F, 1.6F, -7.2F, 6.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(0, 19).addBox(-4.0F, 0.2F, -5.2F, 8.0F, 3.0F, 10.0F, new CubeDeformation(-0.28F, -0.2F, 0.0F))
                        .texOffs(52, 19).addBox(-3.0F, -4.0F, 4.9F, 6.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 14.2F, 0.0F, -0.42F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(110, 19).addBox(-2.0F, -4.1F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.2F))
                        .texOffs(98, 32).addBox(-2.5F, -2.1F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -5.6F, 0.62F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(0, 41).addBox(-1.5F, -4.1F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, -0.55F, 0.0F, 0.0F));
        PartDefinition neck3 = neck2.addOrReplaceChild("neck_3", CubeListBuilder.create()
                        .texOffs(12, 41).addBox(-1.5F, -4.1F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition neck4 = neck3.addOrReplaceChild("neck_4", CubeListBuilder.create()
                        .texOffs(24, 41).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.35F, -0.4F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -3.4F, 0.0F, 0.45F, 0.0F, 0.0F));
        PartDefinition head = neck4.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(72, 19).addBox(-2.0F, -3.2F, -3.2F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                        .texOffs(78, 14).addBox(-1.5F, -3.65F, -1.9F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.4F, -0.15F, -0.1F))
                        .texOffs(38, 49).addBox(-1.0F, -2.45F, -6.4F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.15F, -0.45F, 0.0F))
                        .texOffs(110, 14).addBox(-1.0F, -1.8975F, -8.8F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, -0.0475F, -0.2F))
                        .texOffs(120, 14).addBox(-1.0F, -1.75F, -9.25F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.45F, -0.05F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.0F, -0.2F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(112, 41).addBox(-1.0F, -0.1F, -4.6F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                        .texOffs(118, 32).addBox(-1.0F, -0.1775F, -6.4F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.45F, -0.2225F, -0.4F))
                        .texOffs(92, 14).addBox(-1.0F, 0.1F, -1.7F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                PartPose.offset(0.0F, -0.9F, -2.4F));
        head.addOrReplaceChild("tuft_0", CubeListBuilder.create()
                        .texOffs(118, 36).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, 0.0F)),
                PartPose.offsetAndRotation(-1.0F, -2.6F, 1.8F, 0.35F, -0.5F, 0.0F));
        head.addOrReplaceChild("tuft_1", CubeListBuilder.create()
                        .texOffs(22, 55).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, 0.0F)),
                PartPose.offsetAndRotation(1.0F, -2.6F, 1.8F, 0.35F, 0.5F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(48, 41).addBox(-2.0F, -0.9F, -0.3F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(0, 49).addBox(-2.5F, -0.4F, 3.8F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.05F, 0.0F))
                        .texOffs(112, 49).addBox(-2.0F, -0.35F, 8.2F, 4.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.15F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, 8.0F, -0.16F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 0).addBox(left ? -0.65F : -1.35F, -0.4F, -0.2F, 2.0F, 6.0F, 8.0F, new CubeDeformation(-0.25F, -0.4F, -0.2F))
                            .texOffs(36, 19).addBox(left ? -0.7F : -1.3F, 0.4775F, 6.0F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.4F, -0.3225F, -0.2F))
                            .texOffs(36, 41).addBox(left ? -0.3F : -0.7F, 2.1F, 10.2F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.05F, -0.1F, -0.2F)),
                    PartPose.offsetAndRotation(3.4F * out, -4.2F, -5.2F, -0.03F, 0.05F * out, -0.06F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 49).addBox(left ? 0.0F : -11.0F, -1.0F, -0.7F, 11.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(80, 41).addBox(left ? 0.0F : -11.0F, -0.5F, 0.725F, 11.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.12F, -0.475F))
                            .texOffs(44, 32).addBox(left ? 0.0F : -11.0F, 0.0F, 0.0F, 11.0F, 0.0F, 9.0F),
                    PartPose.offset(3.2F * out, -3.6F, -4.4F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 55).addBox(left ? -0.47F : -8.53F, -1.0F, -0.7F, 9.0F, 2.0F, 2.0F, new CubeDeformation(-0.47F, -0.44F, -0.2F))
                            .texOffs(38, 14).addBox(left ? -0.25F : -6.75F, -0.5F, 0.62F, 7.0F, 1.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.38F))
                            .texOffs(0, 32).addBox(left ? 0.0F : -13.0F, 0.0F, 0.0F, 13.0F, 0.0F, 9.0F),
                    PartPose.offset(11.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 32).addBox(-1.5F, -4.2F, -1.9F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.3F)),
                    PartPose.offset(2.25F * out, 20.4F, 3.4F));
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 14).addBox(-1.0F, -2.6F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                            .texOffs(20, 49).addBox(-2.0F, -0.575F, -4.3F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.275F, -0.3F))
                            .texOffs(50, 49).addBox(left ? 1.2F : -2.2F, -0.63F, -4.7F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.15F, -0.1F))
                            .texOffs(62, 49).addBox(-0.5F, -0.6525F, -4.7F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.1725F, -0.1F))
                            .texOffs(74, 49).addBox(left ? -2.2F : 1.2F, -0.63F, -4.7F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.15F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 3.4F, 0.0F, 0.0F, -0.14F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Only the double-crested cormorant has a tuft over each eye. */
    @Override
    public void setupAnim(CormorantEntity cormorant, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(cormorant, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean crested = !cormorant.isBaby() && cormorant.getKind().equals(CormorantEntity.DOUBLE_CRESTED);
        rightTuft.visible = crested;
        leftTuft.visible = crested;
    }

    @Override
    protected float stride() {
        return 1.1F;
    }

    /** Lies its body along the water or the air, {@code much} of the way from standing up. */
    private void level(float much, float slope, float drop) {
        body.xRot = Mth.lerp(much, UPRIGHT, slope);
        body.y += drop * much;
    }

    @Override
    protected void fly(CormorantEntity cormorant, float spread, float age, float pitch) {
        float beat = Mth.sin(age * 0.62F);
        wings(spread, 0.12F + beat * 0.5F, -0.08F + Mth.sin(age * 0.62F - 0.9F) * 0.35F);
        level(spread, 0.05F + pitch * 0.35F, -beat * 0.6F);
        neck(spread, FLYING);
        trail(spread, 1.5F);
        feet(spread, 1.35F);
        rightLeg.y -= 3.0F * spread;
        leftLeg.y -= 3.0F * spread;
    }

    @Override
    protected void stand(CormorantEntity cormorant, float step, float moving, float age, float yaw, float pitch) {
        float into = into(cormorant, 12.0F);
        if (cormorant.getAction() == MarshBird.Action.DRYING) {
            show(true);
            float shake = Math.max(0.0F, 1.0F - cormorant.actionTicks(partialTick) / 40.0F) + Math.max(0.0F, Mth.sin(age * 0.05F) - 0.85F) * 4.0F;
            float flap = Mth.sin(age * 1.1F) * 0.22F * shake;
            wings(into, 0.12F + flap, -0.1F + flap);
            rightWing.xRot = -0.65F * into;
            leftWing.xRot = -0.65F * into;
            rightWing.yRot = 0.25F * into;
            leftWing.yRot = -0.25F * into;
            rightTip.yRot = -0.45F * into;
            leftTip.yRot = 0.45F * into;
            body.xRot -= 0.33F * into;
            neck(into, DRYING);
            head.yRot = Mth.sin(age * 0.035F) * 0.6F * into;
        } else if (cormorant.isInWater() && !cormorant.isPassenger()) {
            boolean under = cormorant.getAction() == MarshBird.Action.SWIMMING;
            level(1.0F, under ? 0.05F : -0.05F, 3.0F);
            neck(1.0F, under ? UNDER : AFLOAT);
            paddle(age, under ? 0.45F : 0.12F, under ? 1.2F : 0.5F, under ? 1.2F : 0.6F);
            if (!under) {
                look(yaw, pitch);
            } else {
                body.xRot += pitch * 0.8F;
            }
        } else if (cormorant.getAction() == MarshBird.Action.RESTING) {
            neck(into, RESTING);
            head.yRot = Mth.PI * into;
        } else {
            // It waddles.
            body.zRot = Mth.cos(step) * 0.12F * moving;
            nod(step, moving);
            look(yaw, pitch);
        }
    }
}
