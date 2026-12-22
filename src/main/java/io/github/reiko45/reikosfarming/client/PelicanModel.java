package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.shorebird.PelicanEntity;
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
 * A pelican: a heavy body, a long neck in two joints, and a bill nearly as long as the rest of it, with a pouch under it that fills out
 * with what's in it. It flies with its head laid back on its shoulders, and dives with its wings swept back. Texture 128x128.
 */
public class PelicanModel extends ShoreBirdModel<PelicanEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pelican"), "main");

    private final ModelPart lowerNeck;
    private final ModelPart upperNeck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart pouch;

    public PelicanModel(ModelPart root) {
        super(root);
        this.lowerNeck = body.getChild("lower_neck");
        this.upperNeck = lowerNeck.getChild("upper_neck");
        this.head = upperNeck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.pouch = jaw.getChild("pouch");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-4.5F, -4.0F, -7.0F, 9.0F, 8.0F, 15.0F)
                        .texOffs(0, 52).addBox(-3.5F, -3.2F, -8.5F, 7.0F, 6.0F, 2.0F)
                        .texOffs(18, 52).addBox(-3.0F, -3.4F, 8.0F, 6.0F, 5.0F, 2.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition lowerNeck = body.addOrReplaceChild("lower_neck", CubeListBuilder.create()
                        .texOffs(102, 25).addBox(-2.0F, -7.0F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, -6.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition upperNeck = lowerNeck.addOrReplaceChild("upper_neck", CubeListBuilder.create()
                        .texOffs(20, 41).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -6.4F, 0.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition head = upperNeck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 41).addBox(-2.0F, -3.5F, -3.0F, 4.0F, 5.0F, 6.0F)
                        .texOffs(0, 25).addBox(-1.5F, -1.4F, -18.0F, 3.0F, 1.0F, 15.0F, new CubeDeformation(0.02F))
                        .texOffs(72, 25).addBox(-0.5F, -2.0F, -17.0F, 1.0F, 1.0F, 14.0F)
                        .texOffs(80, 52).addBox(-0.5F, -0.9F, -18.6F, 1.0F, 2.0F, 1.0F)
                        .texOffs(118, 25).addBox(-1.0F, -2.6F, 3.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -6.5F, 0.2F, 0.62F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(36, 25).addBox(-1.5F, 0.0F, -15.0F, 3.0F, 1.0F, 15.0F, new CubeDeformation(-0.05F)),
                PartPose.offset(0.0F, -0.4F, -2.6F));
        jaw.addOrReplaceChild("pouch", CubeListBuilder.create()
                        .texOffs(86, 0).addBox(-1.5F, 0.0F, -13.0F, 3.0F, 4.0F, 13.0F, new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, 0.6F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(58, 52).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -2.8F, 9.5F, -0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_folded_wing", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 7.0F, 18.0F),
                PartPose.offsetAndRotation(-4.4F, -4.2F, -6.0F, -0.04F, -0.03F, 0.0F));
        body.addOrReplaceChild("left_folded_wing", CubeListBuilder.create().mirror()
                        .texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 1.0F, 7.0F, 18.0F),
                PartPose.offsetAndRotation(4.4F, -4.2F, -6.0F, -0.04F, 0.03F, 0.0F));
        PartDefinition rightWing = body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(32, 41).addBox(-13.0F, 0.0F, 0.0F, 13.0F, 0.0F, 10.0F),
                PartPose.offset(-4.4F, -4.2F, -6.0F));
        rightWing.addOrReplaceChild("right_tip", CubeListBuilder.create()
                        .texOffs(78, 41).addBox(-16.0F, 0.0F, 0.0F, 16.0F, 0.0F, 9.0F),
                PartPose.offset(-13.0F, 0.0F, 0.0F));
        PartDefinition leftWing = body.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                        .texOffs(32, 41).addBox(0.0F, 0.0F, 0.0F, 13.0F, 0.0F, 10.0F),
                PartPose.offset(4.4F, -4.2F, -6.0F));
        leftWing.addOrReplaceChild("left_tip", CubeListBuilder.create().mirror()
                        .texOffs(78, 41).addBox(0.0F, 0.0F, 0.0F, 16.0F, 0.0F, 9.0F),
                PartPose.offset(13.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(118, 0).addBox(-1.0F, 0.4F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.15F))
                        .texOffs(34, 52).addBox(-3.0F, 6.3F, -4.5F, 6.0F, 0.0F, 6.0F),
                PartPose.offset(-2.4F, 17.6F, 1.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                        .texOffs(118, 0).addBox(-1.0F, 0.4F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.15F))
                        .texOffs(34, 52).addBox(-3.0F, 6.3F, -4.5F, 6.0F, 0.0F, 6.0F),
                PartPose.offset(2.4F, 17.6F, 1.5F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected float stride() {
        return 0.9F;
    }

    /** Bends its neck and head by this much from how they are at rest. */
    private void neck(float lower, float upper, float tilt) {
        lowerNeck.xRot += lower;
        upperNeck.xRot += upper;
        head.xRot += tilt;
    }

    @Override
    protected void fly(PelicanEntity pelican, float spread, float age, float pitch) {
        fill(pelican, 0.0F);
        if (pelican.getAction() == PelicanEntity.Action.DIVING) {
            // Bill first, straight as an arrow.
            float stoop = into(pelican, 8.0F);
            wings(spread, 0.4F, 0.0F);
            rightWing.yRot = 0.8F * stoop;
            leftWing.yRot = -0.8F * stoop;
            body.xRot = Mth.lerp(stoop, pitch * 0.5F, 1.25F);
            neck(1.27F * stoop, 0.75F * stoop, -2.1F * stoop);
            trail(1.0F, 2.6F);
            return;
        }
        float hard = beating(age, 0.035F);
        float beat = Mth.sin(age * 0.32F);
        float lag = Mth.sin(age * 0.32F - 0.9F);
        wings(spread, 0.16F + beat * 0.45F * hard, -0.18F + lag * 0.32F * hard);
        body.y -= beat * 1.0F * hard;
        body.xRot = pitch * 0.4F * spread;
        neck(-1.6F * spread, 3.25F * spread, -1.77F * spread);
        trail(spread, 1.4F);
    }

    @Override
    protected void stand(PelicanEntity pelican, float step, float moving, float age, float yaw, float pitch) {
        float open = pelican.billAmount(partialTick);
        fill(pelican, open);
        body.zRot = Mth.sin(step) * 0.07F * moving;
        lowerNeck.xRot += Mth.sin(step * 2.0F) * 0.06F * moving;
        lowerNeck.yRot = yaw * 0.3F;
        head.yRot = yaw * 0.6F;
        switch (pelican.getAction()) {
            case SCOOPING -> {
                // Bill down in the water like a net, then up to let it all run out and the fish slide down.
                float ticks = pelican.actionTicks(partialTick) / PelicanEntity.SCOOP_TIME;
                float dip = Mth.sin(Mth.clamp(ticks * 1.7F, 0.0F, 1.0F) * Mth.PI);
                float gulp = Mth.sin(Mth.clamp(ticks * 2.2F - 1.2F, 0.0F, 1.0F) * Mth.PI);
                neck(0.95F * dip - 0.25F * gulp, 0.6F * dip + 0.2F * gulp, -1.15F * dip - 1.3F * gulp);
                jaw.xRot += 0.42F * dip;
            }
            case GIVING -> {
                // Leaning over to put it down at your feet.
                neck(0.7F * open, 0.4F * open, -0.6F * open);
                jaw.xRot += 0.5F * open;
            }
            default -> head.xRot += pitch * 0.4F + Mth.sin(age * 0.05F) * 0.02F;
        }
    }

    /** The pouch hangs lower the more there is in it, and swells out as it opens its bill. */
    private void fill(PelicanEntity pelican, float open) {
        float full = pelican.isBaby() ? 0.0F : pelican.pouchCount() / (float) PelicanEntity.POUCH;
        pouch.yScale = 1.0F + 0.8F * full + 0.7F * open;
        pouch.xScale = 1.0F + 0.35F * full + 0.4F * open;
    }

    @Override
    public void translateToMouth(PelicanEntity pelican, PoseStack pose) {
        through(pose, lowerNeck, upperNeck, head);
        pose.translate(0.0F, 0.0F, -14.0F / 16.0F);
    }
}
