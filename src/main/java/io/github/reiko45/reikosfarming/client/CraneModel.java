package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wetland.CraneEntity;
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
 * A crane: tall and grey or white on black legs, with a neck in four joints and long dark plumes drooping over its tail. It dances
 * ({@link CraneEntity#danceStep}): a bow with its wings half open, a leap with them wide, and a stick picked up and tossed over its head.
 * The grey crowned crane has a crown of golden bristles and a red wattle. Texture 128x128.
 */
public class CraneModel extends WaderModel<CraneEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("crane"), "main");

    private static final float[] PROBING = {2.0F, 0.05F, 0.0F, -0.1F, -0.75F};
    private static final float[] RESTING = {0.35F, -0.95F, -1.1F, -1.2F, -2.3F};
    private static final float[] FLYING = {1.5F, 0.0F, 0.05F, 0.0F, -1.5F};
    private static final float[] BOWED = {1.7F, -0.35F, -0.3F, 0.1F, -0.35F};
    private static final float[] TALL = {0.12F, -0.12F, -0.1F, 0.0F, -0.65F};

    private final ModelPart crest;
    private final ModelPart wattle;

    public CraneModel(ModelPart root) {
        super(root, 4, 9.0F);
        this.crest = head.getChild("crest");
        this.wattle = head.getChild("wattle");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -4.8F, -6.0F, 9.0F, 9.0F, 10.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(66, 0).addBox(-3.5F, -5.4F, -5.0F, 7.0F, 1.0F, 11.0F)
                        .texOffs(0, 31).addBox(-3.5F, 3.8F, -5.0F, 7.0F, 1.0F, 10.0F)
                        .texOffs(58, 31).addBox(-4.0F, -3.9F, -8.4F, 8.0F, 7.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(90, 52).addBox(-3.0F, -3.2F, -9.65F, 6.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.05F))
                        .texOffs(34, 31).addBox(-4.0F, -4.4F, 3.3F, 8.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(0, 52).addBox(-3.0F, -4.2F, 6.4F, 6.0F, 5.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, -3.4F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(102, 0).addBox(-2.0F, -7.6225F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.1F, -0.4225F, -0.1F))
                        .texOffs(80, 31).addBox(-2.5F, -4.7F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -5.2F, 0.72F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(30, 42).addBox(-1.5F, -6.1F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -6.9F, 0.0F, -0.42F, 0.0F, 0.0F));
        PartDefinition neck3 = neck2.addOrReplaceChild("neck_3", CubeListBuilder.create()
                        .texOffs(42, 42).addBox(-1.5F, -6.2F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, -5.8F, 0.0F, -0.18F, 0.0F, 0.0F));
        PartDefinition neck4 = neck3.addOrReplaceChild("neck_4", CubeListBuilder.create()
                        .texOffs(54, 42).addBox(-1.5F, -5.2F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -5.6F, 0.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition head = neck4.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(100, 31).addBox(-2.0F, -3.4F, -2.9F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(62, 14).addBox(-1.5F, -3.9F, -2.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                        .texOffs(106, 52).addBox(-1.0F, -1.7F, -7.0F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F))
                        .texOffs(76, 14).addBox(-1.0F, -1.65F, -10.1F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.45F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, -0.32F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(36, 60).addBox(-1.0F, -0.15F, -4.6F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.15F, -0.4F))
                        .texOffs(88, 14).addBox(-0.5F, -0.25F, -7.6F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F, -0.25F, -0.4F)),
                PartPose.offset(0.0F, -0.8F, -2.4F));
        PartDefinition crest = head.addOrReplaceChild("crest", CubeListBuilder.create(),
                PartPose.offset(0.0F, -3.3F, 0.0F));
        crest.addOrReplaceChild("quill_0", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.4722F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(-1.44F, 0.3F, 0.3F, 0.1965F, 0.0F, -0.6048F));
        crest.addOrReplaceChild("quill_1", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.5085F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(-0.72F, 0.3F, 0.3F, 0.2157F, 0.0F, -0.3024F));
        crest.addOrReplaceChild("quill_2", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.6811F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.3F, 0.3F, 0.1761F, 0.0F, 0.0F));
        crest.addOrReplaceChild("quill_3", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.9603F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.72F, 0.3F, 0.3F, 0.2783F, 0.0F, 0.3024F));
        crest.addOrReplaceChild("quill_4", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.5553F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(1.44F, 0.3F, 0.3F, 0.2599F, 0.0F, 0.6048F));
        crest.addOrReplaceChild("quill_5", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.5937F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(-1.08F, 0.3F, 1.2F, -0.0768F, 0.0F, -0.4536F));
        crest.addOrReplaceChild("quill_6", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.4743F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(-0.36F, 0.3F, 1.2F, -0.1205F, 0.0F, -0.1512F));
        crest.addOrReplaceChild("quill_7", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -6.0492F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.36F, 0.3F, 1.2F, -0.1155F, 0.0F, 0.1512F));
        crest.addOrReplaceChild("quill_8", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.9647F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(1.08F, 0.3F, 1.2F, -0.0418F, 0.0F, 0.4536F));
        crest.addOrReplaceChild("quill_9", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.5354F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(-1.44F, 0.3F, 2.1F, -0.3546F, 0.0F, -0.6048F));
        crest.addOrReplaceChild("quill_10", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.8389F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(-0.72F, 0.3F, 2.1F, -0.4134F, 0.0F, -0.3024F));
        crest.addOrReplaceChild("quill_11", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.9983F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.3F, 2.1F, -0.3628F, 0.0F, 0.0F));
        crest.addOrReplaceChild("quill_12", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.4607F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.72F, 0.3F, 2.1F, -0.345F, 0.0F, 0.3024F));
        crest.addOrReplaceChild("quill_13", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.8702F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(1.44F, 0.3F, 2.1F, -0.3779F, 0.0F, 0.6048F));
        crest.addOrReplaceChild("quill_14", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.5245F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(-1.08F, 0.3F, 3.0F, -0.6993F, 0.0F, -0.4536F));
        crest.addOrReplaceChild("quill_15", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.4625F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(-0.36F, 0.3F, 3.0F, -0.7032F, 0.0F, -0.1512F));
        crest.addOrReplaceChild("quill_16", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -6.0058F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.36F, 0.3F, 3.0F, -0.6478F, 0.0F, 0.1512F));
        crest.addOrReplaceChild("quill_17", CubeListBuilder.create()
                        .texOffs(118, 19).addBox(-0.5F, -5.6102F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(1.08F, 0.3F, 3.0F, -0.6943F, 0.0F, 0.4536F));
        head.addOrReplaceChild("wattle", CubeListBuilder.create()
                        .texOffs(118, 14).addBox(-1.0F, -0.2F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 0.3F, -1.4F));
        PartDefinition plume0 = body.addOrReplaceChild("plume_0", CubeListBuilder.create()
                        .texOffs(66, 42).addBox(-1.5F, -0.5F, -0.2F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, 3.6F, -0.22F, 0.0F, 0.0F));
        plume0.addOrReplaceChild("end", CubeListBuilder.create()
                        .texOffs(50, 60).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(120, 31).addBox(-1.0F, -0.5F, 3.7F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.3F, -0.75F, 0.0F, 0.0F));
        PartDefinition plume1 = body.addOrReplaceChild("plume_1", CubeListBuilder.create()
                        .texOffs(86, 42).addBox(-1.5F, -0.5F, -0.4F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(-1.9F, -4.8F, 3.6F, -0.27F, -0.16F, -0.2F));
        plume1.addOrReplaceChild("end", CubeListBuilder.create()
                        .texOffs(64, 60).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(120, 34).addBox(-1.0F, -0.5F, 3.7F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.9F, -0.87F, 0.0F, 0.0F));
        PartDefinition plume2 = body.addOrReplaceChild("plume_2", CubeListBuilder.create()
                        .texOffs(106, 42).addBox(-1.5F, -0.5F, -0.4F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(1.9F, -4.8F, 3.6F, -0.32F, 0.16F, 0.2F));
        plume2.addOrReplaceChild("end", CubeListBuilder.create()
                        .texOffs(78, 60).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(120, 37).addBox(-1.0F, -0.5F, 3.7F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.9F, -0.75F, 0.0F, 0.0F));
        PartDefinition plume3 = body.addOrReplaceChild("plume_3", CubeListBuilder.create()
                        .texOffs(18, 52).addBox(-1.5F, -0.5F, -0.2F, 3.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(-3.5F, -4.2F, 3.4F, -0.22F, -0.2F, -0.5F));
        plume3.addOrReplaceChild("end", CubeListBuilder.create()
                        .texOffs(92, 60).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(120, 52).addBox(-1.0F, -0.5F, 3.7F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.3F, -0.87F, 0.0F, 0.0F));
        PartDefinition plume4 = body.addOrReplaceChild("plume_4", CubeListBuilder.create()
                        .texOffs(36, 52).addBox(-1.5F, -0.5F, -0.2F, 3.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(3.5F, -4.2F, 3.4F, -0.27F, 0.2F, 0.5F));
        plume4.addOrReplaceChild("end", CubeListBuilder.create()
                        .texOffs(106, 60).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(120, 55).addBox(-1.0F, -0.5F, 3.7F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.3F, -0.75F, 0.0F, 0.0F));
        PartDefinition plume5 = body.addOrReplaceChild("plume_5", CubeListBuilder.create()
                        .texOffs(54, 52).addBox(-1.5F, -0.5F, -0.2F, 3.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(-1.0F, -4.0F, 5.4F, -0.32F, -0.1F, 0.0F));
        plume5.addOrReplaceChild("end", CubeListBuilder.create()
                        .texOffs(0, 66).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(120, 60).addBox(-1.0F, -0.5F, 3.7F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.3F, -0.87F, 0.0F, 0.0F));
        PartDefinition plume6 = body.addOrReplaceChild("plume_6", CubeListBuilder.create()
                        .texOffs(72, 52).addBox(-1.5F, -0.5F, -0.2F, 3.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(1.0F, -4.0F, 5.4F, -0.22F, 0.1F, 0.0F));
        plume6.addOrReplaceChild("end", CubeListBuilder.create()
                        .texOffs(14, 66).addBox(-1.0F, -0.5F, -0.4F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(120, 63).addBox(-1.0F, -0.5F, 3.7F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.3F, -0.75F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 0).addBox(left ? -0.6F : -1.4F, -0.2F, -0.2F, 2.0F, 6.0F, 8.0F, new CubeDeformation(-0.2F))
                            .texOffs(0, 19).addBox(left ? -0.65F : -1.35F, 0.2F, 6.2F, 2.0F, 6.0F, 6.0F, new CubeDeformation(-0.35F, -0.4F, -0.2F))
                            .texOffs(16, 42).addBox(left ? -0.2775F : -0.7225F, 2.4F, 8.4F, 1.0F, 4.0F, 6.0F, new CubeDeformation(-0.0225F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(4.2F * out, -4.6F, -5.6F, -0.06F, 0.06F * out, -0.04F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 66).addBox(left ? 0.0F : -13.0F, -1.0F, -0.7F, 13.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(0, 60).addBox(left ? 0.0F : -13.0F, -0.5F, 1.175F, 13.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.12F, -0.025F))
                            .texOffs(70, 19).addBox(left ? 0.0F : -13.0F, 0.0F, 0.0F, 13.0F, 0.0F, 11.0F),
                    PartPose.offset(4.0F * out, -4.0F, -5.0F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 66).addBox(left ? -0.04F : -9.96F, -1.0F, -0.7F, 10.0F, 2.0F, 2.0F, new CubeDeformation(-0.04F, -0.44F, -0.2F))
                            .texOffs(38, 14).addBox(left ? 0.0F : -8.0F, -0.5F, 0.98F, 8.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.02F))
                            .texOffs(16, 19).addBox(left ? 0.0F : -16.0F, 0.0F, 0.0F, 16.0F, 0.0F, 11.0F),
                    PartPose.offset(13.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 42).addBox(-2.0F, -3.28F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                            .texOffs(28, 66).addBox(-1.5F, 1.94F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.476F, -0.3F, -0.284F))
                            .texOffs(118, 0).addBox(-1.0F, 3.92F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.425F, -0.32F, -0.425F)),
                    PartPose.offset(2.2F * out, 1.4F, 0.4F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 0).addBox(-1.0F, -0.05F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(-0.475F, -0.05F, -0.475F))
                            .texOffs(118, 26).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F)),
                    PartPose.offset(0.0F, 11.6F, 0.0F));
            PartDefinition foot = shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 66).addBox(-0.5F, -0.475F, -4.25F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.08F, -0.175F, -0.45F)),
                    PartPose.offset(0.0F, 10.9F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 14).addBox(-0.5F, -0.5325F, -3.648F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.2225F, -0.152F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 14).addBox(-0.5F, -0.5325F, -3.648F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.2675F, -0.152F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 19).addBox(-0.5F, -0.5325F, -1.755F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.3125F, -0.045F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(CraneEntity crane, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(crane, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean crowned = !crane.isBaby() && crane.getKind().equals(CraneEntity.GREY_CROWNED);
        crest.visible = crowned;
        wattle.visible = crowned;
    }

    @Override
    protected void fly(CraneEntity crane, float spread, float age, float pitch) {
        // A crane beats its wings slowly down and flicks them up.
        float beat = Mth.sin(age * 0.33F);
        wings(spread, 0.15F + beat * 0.42F, -0.12F + Mth.sin(age * 0.33F - 0.9F) * 0.3F);
        body.y -= beat;
        body.xRot = pitch * 0.35F * spread;
        neck(spread, FLYING);
        trail(spread, 1.5F);
    }

    @Override
    protected void stand(CraneEntity crane, float step, float moving, float age, float yaw, float pitch) {
        stepping(step, moving);
        float into = into(crane, 14.0F);
        switch (crane.getAction()) {
            case PROBING -> {
                body.xRot = 0.5F * into;
                neck(into, PROBING);
                probe(age, into);
            }
            case RESTING -> {
                onOneLeg(into, age);
                neck(into, RESTING);
                head.yRot = Mth.PI * into;
            }
            case DANCING -> dance(crane.danceStep(partialTick), Math.min(1.0F, into * 1.4F), age);
            default -> {
                nod(step, moving);
                look(yaw, pitch);
            }
        }
    }

    /** Where it is in a round of its dance, {@code at} ticks in. */
    private void dance(float at, float into, float age) {
        float bow = during(at, 2.0F, CraneEntity.LEAP_AT) * into;
        float leap = during(at, CraneEntity.LEAP_AT, CraneEntity.LEAP_AT + 24.0F) * into;
        float stoop = during(at, CraneEntity.LEAP_AT + 24.0F, CraneEntity.TOSS_AT + 6.0F) * into;
        float toss = during(at, CraneEntity.TOSS_AT + 4.0F, CraneEntity.ROUND) * into;
        float open = Math.max(Math.max(bow * 0.8F, leap), toss * 0.55F);
        show(open > 0.05F);
        if (open > 0.05F) {
            wings(open, 0.3F + 0.45F * leap + Mth.sin(age * 0.5F) * (0.12F + 0.25F * leap), 0.1F);
        }
        // Down it bows, bobbing; up it goes with its legs hanging; down for the stick; and up with a flick of its bill.
        neck(bow, BOWED);
        neck[0].xRot += Mth.sin(at * 0.55F) * 0.12F * bow;
        neck(Math.max(leap, toss), TALL);
        neck(stoop, PROBING);
        head.xRot += Mth.sin(at * 0.5F) * 0.2F * toss;
        body.xRot = 0.35F * bow - 0.32F * leap + 0.5F * stoop - 0.12F * toss;
        rightLeg.xRot += 0.5F * leap;
        leftLeg.xRot += 0.15F * leap;
        rightShin.xRot += 0.6F * leap;
        leftShin.xRot += 0.35F * leap;
        rightLeg.xRot -= Math.max(0.0F, Mth.sin(at * 0.5F)) * 0.35F * toss;
        leftLeg.xRot -= Math.max(0.0F, -Mth.sin(at * 0.5F)) * 0.35F * toss;
    }
}
