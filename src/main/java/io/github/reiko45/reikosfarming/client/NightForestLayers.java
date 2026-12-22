package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The shapes of the night animals and the forest's grazers, built finer than their size in the world for the detail in their coats and
 * faces. Each is a tree of parts named for what they are. Laid out by the drawing tools the textures come from, so each box and its
 * patch of the texture always match.
 */
final class NightForestLayers {
    static final ModelLayerLocation OKAPI = layer("okapi");
    static final ModelLayerLocation BONGO = layer("bongo");
    static final ModelLayerLocation DUIKER = layer("duiker");
    static final ModelLayerLocation AARDVARK = layer("aardvark");
    static final ModelLayerLocation PANGOLIN = layer("pangolin");
    static final ModelLayerLocation SUGAR_GLIDER = layer("sugar_glider");
    static final ModelLayerLocation BUSHBABY = layer("bushbaby");
    static final ModelLayerLocation FRUIT_BAT = layer("fruit_bat");

    private NightForestLayers() {
    }

    private static ModelLayerLocation layer(String animal) {
        return new ModelLayerLocation(ReikosFarming.id(animal), "main");
    }

    /** An okapi: a giraffe's head on a horse's body, with striped legs, and horns only a bull shows. Texture 128x128. */
    static LayerDefinition okapi() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -7.5F, -11.4F, 10.0F, 13.0F, 10.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(40, 0).addBox(-5.5F, -6.9F, -2.3F, 11.0F, 13.0F, 9.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F))
                        .texOffs(0, 23).addBox(-5.0F, -5.6F, 5.0F, 10.0F, 11.0F, 7.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F))
                        .texOffs(0, 41).addBox(-4.0F, -5.7F, -12.4F, 8.0F, 9.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 1.6F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(80, 0).addBox(-3.0F, -9.75F, -3.7F, 6.0F, 13.0F, 7.0F, new CubeDeformation(-0.4F, -0.25F, -0.3F))
                        .texOffs(102, 23).addBox(-2.5F, -14.8F, -3.2F, 5.0F, 6.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, -9.6F, 0.42F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(64, 23).addBox(-3.0F, -3.4F, -5.0F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.36F, -0.16F, 0.04F))
                        .texOffs(20, 41).addBox(-2.0F, -2.1F, -10.6F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(24, 52).addBox(-2.5F, -1.8F, -12.0F, 5.0F, 4.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -13.4F, -2.0F, 0.62F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 52).addBox(-1.5F, -2.1F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.06F, -0.26F, -0.36F))
                            .texOffs(68, 41).addBox(-2.5F, -7.3F, -1.0F, 5.0F, 6.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                            .texOffs(52, 37).addBox(-1.5F, -8.5F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(2.0F * out, -2.4F, 0.6F, -0.15F, -0.3F * out, 0.78F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 52).addBox(-1.0F, -4.3F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F)),
                    PartPose.offsetAndRotation(1.5F * out, -2.8F, -1.8F, -0.42F, 0.0F, 0.12F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(48, 41).addBox(-1.5F, -0.3F, -6.4F, 3.0F, 2.0F, 7.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 1.6F, -4.2F, 0.02F, 0.0F, 0.0F));
        head.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(94, 41).addBox(-1.0F, -0.45F, -5.5F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.4F, -0.25F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.4F, -7.2F, 0.2F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(40, 41).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F))
                        .texOffs(82, 41).addBox(-1.5F, 7.1F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, 11.2F, 0.14F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 23).addBox(left ? -1.9F : -2.1F, -4.2F, -2.5F, 4.0F, 12.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                    PartPose.offset(2.9F * out, 5.2F, -8.4F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 23).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(-0.25F, -0.1F, -0.1F)),
                    PartPose.offset(0.0F, 7.4F, 0.1F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 41).addBox(-2.0F, -0.4F, -2.1F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F)),
                    PartPose.offset(0.0F, 9.2F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 0).addBox(left ? -1.9F : -2.1F, -4.8F, -2.9F, 4.0F, 13.0F, 6.0F, new CubeDeformation(-0.16F, -0.16F, -0.06F)),
                    PartPose.offset(2.9F * out, 4.6F, 8.2F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 23).addBox(-1.5F, -0.8F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F)),
                    PartPose.offset(0.0F, 7.6F, 1.2F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 52).addBox(-2.0F, -0.4F, -2.3F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F)),
                    PartPose.offset(0.0F, 9.6F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A bongo: a crest down its back, and horns in three joints that wind once round. Texture 128x128. */
    static LayerDefinition bongo() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -7.9F, -11.5F, 11.0F, 14.0F, 11.0F, new CubeDeformation(-0.3F))
                        .texOffs(88, 0).addBox(-5.5F, -7.4F, -1.9F, 11.0F, 14.0F, 9.0F, new CubeDeformation(0.0F, -0.4F, -0.3F))
                        .texOffs(50, 25).addBox(-5.0F, -6.6F, 5.6F, 10.0F, 12.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(38, 44).addBox(-4.0F, -6.1F, -12.2F, 8.0F, 10.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(44, 0).addBox(-0.5F, -9.4F, -10.6F, 1.0F, 3.0F, 21.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 2.6F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 25).addBox(-3.0F, -7.9F, -4.1F, 6.0F, 11.0F, 8.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                        .texOffs(58, 44).addBox(-2.5F, -11.4F, -3.1F, 5.0F, 5.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(100, 25).addBox(-0.5F, -11.0F, 2.0F, 1.0F, 11.0F, 3.0F, new CubeDeformation(0.04F, 0.04F, -0.36F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, -9.4F, 0.66F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 44).addBox(-3.0F, -3.4F, -4.7F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.3F, -0.2F, -0.1F))
                        .texOffs(92, 44).addBox(-2.0F, -2.15F, -9.0F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, -0.05F, 0.0F))
                        .texOffs(76, 57).addBox(-2.5F, -1.85F, -10.3F, 5.0F, 4.0F, 2.0F, new CubeDeformation(-0.3F, -0.25F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -10.0F, -1.6F, 0.52F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 57).addBox(-1.5F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.16F, -0.36F, -0.36F))
                            .texOffs(62, 57).addBox(-2.5F, -6.3F, -1.0F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, -0.1F, -0.4F))
                            .texOffs(100, 57).addBox(-1.5F, -7.6F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(2.2F * out, -2.0F, 0.6F, -0.1F, -0.35F * out, 1.0F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 44).addBox(-1.5F, -6.3F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.45F, -0.1F, -0.45F)),
                    PartPose.offsetAndRotation(1.3F * out, -2.8F, -0.6F, -0.72F, 0.0F, 0.42F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 44).addBox(-1.0F, -6.2F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, -5.8F, 0.0F, 0.52F, 0.0F, -0.3F * out));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 44).addBox(-1.0F, -4.6F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.45F, 0.0F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, -5.4F, 0.0F, -0.42F, 0.0F, -0.52F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 57).addBox(-1.5F, -0.35F, -5.8F, 3.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.35F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.7F, -3.6F, 0.02F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(120, 25).addBox(-1.0F, -0.3F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(18, 57).addBox(-1.5F, 7.5F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, 11.0F, 0.14F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 25).addBox(left ? -1.9F : -2.1F, -4.2F, -2.5F, 4.0F, 11.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F)),
                    PartPose.offset(3.1F * out, 6.2F, -8.2F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 25).addBox(-1.5F, -0.6F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(-0.15F, -0.2F, 0.0F)),
                    PartPose.offset(0.0F, 6.4F, 0.1F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 57).addBox(-2.0F, -0.3F, -2.2F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                    PartPose.offset(0.0F, 9.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 25).addBox(left ? -1.9F : -2.1F, -4.6F, -3.4F, 4.0F, 12.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F)),
                    PartPose.offset(3.1F * out, 5.4F, 8.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 44).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F)),
                    PartPose.offset(0.0F, 7.0F, 1.3F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 57).addBox(-2.0F, -0.3F, -2.4F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                    PartPose.offset(0.0F, 9.2F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A duiker: a hunched back on legs like pencils, a tuft and two spikes. Texture 64x64. */
    static LayerDefinition duiker() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.6F, -5.4F, 5.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(22, 0).addBox(-3.0F, -3.5F, -0.9F, 6.0F, 7.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(44, 0).addBox(-3.0F, -4.1F, 2.7F, 6.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.1F)),
                PartPose.offset(0.0F, 13.6F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-2.0F, -5.2F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.2F, -4.4F, 0.5F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 12).addBox(-2.0F, -2.4F, -3.2F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(0, 23).addBox(-1.5F, -1.25F, -6.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.35F, -0.4F))
                        .texOffs(0, 30).addBox(-1.0F, -1.45F, -6.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.35F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -4.6F, -0.9F, 0.38F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 23).addBox(-1.5F, -3.5F, -0.5F, 3.0F, 4.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.1F))
                            .texOffs(28, 21).addBox(-1.0F, -4.2F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(1.7F * out, -1.7F, 0.7F, -0.1F, -0.35F * out, 0.72F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 23).addBox(-0.5F, -2.8F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                    PartPose.offsetAndRotation(0.75F * out, -2.2F, 0.2F, -0.95F, 0.0F, 0.06F * out));
        }
        head.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(30, 23).addBox(-1.0F, -2.3F, -0.9F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.3F, 0.4F, -0.5F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(54, 23).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 6.2F, 0.35F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 12).addBox(left ? -0.95F : -1.05F, -1.4F, -1.5F, 2.0F, 5.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, -0.4F)),
                    PartPose.offset(1.5F * out, 15.6F, -3.8F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 23).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.45F, -0.3F, -0.4F)),
                    PartPose.offset(0.0F, 3.4F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 23).addBox(-1.0F, -0.45F, -1.15F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.45F, -0.05F)),
                    PartPose.offset(0.0F, 3.9F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 12).addBox(left ? -0.95F : -1.05F, -2.1F, -2.0F, 2.0F, 7.0F, 4.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F)),
                    PartPose.offset(1.6F * out, 14.0F, 4.4F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 12).addBox(-1.0F, -0.6F, -1.05F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.4F, -0.4F, -0.35F)),
                    PartPose.offset(0.0F, 4.2F, 0.9F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 23).addBox(-1.0F, -0.45F, -1.25F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.45F, -0.05F)),
                    PartPose.offset(0.0F, 4.7F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** An aardvark: a snout in two joints, a hare's ears, a tail in three, and spades for feet. Texture 128x64. */
    static LayerDefinition aardvark() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-3.5F, -4.3F, -8.7F, 7.0F, 9.0F, 7.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(0, 0).addBox(-4.0F, -5.9F, -3.4F, 8.0F, 11.0F, 7.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(58, 0).addBox(-4.0F, -5.3F, 2.6F, 8.0F, 10.0F, 6.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 12.2F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(86, 0).addBox(-3.0F, -3.3F, -5.3F, 6.0F, 7.0F, 7.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -7.4F, 0.22F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(46, 18).addBox(-2.5F, -2.6F, -4.3F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, -4.6F, 0.42F, 0.0F, 0.0F));
        PartDefinition snout = head.addOrReplaceChild("snout", CubeListBuilder.create()
                        .texOffs(90, 18).addBox(-2.0F, -1.95F, -4.6F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, -0.35F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, -3.8F, 0.1F, 0.0F, 0.0F));
        PartDefinition snoutTip = snout.addOrReplaceChild("snout_tip", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-1.5F, -1.5F, -4.5F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.25F, -0.2F, -0.1F))
                        .texOffs(0, 40).addBox(-2.0F, -1.75F, -5.8F, 4.0F, 3.0F, 2.0F, new CubeDeformation(-0.45F, -0.15F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, -4.4F, 0.06F, 0.0F, 0.0F));
        snoutTip.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(58, 32).addBox(-0.5F, -0.45F, -6.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.15F, -0.25F, 0.0F)),
                PartPose.offset(0.0F, 0.9F, -5.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 40).addBox(-1.5F, -2.3F, -0.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.36F, -0.26F, 0.04F))
                            .texOffs(72, 32).addBox(-2.0F, -7.3F, -0.5F, 4.0F, 6.0F, 1.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                            .texOffs(112, 11).addBox(-1.0F, -8.6F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F)),
                    PartPose.offsetAndRotation(1.7F * out, -2.2F, 0.6F, -0.42F, -0.3F * out, 0.3F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(20, 18).addBox(-2.5F, -2.5F, -1.3F, 5.0F, 5.0F, 8.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, 7.8F, -0.62F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(68, 18).addBox(-2.0F, -2.0F, -0.2F, 4.0F, 4.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, 6.0F, 0.14F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(108, 18).addBox(-1.0F, -1.0F, -0.2F, 2.0F, 2.0F, 7.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, 6.2F, 0.12F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(left ? -1.45F : -1.55F, -2.1F, -1.9F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F)),
                    PartPose.offset(2.6F * out, 14.4F, -5.6F));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 32).addBox(-1.5F, -0.5F, -1.4F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F))
                            .texOffs(82, 32).addBox(-2.0F, 3.5F, -2.2F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.1F, 0.0F))
                            .texOffs(98, 32).addBox(left ? 0.7F : -1.7F, 3.85F, -5.3F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.06F, -0.41F, -0.26F))
                            .texOffs(108, 32).addBox(left ? -0.35F : -0.65F, 3.8F, -5.6F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.06F, -0.36F, 0.04F))
                            .texOffs(118, 32).addBox(left ? -1.4F : 0.4F, 3.85F, -5.3F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.06F, -0.41F, -0.26F)),
                    PartPose.offset(0.0F, 4.2F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 18).addBox(left ? -1.95F : -2.05F, -2.2F, -3.0F, 4.0F, 8.0F, 6.0F, new CubeDeformation(-0.35F, 0.0F, -0.4F)),
                    PartPose.offset(2.8F * out, 13.0F, 5.0F));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 32).addBox(-1.5F, -0.2F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F))
                            .texOffs(40, 32).addBox(-2.0F, 4.1F, -2.8F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                            .texOffs(12, 40).addBox(left ? 0.5F : -1.5F, 4.45F, -4.7F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.06F, -0.41F, -0.26F))
                            .texOffs(20, 40).addBox(-0.5F, 4.45F, -4.9F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.06F, -0.41F, -0.06F))
                            .texOffs(28, 40).addBox(left ? -1.5F : 0.5F, 4.45F, -4.7F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.06F, -0.41F, -0.26F)),
                    PartPose.offset(0.0F, 5.0F, 0.9F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A pangolin, scale by scale, and the ball it rolls up into. Texture 128x128. */
    static LayerDefinition pangolin() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(72, 42).addBox(-2.5F, -2.4F, -6.5F, 5.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(80, 54).addBox(-3.0F, -2.95F, -4.2F, 6.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.4F))
                        .texOffs(104, 23).addBox(-3.5F, -3.6F, -3.2F, 7.0F, 7.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(46, 54).addBox(-4.0F, -4.2F, 0.5F, 8.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F))
                        .texOffs(0, 42).addBox(-4.0F, -3.6F, 1.6F, 8.0F, 7.0F, 5.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                        .texOffs(108, 42).addBox(-4.0F, -3.8F, 5.1F, 8.0F, 6.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, -0.12F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(90, 42).addBox(-2.0F, -2.05F, -3.7F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.05F, -0.3F))
                        .texOffs(74, 35).addBox(-1.5F, -1.3F, -6.9F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F))
                        .texOffs(96, 54).addBox(-1.0F, -1.2F, -7.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -5.8F, 0.35F, 0.0F, 0.0F));
        head.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(20, 54).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 0.5F, -6.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 54).addBox(-0.5F, -1.0F, -0.9F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(1.9F * out, -0.2F, 0.2F, 0.0F, -0.4F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = body.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 54).addBox(left ? -0.95F : -1.05F, -1.4F, -1.5F, 2.0F, 5.0F, 3.0F, new CubeDeformation(-0.05F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(2.5F * out, 1.8F, -3.4F, -0.5F, 0.0F, 0.0F));
            arm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 35).addBox(-1.0F, -0.1F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F))
                            .texOffs(124, 16).addBox(left ? 0.05F : -1.05F, 2.2F, -1.55F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.15F))
                            .texOffs(124, 11).addBox(-0.5F, 2.0F, -1.65F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.15F))
                            .texOffs(124, 35).addBox(left ? -1.05F : 0.05F, 2.2F, -1.55F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 2.8F, 0.0F, -1.05F, 0.0F, 0.15F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(76, 23).addBox(-3.5F, -2.4F, -0.9F, 7.0F, 5.0F, 7.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                        .texOffs(0, 54).addBox(-4.0F, -3.0F, 3.9F, 8.0F, 6.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, 6.0F, -0.1F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(26, 42).addBox(-3.0F, -2.0F, 0.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(40, 35).addBox(-3.5F, -2.5F, 4.1F, 7.0F, 5.0F, 2.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.6F, -0.06F, 0.0F, 0.0F));
        PartDefinition tailLower = tailMiddle.addOrReplaceChild("tail_lower", CubeListBuilder.create()
                        .texOffs(50, 42).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 6.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(88, 35).addBox(-2.5F, -2.0F, 4.1F, 5.0F, 4.0F, 2.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.8F, -0.1F, 0.0F, 0.0F));
        tailLower.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(58, 35).addBox(-1.5F, -1.0F, -0.2F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(66, 54).addBox(-1.0F, -1.0F, 4.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.8F, -0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(left ? -1.4F : -1.6F, -2.0F, -2.4F, 3.0F, 6.0F, 5.0F, new CubeDeformation(0.04F, -0.16F, -0.36F)),
                    PartPose.offset(2.4F * out, 15.4F, 2.0F));
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 11).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.22F, -0.22F, -0.02F))
                            .texOffs(102, 35).addBox(-1.5F, 4.2F, -2.3F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.02F, 0.12F, 0.02F))
                            .texOffs(38, 21).addBox(left ? 0.4F : -1.4F, 4.25F, -2.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.04F, 0.11F, 0.16F))
                            .texOffs(102, 54).addBox(-0.5F, 4.25F, -3.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.04F, 0.11F, -0.24F))
                            .texOffs(42, 21).addBox(left ? -1.4F : 0.4F, 4.25F, -2.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.04F, 0.11F, 0.16F)),
                    PartPose.offset(0.0F, 3.4F, 0.2F));
        }
        parts.addOrReplaceChild("ball", CubeListBuilder.create()
                        .texOffs(82, 0).addBox(-4.0F, -7.0F, -3.5F, 8.0F, 14.0F, 7.0F, new CubeDeformation(-0.36F, 0.04F, -0.06F))
                        .texOffs(38, 0).addBox(-4.0F, -3.5F, -7.0F, 8.0F, 7.0F, 14.0F, new CubeDeformation(-0.4F, -0.1F, 0.0F))
                        .texOffs(0, 0).addBox(-4.0F, -6.0F, -5.5F, 8.0F, 12.0F, 11.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F))
                        .texOffs(0, 23).addBox(-5.5F, -5.0F, -4.5F, 11.0F, 10.0F, 9.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F))
                        .texOffs(40, 23).addBox(-6.0F, -3.0F, -3.0F, 12.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                PartPose.offset(0.0F, 17.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A sugar glider, with the skin it sails on. Texture 64x64. */
    static LayerDefinition sugarGlider() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-2.0F, -2.05F, -4.8F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F, -0.35F, -0.4F))
                        .texOffs(22, 10).addBox(-2.5F, -2.15F, -0.6F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, -0.15F, -0.2F)),
                PartPose.offset(0.0F, 21.4F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-2.0F, -2.2F, -3.4F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F))
                        .texOffs(10, 27).addBox(-1.0F, -0.4F, -4.7F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(60, 10).addBox(-0.5F, -0.45F, -5.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.15F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -4.2F, 0.12F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 27).addBox(-1.0F, -2.5F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(1.5F * out, -1.6F, -0.9F, -0.2F, -0.35F * out, 0.45F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(42, 10).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.45F, -0.45F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 3.8F, -0.18F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(26, 0).addBox(-2.0F, -2.0F, -0.1F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.45F, -0.45F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, -0.05F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(16, 19).addBox(-1.5F, -1.5F, -0.4F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F))
                        .texOffs(18, 27).addBox(-1.0F, -1.0F, 3.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 5.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 19).addBox(left ? -0.95F : -1.05F, -0.75F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.35F, -0.25F, -0.3F))
                            .texOffs(50, 19).addBox(left ? -0.95F : -1.05F, 1.55F, -1.95F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, -0.15F, -0.45F)),
                    PartPose.offset(1.7F * out, 0.9F, -3.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 19).addBox(left ? -0.95F : -1.05F, -1.45F, -1.45F, 2.0F, 4.0F, 3.0F, new CubeDeformation(-0.25F, -0.45F, -0.25F))
                            .texOffs(0, 27).addBox(left ? -0.95F : -1.05F, 1.75F, -1.95F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.21F, -0.11F, -0.01F)),
                    PartPose.offset(1.8F * out, 0.7F, 2.6F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "sail", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 0).addBox(left ? -0.3F : -3.7F, -0.525F, -4.6F, 4.0F, 1.0F, 9.0F, new CubeDeformation(-0.1F, -0.275F, -0.2F))
                            .texOffs(0, 10).addBox(left ? 3.1F : -6.1F, -0.5F, -4.1F, 3.0F, 1.0F, 8.0F, new CubeDeformation(-0.22F, -0.22F, -0.12F)),
                    PartPose.offset(1.9F * out, 0.6F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A bushbaby, sat up on its springs of legs. Texture 64x64. */
    static LayerDefinition bushbaby() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 11).addBox(-2.5F, -6.8F, -1.95F, 5.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.25F))
                        .texOffs(34, 0).addBox(-2.5F, -3.1F, -2.4F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 19.95F, 0.0F, 0.18F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(12, 0).addBox(-3.0F, -4.4F, -2.7F, 6.0F, 5.0F, 5.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                        .texOffs(32, 20).addBox(-3.0F, -3.65F, -2.95F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F, -0.15F, 0.0F))
                        .texOffs(40, 20).addBox(0.0F, -3.65F, -2.95F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F, -0.15F, 0.0F))
                        .texOffs(48, 20).addBox(-1.0F, -1.7F, -3.8F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                PartPose.offset(0.0F, -6.4F, -0.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 20).addBox(left ? -1.45F : -1.55F, -4.6F, -0.5F, 3.0F, 5.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(2.0F * out, -3.4F, 0.2F, -0.1F, -0.25F * out, 0.62F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(54, 0).addBox(-1.0F, -6.2F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.6F, 1.8F, -1.75F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -7.4F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(-0.35F, -0.2F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -5.4F, 0.0F, 0.45F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(18, 11).addBox(-1.5F, -5.6F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(56, 20).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.5F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = body.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 20).addBox(left ? -0.95F : -1.05F, -1.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F)),
                    PartPose.offsetAndRotation(1.9F * out, -4.6F, -0.9F, -0.55F, 0.0F, -0.12F * out));
            arm.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 20).addBox(left ? -0.95F : -1.05F, -0.4F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                            .texOffs(0, 27).addBox(left ? -0.95F : -1.05F, 2.8F, -1.1F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.21F, -0.16F, -0.26F)),
                    PartPose.offsetAndRotation(0.0F, 3.2F, 0.0F, -0.6F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition thigh = body.addOrReplaceChild(side + "thigh", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 11).addBox(left ? -1.4F : -1.6F, -1.3F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.35F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(1.7F * out, -0.8F, 0.7F, -1.05F, -0.22F * out, 0.0F));
            PartDefinition shin = thigh.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 20).addBox(left ? -0.95F : -1.05F, -0.4F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 3.9F, 0.2F, 1.85F, 0.0F, 0.0F));
            shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 11).addBox(left ? -0.95F : -1.05F, -0.95F, -5.0F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.25F, -0.45F, -0.4F))
                            .texOffs(8, 27).addBox(left ? -1.45F : -1.55F, -0.5F, -5.8F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.45F, -0.05F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.0F, -0.98F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A fruit bat: its wings spread, and folded round it as a cloak. Texture 128x64. */
    static LayerDefinition fruitBat() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(34, 15).addBox(-2.5F, -2.4F, -5.0F, 5.0F, 5.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F))
                        .texOffs(112, 0).addBox(-2.0F, -1.9F, -1.9F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.3F))
                        .texOffs(104, 15).addBox(-2.0F, -1.4F, 1.3F, 4.0F, 3.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(88, 15).addBox(-2.0F, -2.1F, -3.3F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F))
                        .texOffs(48, 10).addBox(-1.0F, -0.6F, -5.9F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(116, 10).addBox(-1.0F, -0.75F, -6.35F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.05F, -0.15F)),
                PartPose.offset(0.0F, -0.4F, -4.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 10).addBox(-1.0F, -2.35F, -0.45F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.3F, -0.45F, -0.15F))
                            .texOffs(122, 10).addBox(-0.5F, -2.65F, -0.45F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.05F, -0.2F)),
                    PartPose.offsetAndRotation(1.3F * out, -1.5F, -0.7F, 0.0F, -0.3F * out, 0.35F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 15).addBox(left ? -0.3F : -8.7F, -0.5F, -0.7F, 9.0F, 1.0F, 8.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                            .texOffs(94, 10).addBox(left ? -0.7F : -9.3F, -0.5F, -1.3F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                    PartPose.offset(1.9F * out, -0.9F, -2.6F));
            wing.addOrReplaceChild(side + "wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 0).addBox(left ? -0.3F : -9.7F, -0.5F, -1.6F, 10.0F, 1.0F, 8.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F))
                            .texOffs(104, 21).addBox(left ? -0.6F : -9.4F, -0.5F, -1.9F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.1F))
                            .texOffs(64, 10).addBox(left ? -0.35F : -0.65F, -0.6F, -3.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.2F)),
                    PartPose.offset(8.6F * out, 0.0F, -1.0F));
        }
        body.addOrReplaceChild("cloak", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.45F, -1.65F, -5.5F, 2.0F, 5.0F, 10.0F, new CubeDeformation(-0.35F, -0.35F, -0.3F))
                        .texOffs(24, 0).addBox(1.45F, -1.65F, -5.5F, 2.0F, 5.0F, 10.0F, new CubeDeformation(-0.35F, -0.35F, -0.3F))
                        .texOffs(48, 0).addBox(-3.0F, 1.7F, -3.9F, 6.0F, 2.0F, 8.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F))
                        .texOffs(52, 15).addBox(-3.5F, -1.7F, -6.2F, 1.0F, 1.0F, 8.0F, new CubeDeformation(0.04F, 0.04F, -0.26F))
                        .texOffs(70, 15).addBox(2.5F, -1.7F, -6.2F, 1.0F, 1.0F, 8.0F, new CubeDeformation(0.04F, 0.04F, -0.26F))
                        .texOffs(70, 10).addBox(-3.5F, -1.4F, -7.1F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F))
                        .texOffs(76, 10).addBox(2.5F, -1.4F, -7.1F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 10).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 2.0F)
                            .texOffs(88, 10).addBox(-1.0F, -0.8F, 1.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.35F, -0.4F, -0.1F)),
                    PartPose.offset(1.0F * out, 0.3F, 3.6F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }
}
