package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kelpcoast.SunfishEntity;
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
 * A sunfish: a great flat dinner plate of a fish, all head, with one tall fin on top and one below, that it sculls from side to side both
 * together, a little round mouth that never shuts, and no tail at all. It lies flat on the surface to sun itself. Texture 128x128.
 */
public class SunfishModel extends SeaAnimalModel<SunfishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sunfish"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 1.0F;

    private final ModelPart lips;
    private final ModelPart topFin;
    private final ModelPart topTip;
    private final ModelPart lowFin;
    private final ModelPart lowTip;
    private final ModelPart rightFin;
    private final ModelPart leftFin;
    private final ModelPart rudder;

    public SunfishModel(ModelPart root) {
        super(root);
        this.lips = body.getChild("face").getChild("lips");
        this.topFin = body.getChild("top_fin");
        this.topTip = topFin.getChild("top_tip");
        this.lowFin = body.getChild("low_fin");
        this.lowTip = lowFin.getChild("low_tip");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
        this.rudder = body.getChild("rudder");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -9.5F, -7.7F, 7.0F, 19.0F, 15.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(16, 34).addBox(-3.0F, -8.4F, -9.8F, 6.0F, 17.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(76, 0).addBox(-4.0F, -6.0F, -6.3F, 8.0F, 12.0F, 12.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(0, 34).addBox(-2.5F, -9.0F, 6.1F, 5.0F, 18.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F))
                        .texOffs(44, 0).addBox(-2.5F, -10.5F, -5.0F, 5.0F, 21.0F, 11.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        PartDefinition face = body.addOrReplaceChild("face", CubeListBuilder.create()
                        .texOffs(34, 34).addBox(-3.0F, -6.6F, -4.4F, 6.0F, 13.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(102, 34).addBox(-2.0F, -4.2F, -6.5F, 4.0F, 8.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(116, 18).addBox(-2.0F, -1.9F, -7.5F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.1F)),
                PartPose.offset(0.0F, 0.4F, -9.0F));
        face.addOrReplaceChild("lips", CubeListBuilder.create()
                        .texOffs(112, 24).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 1.0F, -6.8F));
        // The fin on its back, that people take for a shark's.
        PartDefinition topFin = body.addOrReplaceChild("top_fin", CubeListBuilder.create()
                        .texOffs(56, 34).addBox(-1.0F, -6.3F, -2.6F, 2.0F, 8.0F, 6.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -8.6F, 5.2F, 0.1F, 0.0F, 0.0F));
        topFin.addOrReplaceChild("top_tip", CubeListBuilder.create()
                        .texOffs(88, 34).addBox(-1.0F, -7.3F, -2.2F, 2.0F, 8.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(96, 24).addBox(-0.5F, -9.5F, -0.9F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.05F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -5.6F, 0.2F, 0.1F, 0.0F, 0.0F));
        PartDefinition lowFin = body.addOrReplaceChild("low_fin", CubeListBuilder.create()
                        .texOffs(72, 34).addBox(-1.0F, -1.4F, -2.7F, 2.0F, 7.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 8.4F, 5.6F, -0.1F, 0.0F, 0.0F));
        lowFin.addOrReplaceChild("low_tip", CubeListBuilder.create()
                        .texOffs(116, 34).addBox(-1.0F, -0.6F, -1.8F, 2.0F, 7.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(104, 24).addBox(-0.5F, 5.6F, -1.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.05F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 5.2F, 0.2F, -0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 55).addBox(-0.5F, -2.5F, -0.4F, 1.0F, 5.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(3.6F * out, 0.6F, -3.0F, 0.0F, -0.55F * out, 0.0F));
        }
        // It has no tail: it just stops, with a ruffle for a rudder.
        body.addOrReplaceChild("rudder", CubeListBuilder.create()
                        .texOffs(116, 0).addBox(-1.5F, -7.5F, -0.8F, 3.0F, 15.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(76, 24).addBox(-1.0F, -6.8F, 1.3F, 2.0F, 4.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(12, 55).addBox(-1.0F, -3.1F, 1.6F, 2.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(86, 24).addBox(-1.0F, 2.7F, 1.3F, 2.0F, 4.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 8.4F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void swim(SunfishEntity sunfish, float stroke, float going, float age) {
        // Both the same way at once, which is why it rolls a little.
        float beat = age * (0.09F + 0.1F * going);
        float swing = 0.22F + 0.2F * going;
        float scull = Mth.sin(beat) * swing;
        topFin.zRot += scull;
        topTip.zRot += Mth.sin(beat - 0.6F) * swing * 0.6F;
        lowFin.zRot += scull;
        lowTip.zRot += Mth.sin(beat - 0.6F) * swing * 0.6F;
        body.zRot -= Mth.sin(beat - 0.3F) * 0.05F;
        rudder.yRot += Mth.sin(beat - 1.2F) * 0.18F;
        rightFin.yRot += Mth.sin(age * 0.23F) * 0.3F;
        leftFin.yRot -= Mth.sin(age * 0.23F) * 0.3F;
        lips.xRot += Math.max(0.0F, Mth.sin(age * 0.16F)) * 0.35F;
        switch (sunfish.getAction()) {
            case BASKING -> {
                // Over on its side, one eye on the sky, waving at nobody.
                float over = into(sunfish, 40.0F);
                body.zRot += (Mth.HALF_PI + Mth.sin(age * 0.05F) * 0.06F) * over;
                body.xRot *= 1.0F - over;
            }
            case LEAPING -> body.xRot -= (float) Mth.clamp(sunfish.getDeltaMovement().y * 1.6, -0.9, 0.9);
            default -> {
            }
        }
    }
}
