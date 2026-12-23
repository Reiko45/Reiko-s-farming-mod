package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloEntity;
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
 * A water buffalo: a barrel of a body in thick, dull hide, splashed with dried mud, on wide hooves, its ears hanging out under its horns. There
 * are four pairs of those, one for each kind of breed: crescents, a Murrah's curls, a Mediterranean's lyre and a Jafarabadi's heavy droops. It
 * can wear a yoke and pull a plough. Texture 256x128.
 */
public class WaterBuffaloModel extends HoofedModel<WaterBuffaloEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("water_buffalo"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.8F;

    private final ModelPart[] crescents;
    private final ModelPart[] curls;
    private final ModelPart[] sweeps;
    private final ModelPart[] droops;
    private final ModelPart udder;
    private final ModelPart harness;

    public WaterBuffaloModel(ModelPart root) {
        super(root);
        this.crescents = new ModelPart[] {find("right_horn"), find("left_horn")};
        this.curls = new ModelPart[] {find("right_curl"), find("left_curl")};
        this.sweeps = new ModelPart[] {find("right_sweep"), find("left_sweep")};
        this.droops = new ModelPart[] {find("right_droop"), find("left_droop")};
        this.udder = find("udder");
        this.harness = find("harness");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(132, 0).addBox(-8.5F, -8.0F, -13.2F, 17.0F, 16.0F, 11.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(188, 0).addBox(-8.5F, -7.7F, -3.0F, 17.0F, 16.0F, 8.0F, new CubeDeformation(0.0F, -0.4F, -0.1F))
                        .texOffs(0, 33).addBox(-8.0F, -7.5F, 4.3F, 16.0F, 15.0F, 9.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                        .texOffs(166, 33).addBox(-4.5F, -9.0F, -3.9F, 9.0F, 2.0F, 16.0F, new CubeDeformation(0.0F, -0.4F, -0.2F))
                        .texOffs(84, 57).addBox(-5.0F, -4.6F, -14.5F, 10.0F, 11.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(162, 57).addBox(-5.5F, -6.3F, 12.35F, 11.0F, 9.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.45F)),
                PartPose.offset(0.0F, 4.2F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 57).addBox(-4.5F, -8.0F, -5.0F, 9.0F, 7.0F, 10.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                        .texOffs(118, 33).addBox(-5.5F, -4.1F, -6.5F, 11.0F, 6.0F, 13.0F, new CubeDeformation(0.0F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.7F, -11.3F, 1.28F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(50, 33).addBox(-4.5F, -5.736F, -7.5F, 9.0F, 10.0F, 10.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F))
                        .texOffs(188, 57).addBox(-3.5F, -2.036F, -12.0F, 7.0F, 6.0F, 5.0F)
                        .texOffs(202, 27).addBox(-3.5F, -2.236F, -13.2F, 7.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -6.8F, -0.6F, -1.04F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(48, 74).addBox(-3.0F, -0.25F, -5.4F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.25F, -0.2F)),
                PartPose.offset(0.0F, 3.164F, -6.4F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears that hang out under its horns, fringed with hair.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(246, 74).addBox(-1.5F, -5.6F, -0.5F, 3.0F, 6.0F, 1.0F)
                            .texOffs(250, 0).addBox(-1.0F, -7.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(4.2F * out, -2.0F, 0.6F, 0.0F, -0.35F * out, 1.95F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Horns that sweep out and back in a crescent.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(220, 27).addBox(left ? -1.2F : -4.8F, -1.5F, -1.5F, 6.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(3.6F * out, -4.8F, -0.6F, 0.1F, 0.35F * out, -0.16F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(238, 27).addBox(left ? -1.0F : -5.0F, -1.5F, -1.45F, 6.0F, 3.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.25F)),
                    PartPose.offsetAndRotation(4.2F * out, 0.0F, 0.2F, 0.0F, -0.85F * out, -0.22F * out));
            PartDefinition hornEnd = hornMiddle.addOrReplaceChild(side + "horn_end", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 53).addBox(left ? -0.7F : -4.3F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F)),
                    PartPose.offsetAndRotation(4.2F * out, 0.0F, 0.0F, 0.0F, -0.6F * out, -0.3F * out));
            hornEnd.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(132, 53).addBox(left ? -0.5F : -2.5F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.45F, -0.45F)),
                    PartPose.offsetAndRotation(3.8F * out, 0.0F, 0.0F, 0.0F, -0.4F * out, -0.25F * out));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A Murrah's: curled up tight as a ram's.
            PartDefinition curl = head.addOrReplaceChild(side + "curl", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 83).addBox(-1.5F, -1.5F, -0.85F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.35F)),
                    PartPose.offsetAndRotation(3.0F * out, -5.0F, -0.4F, 0.55F, 0.42F * out, 0.0F));
            PartDefinition curl1 = curl.addOrReplaceChild(side + "curl_1", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 83).addBox(-1.5F, -1.5F, -0.95F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.4F, 1.22F, 0.0F, 0.0F));
            PartDefinition curl2 = curl1.addOrReplaceChild(side + "curl_2", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 83).addBox(-1.0F, -1.0F, -0.55F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.2F, 1.22F, 0.0F, 0.0F));
            curl2.addOrReplaceChild(side + "curl_3", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 83).addBox(-1.0F, -1.0F, -0.75F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.25F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 1.22F, 0.0F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A Mediterranean's: back and out, then up and in at the tips.
            PartDefinition sweep = head.addOrReplaceChild(side + "sweep", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 74).addBox(-1.5F, -1.5F, -0.8F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(3.0F * out, -4.9F, -1.2F, 0.22F, 0.72F * out, 0.0F));
            PartDefinition sweepMiddle = sweep.addOrReplaceChild(side + "sweep_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(150, 74).addBox(-1.5F, -1.5F, -0.7F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 4.6F, 0.55F, -0.45F * out, 0.0F));
            sweepMiddle.addOrReplaceChild(side + "sweep_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 83).addBox(-1.0F, -1.0F, -0.7F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 3.6F, 0.5F, -0.4F * out, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A Jafarabadi's: broad and heavy, down beside its neck and up again at the tips.
            PartDefinition droop = head.addOrReplaceChild(side + "droop", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 74).addBox(left ? -1.0F : -4.0F, -1.5F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(3.4F * out, -4.6F, -0.4F, 0.0F, -0.1F * out, 0.5F * out));
            PartDefinition droopHang = droop.addOrReplaceChild(side + "droop_hang", CubeListBuilder.create().mirror(left)
                            .texOffs(148, 57).addBox(-1.5F, -1.2F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(3.2F * out, 0.4F, 0.0F, 0.45F, 0.0F, -0.3F * out));
            droopHang.addOrReplaceChild(side + "droop_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 83).addBox(-1.0F, -1.3F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 5.8F, 0.4F, 2.0F, 0.0F, -0.1F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(248, 33).addBox(-1.0F, -0.6F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -6.3F, 13.6F, 0.12F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tuft", CubeListBuilder.create()
                        .texOffs(182, 74).addBox(-1.5F, -0.3F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                PartPose.offset(0.0F, 9.8F, 0.0F));
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(38, 57).addBox(-6.0F, -2.3F, -5.2F, 12.0F, 4.0F, 11.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(0, 74).addBox(-4.0F, -3.3F, -3.6F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -8.0F, -6.4F, -0.05F, 0.0F, 0.0F));
        body.addOrReplaceChild("udder", CubeListBuilder.create()
                        .texOffs(230, 57).addBox(-3.0F, -0.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                        .texOffs(250, 3).addBox(-1.9F, 1.95F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.05F))
                        .texOffs(250, 3).addBox(-1.9F, 1.95F, 1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.05F))
                        .texOffs(250, 3).addBox(0.9F, 1.95F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.05F))
                        .texOffs(250, 3).addBox(0.9F, 1.95F, 1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.05F)),
                PartPose.offset(0.0F, 7.6F, 7.4F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(216, 33).addBox(-2.5F, -4.252F, -3.5F, 5.0F, 11.0F, 7.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(194, 74).addBox(-2.0F, 5.548F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                    PartPose.offset(4.9F * out, 11.752F, -9.3F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(212, 74).addBox(-2.0F, -0.75F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.05F, -0.4F))
                            .texOffs(230, 74).addBox(-2.0F, 0.8F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.0F, -0.2F)),
                    PartPose.offset(0.0F, 6.448F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 74).addBox(-2.5F, -0.4F, -2.9F, 5.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                    PartPose.offset(0.0F, 3.6F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 33).addBox(-3.0F, -4.42F, -4.5F, 6.0F, 11.0F, 9.0F, new CubeDeformation(-0.25F, -0.05F, -0.25F))
                            .texOffs(212, 57).addBox(-2.0F, 5.532F, -1.9F, 4.0F, 6.0F, 5.0F, new CubeDeformation(0.0F, -0.148F, 0.0F)),
                    PartPose.offset(4.7F * out, 6.616F, 8.9F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(132, 74).addBox(-2.0F, -1.4F, -2.25F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.4F, -0.25F))
                            .texOffs(166, 74).addBox(-2.0F, 0.8F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.3F, -0.0F, -0.1F)),
                    PartPose.offset(0.0F, 10.584F, 1.2F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 74).addBox(-2.5F, -0.4F, -2.9F, 5.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                    PartPose.offset(0.0F, 4.6F, 0.0F));
        }
        // The yoke, the traces and the plough behind.
        PartDefinition harness = parts.addOrReplaceChild("harness", CubeListBuilder.create()
                        .texOffs(132, 27).addBox(-6.0F, -29.5F, -14.0F, 12.0F, 3.0F, 3.0F, new CubeDeformation(-0.25F, 0.0F, 0.0F))
                        .texOffs(162, 27).addBox(-11.625F, -29.0F, -14.0F, 7.0F, 3.0F, 3.0F, new CubeDeformation(-0.375F, -0.25F, -0.25F))
                        .texOffs(182, 27).addBox(4.625F, -29.0F, -14.0F, 7.0F, 3.0F, 3.0F, new CubeDeformation(-0.375F, -0.25F, -0.25F))
                        .texOffs(108, 57).addBox(-11.0F, -29.5F, -13.5F, 2.0F, 11.0F, 2.0F, new CubeDeformation(-0.375F, 0.0F, -0.375F))
                        .texOffs(116, 57).addBox(9.0F, -29.5F, -13.5F, 2.0F, 11.0F, 2.0F, new CubeDeformation(-0.375F, 0.0F, -0.375F))
                        .texOffs(50, 53).addBox(-11.5F, -20.25F, 18.5F, 23.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F))
                        .texOffs(48, 83).addBox(-1.5F, -20.75F, 18.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.25F))
                        .texOffs(0, 0).addBox(-11.125F, -20.0F, -12.625F, 1.0F, 1.0F, 32.0F, new CubeDeformation(0.05F, 0.05F, -0.075F))
                        .texOffs(66, 0).addBox(10.125F, -20.0F, -12.625F, 1.0F, 1.0F, 32.0F, new CubeDeformation(0.05F, 0.05F, -0.075F)),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        harness.addOrReplaceChild("plough_beam", CubeListBuilder.create()
                        .texOffs(238, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 20.0F, 3.0F, new CubeDeformation(-0.2F, 0.05F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -19.375F, 19.375F, 0.63F, 0.0F, 0.0F));
        harness.addOrReplaceChild("plough_share", CubeListBuilder.create()
                        .texOffs(124, 57).addBox(-2.5F, -1.5F, -3.125F, 5.0F, 5.0F, 7.0F, new CubeDeformation(-0.25F, 0.0F, -0.125F))
                        .texOffs(60, 83).addBox(-1.0F, 1.125F, -4.75F, 2.0F, 3.0F, 3.0F, new CubeDeformation(-0.375F, -0.375F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -3.75F, 31.25F, 0.12F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            harness.addOrReplaceChild(side + "plough_handle", CubeListBuilder.create().mirror(left)
                            .texOffs(240, 33).addBox(-1.0F, -15.0F, -1.0F, 2.0F, 15.0F, 2.0F, new CubeDeformation(-0.375F, 0.0F, -0.375F)),
                    PartPose.offsetAndRotation(1.875F * out, -2.5F, 33.75F, -0.55F, 0.0F, 0.0F));
        }
        harness.addOrReplaceChild("plough_bar", CubeListBuilder.create()
                        .texOffs(100, 53).addBox(-3.5F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.375F, -0.375F)),
                PartPose.offset(0.0F, -14.25F, 41.5F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(WaterBuffaloEntity buffalo, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        move(buffalo, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.85F);
        tail.zRot += Mth.cos(limbSwing * 0.6662F) * 0.2F * limbSwingAmount;
        AnimalBreed breed = Breeds.breed(buffalo);
        boolean curled = breed == AnimalBreed.MURRAH;
        boolean swept = breed == AnimalBreed.MEDITERRANEAN;
        boolean drooping = breed == AnimalBreed.JAFARABADI;
        show(!young && !curled && !swept && !drooping, crescents);
        show(!young && curled, curls);
        show(!young && swept, sweeps);
        show(!young && drooping, droops);
        show(!young, udder);
        show(!young && buffalo.hasPlough(), harness);
    }
}
