package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.showybird.LandBird;
import io.github.reiko45.reikosfarming.showybird.ParadiseBirdEntity;
import io.github.reiko45.reikosfarming.showybird.StageBird;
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
 * A bird of paradise. Each kind of cock has his own finery: the greater a spray of golden plumes from under his wings and two long wires;
 * the superb a velvet cape that snaps up into a black disc with a blue smile on it; and Wilson's a yellow ruff and two curled wires. The
 * hens have none of it. Texture 128x128.
 */
public class ParadiseBirdModel extends LandBirdModel<ParadiseBirdEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("paradise_bird"), "main");

    private static final float[] FLYING = {1.15F, -1.1F};
    private static final float[] PICKING = {1.6F, 0.0F};
    private static final float[] NAPPING = {0.5F, 0.35F};
    private static final int PLUMES = 3;
    /** How far each of his plumes goes up, and how far out. */
    private static final float[] UP = {0.8F, 1.0F, 1.25F};
    private static final float[] OUT = {0.35F, 0.22F, 0.08F};

    private final ModelPart plumes;
    private final ModelPart longWires;
    private final ModelPart curledWires;
    private final ModelPart foldedCape;
    private final ModelPart cape;
    private final ModelPart shield;
    private final ModelPart mantle;

    public ParadiseBirdModel(ModelPart root) {
        super(root, 1, 4.0F);
        this.plumes = body.getChild("plumes");
        this.longWires = tail.getChild("wires_greater");
        this.curledWires = tail.getChild("wires_wilsons");
        this.foldedCape = body.getChild("cape_folded");
        this.cape = body.getChild("cape");
        this.shield = body.getChild("shield");
        this.mantle = body.getChild("mantle");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-3.0F, -3.1F, -4.0F, 6.0F, 6.0F, 8.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F))
                        .texOffs(0, 26).addBox(-2.5F, -3.55F, -3.3F, 5.0F, 1.0F, 8.0F, new CubeDeformation(-0.3F, -0.05F, -0.1F))
                        .texOffs(84, 35).addBox(-2.5F, 2.5F, -3.4F, 5.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F))
                        .texOffs(106, 35).addBox(-2.5F, -2.5F, -5.25F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.25F))
                        .texOffs(50, 43).addBox(-2.5F, -2.5F, 3.4F, 5.0F, 4.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 15.8F, 0.0F, -0.52F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(0, 35).addBox(-2.0F, -2.6F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, -4.2F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck1.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(102, 26).addBox(-2.0F, -2.85F, -2.6F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.15F, -0.4F))
                        .texOffs(86, 43).addBox(-1.5F, -3.3F, -1.9F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.3F)),
                PartPose.offset(0.0F, -2.0F, 0.0F));
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(114, 43).addBox(-1.0F, -0.95F, -2.6F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.45F, -0.2F))
                        .texOffs(122, 4).addBox(-0.5F, -0.4F, -4.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -2.2F, 0.08F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(86, 50).addBox(-1.0F, -0.2F, -2.6F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.45F, -0.2F, -0.2F))
                        .texOffs(122, 7).addBox(-0.5F, -0.28F, -4.05F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, -0.35F, -2.1F, 0.08F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(100, 43).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(32, 43).addBox(-2.0F, -0.4F, 2.8F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.2F, 4.4F, 0.06F, 0.0F, 0.0F));
        PartDefinition wiresGreater = tail.addOrReplaceChild("wires_greater", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wireLong = wiresGreater.addOrReplaceChild(side + "wire_long", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 0).addBox(-0.5F, -0.5F, -0.3F, 1.0F, 1.0F, 11.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F)),
                    PartPose.offsetAndRotation(0.6F * out, -0.3F, 1.0F, -0.05F, 0.14F * out, 0.0F));
            wireLong.addOrReplaceChild(side + "wire_long_2", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 15).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(-0.3F, -0.35F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, -0.16F, -0.2F * out, 0.0F));
        }
        PartDefinition wiresWilsons = tail.addOrReplaceChild("wires_wilsons", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition curl = wiresWilsons.addOrReplaceChild(side + "curl", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 31).addBox(-0.5F, -0.5F, -0.3F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.7F * out, -0.4F, 1.4F, 0.05F, 0.75F * out, 0.0F));
            PartDefinition curl2 = curl.addOrReplaceChild(side + "curl_2", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 35).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.2F, 0.16F, -0.35F * out, 0.0F));
            PartDefinition curl3 = curl2.addOrReplaceChild(side + "curl_3", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 50).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.2F, 0.16F, -0.85F * out, 0.0F));
            PartDefinition curl4 = curl3.addOrReplaceChild(side + "curl_4", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 50).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.2F, 0.16F, -0.85F * out, 0.0F));
            PartDefinition curl5 = curl4.addOrReplaceChild(side + "curl_5", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 50).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.2F, 0.16F, -0.85F * out, 0.0F));
            PartDefinition curl6 = curl5.addOrReplaceChild(side + "curl_6", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 50).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.2F, 0.16F, -0.85F * out, 0.0F));
            curl6.addOrReplaceChild(side + "curl_7", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 55).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.2F, 0.16F, -0.85F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 15).addBox(left ? -0.75F : -1.25F, -0.05F, 0.0F, 2.0F, 4.0F, 5.0F, new CubeDeformation(-0.35F, -0.05F, 0.0F))
                            .texOffs(16, 35).addBox(left ? -0.25F : -0.75F, 0.3275F, 4.2F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, -0.4725F, 0.0F))
                            .texOffs(120, 26).addBox(left ? -0.3F : -0.7F, 1.55F, 6.9F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F, -0.05F, -0.3F)),
                    PartPose.offsetAndRotation(2.7F * out, -2.6F, -3.2F, 0.0F, 0.05F * out, -0.05F * out));
        }
        body.addOrReplaceChild("cape_folded", CubeListBuilder.create()
                        .texOffs(78, 26).addBox(-2.5F, -1.15F, -0.2F, 5.0F, 2.0F, 7.0F, new CubeDeformation(0.0F, -0.45F, -0.2F))
                        .texOffs(48, 55).addBox(-2.0F, -0.5225F, 6.0F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.1225F, 0.0F)),
                PartPose.offset(0.0F, -3.4F, -3.8F));
        body.addOrReplaceChild("shield", CubeListBuilder.create()
                        .texOffs(28, 50).addBox(-3.0F, -1.2F, -1.1F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F))
                        .texOffs(8, 55).addBox(-3.8F, -2.0F, -0.6F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F))
                        .texOffs(16, 55).addBox(1.8F, -2.0F, -0.6F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                PartPose.offset(0.0F, 1.2F, -4.9F));
        body.addOrReplaceChild("mantle", CubeListBuilder.create()
                        .texOffs(12, 43).addBox(-3.0F, -1.15F, -0.3F, 6.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.25F, -0.3F))
                        .texOffs(44, 50).addBox(-2.0F, -1.3F, -0.9F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, -2.9F, -4.4F));
        PartDefinition plumes = body.addOrReplaceChild("plumes", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition plume1 = plumes.addOrReplaceChild(side + "plume_1", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 26).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 0.0F, 9.0F),
                    PartPose.offsetAndRotation(2.2F * out, 0.2F, 1.4F, 0.02F, 0.16F * out, 0.9F * out));
            plume1.addOrReplaceChild(side + "plume_1_end", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 0).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 0.0F, 11.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, -0.28F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition plume2 = plumes.addOrReplaceChild(side + "plume_2", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 15).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 0.0F, 10.0F),
                    PartPose.offsetAndRotation(1.6F * out, -0.9F, 1.4F, 0.14F, 0.08F * out, 0.45F * out));
            plume2.addOrReplaceChild(side + "plume_2_end", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 15).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 0.0F, 11.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, -0.28F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition plume3 = plumes.addOrReplaceChild(side + "plume_3", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 26).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 0.0F, 9.0F),
                    PartPose.offsetAndRotation(0.8F * out, -1.5F, 1.4F, 0.26F, 0.02F * out, 0.1F * out));
            plume3.addOrReplaceChild(side + "plume_3_end", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 15).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 0.0F, 11.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, -0.28F, 0.0F, 0.0F));
        }
        body.addOrReplaceChild("cape", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-9.0F, -6.5F, -0.44F, 18.0F, 14.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.44F)),
                PartPose.offset(0.0F, -4.0F, -7.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 50).addBox(left ? 0.0F : -7.0F, -1.0F, -0.7F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(64, 43).addBox(left ? 0.0F : -7.0F, -0.5F, 0.775F, 7.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.12F, -0.425F))
                            .texOffs(56, 35).addBox(left ? 0.0F : -7.0F, 0.0F, 0.0F, 7.0F, 0.0F, 7.0F),
                    PartPose.offset(2.6F * out, -2.4F, -3.0F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 50).addBox(left ? -0.02F : -4.98F, -1.0F, -0.7F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.02F, -0.44F, -0.2F))
                            .texOffs(72, 50).addBox(left ? 0.0F : -4.0F, -0.5F, 0.76F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.24F))
                            .texOffs(26, 35).addBox(left ? 0.0F : -8.0F, 0.0F, 0.0F, 8.0F, 0.0F, 7.0F),
                    PartPose.offset(7.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 43).addBox(-1.5F, -2.16F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                            .texOffs(24, 55).addBox(-1.0F, 1.01F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.252F, -0.11F, -0.116F)),
                    PartPose.offset(1.5F * out, 19.4F, 0.6F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 0).addBox(-0.5F, -2.6F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                    PartPose.offset(0.0F, 4.5F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 55).addBox(-0.5F, -0.76F, -2.596F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.185F, -0.204F))
                            .texOffs(66, 12).addBox(-0.5F, -0.67F, -3.292F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 50).addBox(-0.5F, -0.76F, -3.33F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.08F, -0.14F, -0.47F))
                            .texOffs(70, 12).addBox(-0.5F, -0.67F, -3.76F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 55).addBox(-0.5F, -0.7825F, -2.596F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.2525F, -0.204F))
                            .texOffs(74, 12).addBox(-0.5F, -0.67F, -3.292F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 39).addBox(-0.5F, -0.7825F, -1.745F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.08F, -0.2975F, -0.055F))
                            .texOffs(78, 12).addBox(-0.5F, -0.67F, -2.59F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(ParadiseBirdEntity bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        boolean cock = !bird.isFemale() && !bird.isBaby();
        plumes.visible = cock && bird.getKind().equals(ParadiseBirdEntity.GREATER);
        longWires.visible = plumes.visible;
        foldedCape.visible = cock && bird.getKind().equals(ParadiseBirdEntity.SUPERB);
        shield.visible = foldedCape.visible;
        cape.visible = false;
        mantle.visible = cock && bird.getKind().equals(ParadiseBirdEntity.WILSONS);
        curledWires.visible = mantle.visible;
        super.setupAnim(bird, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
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
        return 0.85F;
    }

    @Override
    protected float gliding() {
        return 0.12F;
    }

    @Override
    protected void act(ParadiseBirdEntity bird, float into, float at, float age, float yaw, float pitch) {
        if (bird.getAction() != LandBird.Action.DISPLAYING) {
            super.act(bird, into, at, age, yaw, pitch);
            return;
        }
        float much = swell(at, StageBird.DISPLAY_TIME, 18.0F);
        switch (bird.getKind()) {
            case ParadiseBirdEntity.GREATER -> fountain(much, at, age);
            case ParadiseBirdEntity.SUPERB -> smile(swell(at, StageBird.DISPLAY_TIME, 5.0F), at);
            default -> flash(much, at);
        }
    }

    /** Head down, wings up, and a fountain of gold over his back, shaking. */
    private void fountain(float much, float at, float age) {
        body.xRot += 0.45F * much;
        neck[0].xRot -= 0.1F * much;
        head.xRot += 0.1F * much;
        show(true);
        wings(0.75F * much, (0.75F + 0.12F * Mth.sin(at * 0.9F)) * much, 0.15F * much);
        for (int i = 0; i < 2; i++) {
            String side = i == 0 ? "right_plume_" : "left_plume_";
            for (int p = 0; p < PLUMES; p++) {
                ModelPart plume = plumes.getChild(side + (p + 1));
                float shake = Mth.sin(age * 1.3F + p * 0.9F + i * 1.7F) * 0.05F;
                plume.xRot += (UP[p] + shake) * much;
                plume.yRot -= OUT[p] * (i == 0 ? 1.0F : -1.0F) * much;
                plume.getChild(side + (p + 1) + "_end").xRot += (shake * 1.5F - 0.35F) * much;
            }
        }
        body.y -= 0.7F * Mth.abs(Mth.sin(at * 0.35F)) * much;
        jaw.xRot += 0.3F * Mth.abs(Mth.sin(at * 0.35F)) * much;
    }

    /** The cape snaps open round his head, and he hops from side to side behind it. */
    private void smile(float much, float at) {
        cape.visible = much > 0.05F;
        foldedCape.visible = !cape.visible;
        shield.visible = !cape.visible;
        cape.xScale = much;
        cape.yScale = 0.4F + 0.6F * much;
        body.xRot += 0.42F * much;
        neck[0].xRot -= 0.5F * much;
        float hop = at * 0.1963F; // a hop every 16 ticks
        root.x = 3.2F * Mth.sin(hop * 0.5F) * much;
        root.y = -1.8F * Mth.abs(Mth.sin(hop)) * much;
        cape.zRot = 0.12F * Mth.cos(hop * 0.5F) * much;
    }

    /** Bolt upright on his pole, breast out, chest swelling. */
    private void flash(float much, float at) {
        float swelling = Mth.sin(at * 0.25F);
        body.xRot -= (0.35F + 0.06F * swelling) * much;
        // Straight as a post, but with his eyes on whoever is watching.
        head.xRot += 0.4F * much;
        head.yRot = Mth.sin(at * 0.12F) * 0.5F * much;
        mantle.xRot -= (0.5F + 0.15F * swelling) * much;
        mantle.y -= 0.6F * much;
        body.y -= 0.5F * Mth.abs(swelling) * much;
        jaw.xRot += 0.35F * Math.max(0.0F, Mth.sin(at * 0.3F)) * much;
    }
}
