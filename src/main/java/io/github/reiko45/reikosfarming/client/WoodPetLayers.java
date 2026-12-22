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
 * The shapes of the woodland animals and the small pets, built finer than their size in the world for the detail in their coats and faces.
 * Each is a tree of parts named for what they are. Laid out by the drawing tools the textures come from, so each box and its patch of the
 * texture always match.
 */
final class WoodPetLayers {
    static final ModelLayerLocation ROE_DEER = layer("roe_deer");
    static final ModelLayerLocation DORMOUSE = layer("dormouse");
    static final ModelLayerLocation PINE_MARTEN = layer("pine_marten");
    static final ModelLayerLocation CUCKOO = layer("cuckoo");
    static final ModelLayerLocation NIGHTINGALE = layer("nightingale");
    static final ModelLayerLocation CANARY = layer("canary");
    static final ModelLayerLocation BUDGIE = layer("budgie");
    static final ModelLayerLocation HAMSTER = layer("hamster");
    static final ModelLayerLocation HAMSTER_WHEEL = layer("hamster_wheel");
    static final ModelLayerLocation CUCKOO_CLOCK = layer("cuckoo_clock");

    private WoodPetLayers() {
    }

    private static ModelLayerLocation layer(String animal) {
        return new ModelLayerLocation(ReikosFarming.id(animal), "main");
    }

    /**
     * A roe deer: small and neat, no tail to speak of but a white rump, big ears, and short rough antlers with three points. Texture
     * 128x128.
     */
    static LayerDefinition roeDeer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -4.3F, -8.5F, 7.0F, 9.0F, 8.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                        .texOffs(30, 0).addBox(-3.0F, -4.4F, -1.9F, 6.0F, 8.0F, 7.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                        .texOffs(56, 0).addBox(-3.5F, -4.9F, 3.9F, 7.0F, 8.0F, 6.0F, new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, 9.8F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(104, 0).addBox(-2.0F, -10.8F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(82, 0).addBox(-2.5F, -4.8F, -3.0F, 5.0F, 7.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -6.8F, 0.42F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(16, 17).addBox(-2.5F, -3.8F, -3.8F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F))
                        .texOffs(76, 17).addBox(-2.0F, -2.2F, -6.8F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.45F, -0.1F, -0.2F))
                        .texOffs(20, 30).addBox(-1.5F, -2.4F, -7.55F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.15F, -0.45F)),
                PartPose.offset(0.0F, -9.4F, -0.3F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 17).addBox(-1.5F, -5.3F, -0.5F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, -0.05F))
                            .texOffs(120, 10).addBox(-1.0F, -6.35F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.25F, -0.1F))
                            .texOffs(52, 30).addBox(-1.0F, -1.3F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(1.7F * out, -2.9F, 0.9F, -0.12F, -0.45F * out, 0.62F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition antler = head.addOrReplaceChild(side + "antler", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 17).addBox(-1.0F, -1.3F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                            .texOffs(116, 17).addBox(-0.5F, -5.6F, -0.5F, 1.0F, 5.0F, 1.0F),
                    PartPose.offsetAndRotation(1.05F * out, -3.2F, -0.5F, 0.02F, 0.0F, 0.16F * out));
            antler.addOrReplaceChild(side + "tine_front", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 30).addBox(-0.5F, -2.8F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, -3.2F, -0.2F, 0.95F, 0.0F, 0.0F));
            antler.addOrReplaceChild(side + "tine_top", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 30).addBox(-0.5F, -2.75F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -5.3F, 0.0F, 0.3F, 0.0F, -0.08F * out));
            antler.addOrReplaceChild(side + "tine_back", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 30).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, -4.9F, 0.1F, -0.95F, 0.0F, 0.1F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(92, 17).addBox(-1.5F, -0.1F, -4.1F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 0.4F, -2.6F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(60, 17).addBox(-3.0F, -2.9F, -0.95F, 6.0F, 6.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.45F))
                        .texOffs(42, 30).addBox(-2.0F, 2.2F, -0.75F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.065F, -0.165F, -0.015F)),
                PartPose.offset(0.0F, -1.0F, 9.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 17).addBox(left ? -1.45F : -1.55F, -2.2F, -2.0F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F)),
                    PartPose.offset(1.95F * out, 12.6F, -5.6F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 17).addBox(left ? -0.95F : -1.05F, -0.6F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, -0.2F)),
                    PartPose.offset(0.0F, 4.2F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 30).addBox(left ? -0.95F : -1.05F, -0.3F, -1.75F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.35F)),
                    PartPose.offset(0.0F, 5.8F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 17).addBox(left ? -1.4F : -1.6F, -2.5F, -2.6F, 3.0F, 8.0F, 5.0F, new CubeDeformation(-0.03F, -0.03F, 0.07F)),
                    PartPose.offset(2.05F * out, 10.8F, 6.6F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 0).addBox(left ? -0.95F : -1.05F, -0.7F, -1.05F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.25F, -0.3F, -0.05F)),
                    PartPose.offset(0.0F, 5.0F, 1.2F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 30).addBox(left ? -0.95F : -1.05F, -0.3F, -1.85F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.35F)),
                    PartPose.offset(0.0F, 6.8F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A dormouse: round, golden, with great black eyes and a furry tail as long as itself. Texture 64x64. */
    static LayerDefinition dormouse() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-3.0F, -2.9F, -4.5F, 6.0F, 5.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(24, 0).addBox(-3.5F, -3.6F, -1.0F, 7.0F, 6.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(38, 12).addBox(-2.5F, -2.9F, 3.3F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 21.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -4.0F, -4.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(14, 22).addBox(-2.5F, -4.1F, -3.2F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F))
                        .texOffs(44, 22).addBox(-2.0F, -1.6F, -5.2F, 4.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(42, 20).addBox(-1.0F, -1.65F, -5.7F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, -1.0F, -3.7F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 29).addBox(-1.0F, -1.1F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.45F, 0.0F, 0.0F)),
                    PartPose.offset(2.75F * out, -1.75F, -2.3F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "lid", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 22).addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F, new CubeDeformation(-0.31F, -0.33F, -0.33F)),
                    PartPose.offset(2.75F * out, -1.75F, -2.3F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 29).addBox(-1.5F, -2.45F, -0.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.25F, -0.15F))
                            .texOffs(48, 20).addBox(-1.0F, -2.8F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F)),
                    PartPose.offsetAndRotation(2.0F * out, -3.2F, 0.8F, -0.12F, -0.3F * out, 0.42F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition whiskers = head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 8).addBox(left ? -0.2F : -4.8F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.42F, -0.42F)),
                    PartPose.offsetAndRotation(1.1F * out, -0.1F, -4.6F, 0.0F, -0.35F * out, 0.0F));
            whiskers.addOrReplaceChild(side + "whisker_up", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 20).addBox(left ? -0.022F : -3.978F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.022F, -0.42F, -0.42F)),
                    PartPose.offsetAndRotation(0.0F, -0.4F, 0.0F, 0.0F, -0.1F * out, -0.24F * out));
            whiskers.addOrReplaceChild(side + "whisker_low", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 20).addBox(left ? -0.022F : -3.978F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.022F, -0.42F, -0.42F)),
                    PartPose.offsetAndRotation(0.0F, 0.4F, 0.0F, 0.0F, 0.05F * out, 0.24F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-1.5F, -1.5F, -0.7F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.9F, 4.4F, 0.12F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(22, 12).addBox(-1.5F, -1.5F, -0.6F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 3.8F));
        tailMiddle.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-1.5F, -1.5F, -0.6F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(38, 29).addBox(-1.0F, -1.0F, 2.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 3.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 22).addBox(left ? -0.95F : -1.05F, -0.8F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                            .texOffs(12, 29).addBox(left ? -0.95F : -1.05F, 1.4F, -2.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.2F, -0.4F)),
                    PartPose.offset(1.9F * out, 0.3F, -2.2F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 12).addBox(left ? -0.9F : -1.1F, -2.1F, -1.9F, 2.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                            .texOffs(0, 29).addBox(left ? -0.85F : -1.15F, 0.3F, -2.7F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.2F, -0.3F)),
                    PartPose.offset(2.2F * out, 1.4F, 2.4F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A pine marten: long and low, chocolate with a cream bib, round ears with a pale rim, and a bushy tail. Texture 128x64. */
    static LayerDefinition pineMarten() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -3.2F, -7.5F, 5.0F, 6.0F, 10.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                PartPose.offset(0.0F, 16.5F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-2.5F, -2.4F, -4.8F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -6.6F, -0.3F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(100, 0).addBox(-3.0F, -3.2F, -3.4F, 6.0F, 5.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(90, 16).addBox(-1.5F, -1.65F, -5.8F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.45F, 0.0F))
                        .texOffs(122, 0).addBox(-1.0F, -1.9F, -6.35F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -3.6F, 0.12F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 26).addBox(-1.5F, -2.25F, -0.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.35F, -0.05F))
                            .texOffs(122, 3).addBox(-1.0F, -2.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(2.1F * out, -2.7F, 0.2F, -0.05F, -0.28F * out, 0.34F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(110, 16).addBox(-1.5F, -0.2F, -2.8F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, 0.7F, -2.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "lid", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 26).addBox(-0.5F, -1.0F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.38F, 0.0F, 0.0F)),
                    PartPose.offset(2.62F * out, -1.4F, -1.7F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition whiskers = head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 11).addBox(left ? -0.2F : -3.8F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.42F, -0.42F)),
                    PartPose.offsetAndRotation(1.4F * out, 0.0F, -5.0F, 0.0F, -0.35F * out, 0.0F));
            whiskers.addOrReplaceChild(side + "whisker_up", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 11).addBox(left ? -0.452F : -3.548F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.452F, -0.42F, -0.42F)),
                    PartPose.offsetAndRotation(0.0F, -0.4F, 0.0F, 0.0F, -0.1F * out, -0.24F * out));
            whiskers.addOrReplaceChild(side + "whisker_low", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 11).addBox(left ? -0.452F : -3.548F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.452F, -0.42F, -0.42F)),
                    PartPose.offsetAndRotation(0.0F, 0.4F, 0.0F, 0.0F, 0.05F * out, 0.24F * out));
        }
        PartDefinition rump = body.addOrReplaceChild("rump", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-3.0F, -3.3F, -1.4F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 2.2F));
        PartDefinition tail = rump.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 3.0F, 7.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, 5.0F, -0.42F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(78, 0).addBox(-2.0F, -2.0F, -0.8F, 4.0F, 4.0F, 7.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.2F, 0.12F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(34, 16).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F))
                        .texOffs(16, 26).addBox(-1.5F, -1.0F, 3.8F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 5.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = rump.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 16).addBox(left ? -1.4F : -1.6F, -2.4F, -2.0F, 3.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                    PartPose.offset(2.0F * out, 0.8F, 3.2F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 16).addBox(left ? -0.9F : -1.1F, -0.5F, -1.1F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F)),
                    PartPose.offset(0.0F, 2.6F, 0.9F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 16).addBox(left ? -1.4F : -1.6F, -0.7F, -2.7F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                    PartPose.offset(0.0F, 3.2F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 16).addBox(left ? -0.9F : -1.1F, -1.7F, -1.5F, 2.0F, 6.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                    PartPose.offset(1.8F * out, 1.0F, -4.8F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 26).addBox(left ? -0.95F : -1.05F, -0.5F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.15F, -0.3F, -0.1F))
                            .texOffs(76, 16).addBox(left ? -1.4F : -1.6F, 1.3F, -2.6F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F)),
                    PartPose.offset(0.0F, 3.6F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A cuckoo: slim and grey, barred below like a hawk, with a long tail with white spots. Texture 128x64. */
    static LayerDefinition cuckoo() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.05F, -4.5F, 6.0F, 6.0F, 9.0F, new CubeDeformation(-0.462F, -0.35F, -0.34F))
                        .texOffs(100, 0).addBox(-2.5F, -3.35F, -3.85F, 5.0F, 1.0F, 9.0F, new CubeDeformation(-0.4696F, -0.05F, -0.47F))
                        .texOffs(32, 15).addBox(-2.5F, 2.25F, -3.76F, 5.0F, 1.0F, 7.0F, new CubeDeformation(-0.4696F, -0.05F, -0.38F))
                        .texOffs(90, 15).addBox(-2.5F, -2.5F, -5.51F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.4188F, -0.4F, -0.35F))
                        .texOffs(104, 15).addBox(-2.0F, -2.45F, 3.495F, 4.0F, 4.0F, 3.0F, new CubeDeformation(-0.1726F, -0.25F, -0.265F)),
                PartPose.offsetAndRotation(0.0F, 17.0F, 0.0F, -0.16F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(74, 15).addBox(-2.0F, -2.6F, -2.047F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.284F, -0.2F, -0.073F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -3.666F, 0.08F, 0.0F, 0.0F));
        PartDefinition head = neck1.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-2.0F, -3.95F, -3.064F, 4.0F, 5.0F, 5.0F, new CubeDeformation(-0.05F, -0.25F, -0.15F))
                        .texOffs(80, 25).addBox(-2.0F, -4.35F, -2.423F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.44F, -0.05F, -0.308F))
                        .texOffs(96, 25).addBox(-1.5F, -3.295F, 1.454F, 3.0F, 4.0F, 1.0F, new CubeDeformation(-0.018F, -0.335F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -1.9F, -0.2F, 0.08F, 0.0F, 0.0F));
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(26, 32).addBox(-1.0F, -1.15F, -1.675F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.45F, -0.19F))
                        .texOffs(90, 12).addBox(-0.5F, -0.675F, -3.025F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.14F, -0.125F, -0.325F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, -2.914F, 0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(112, 25).addBox(-1.0F, -0.225F, -2.634F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.496F, -0.225F, -0.258F)),
                PartPose.offset(0.0F, -0.55F, -2.82F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(56, 15).addBox(-1.0F, -0.5F, -0.8625F, 2.0F, 1.0F, 7.0F, new CubeDeformation(-0.04F, -0.05F, -0.4625F))
                        .texOffs(50, 0).addBox(-1.5F, -0.425F, 3.775F, 3.0F, 1.0F, 10.0F, new CubeDeformation(-0.3F, -0.225F, -0.275F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, 4.94F, 0.06F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            tail.addOrReplaceChild(side + "tail_side", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 0).addBox(left ? -0.9F : -1.1F, -0.45F, -0.4F, 2.0F, 1.0F, 10.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(0.9F * out, 0.1F, 1.0F, 0.0F, 0.12F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 0).addBox(left ? -0.8F : -1.2F, -0.2F, -0.32F, 2.0F, 4.0F, 8.0F, new CubeDeformation(-0.45F, -0.2F, -0.32F))
                            .texOffs(18, 15).addBox(left ? -0.35F : -0.65F, 0.45F, 5.48F, 1.0F, 3.0F, 6.0F, new CubeDeformation(-0.05F, -0.15F, -0.28F))
                            .texOffs(0, 25).addBox(left ? -0.35F : -0.65F, 1.05F, 9.82F, 1.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.25F, -0.42F)),
                    PartPose.offsetAndRotation(2.388F * out, -2.4F, -3.38F, -0.2F, 0.05F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 12).addBox(left ? -0.2F : -9.8F, -0.5F, -0.7F, 10.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                            .texOffs(0, 32).addBox(left ? -0.2F : -9.8F, -0.5F, 0.96F, 10.0F, 1.0F, 3.0F, new CubeDeformation(-0.2F, -0.12F, -0.24F))
                            .texOffs(48, 25).addBox(left ? -0.2F : -9.8F, 0.0F, -0.2F, 10.0F, 0.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                    PartPose.offset(2.238F * out, -2.0F, -3.12F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 12).addBox(left ? -0.3296F : -7.6704F, -0.5F, -0.7F, 8.0F, 1.0F, 2.0F, new CubeDeformation(-0.3296F, -0.1F, -0.2F))
                            .texOffs(74, 12).addBox(left ? -0.04F : -5.96F, -0.5F, 0.972F, 6.0F, 1.0F, 2.0F, new CubeDeformation(-0.04F, -0.2F, -0.028F))
                            .texOffs(12, 25).addBox(left ? -0.08F : -11.92F, 0.0F, -0.3F, 12.0F, 0.0F, 6.0F, new CubeDeformation(-0.08F, 0.0F, -0.3F)),
                    PartPose.offset(9.6F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 15).addBox(-1.0F, -1.63F, -1.5F, 2.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F))
                            .texOffs(104, 25).addBox(-1.0F, 0.705F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.388F, -0.205F, -0.252F)),
                    PartPose.offset(1.175F * out, 19.4F, 0.7F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 12).addBox(-0.5F, -1.8F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                    PartPose.offset(0.0F, 4.5F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 32).addBox(-0.5F, -0.76F, -2.32F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.14F, -0.48F))
                            .texOffs(106, 12).addBox(-0.5F, -0.67F, -2.74F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 32).addBox(-0.5F, -0.76F, -2.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.01F, -0.07F, -0.23F))
                            .texOffs(110, 12).addBox(-0.5F, -0.67F, -3.1F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 32).addBox(-0.5F, -0.76F, -2.32F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.06F, 0.0F, -0.34F))
                            .texOffs(114, 12).addBox(-0.5F, -0.67F, -2.74F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 12).addBox(-0.5F, -0.76F, -1.55F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.13F, 0.07F, -0.04F))
                            .texOffs(118, 12).addBox(-0.5F, -0.67F, -2.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A nightingale: plain brown, but for its rusty tail and its great dark eye. Texture 64x64. */
    static LayerDefinition nightingale() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.05F, -3.5F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F))
                        .texOffs(0, 13).addBox(-2.5F, -3.35F, -3.0F, 5.0F, 1.0F, 7.0F, new CubeDeformation(-0.34F, -0.05F, -0.4F))
                        .texOffs(0, 28).addBox(-2.5F, 2.25F, -2.7F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.34F, -0.05F, -0.1F))
                        .texOffs(0, 21).addBox(-2.5F, -2.5F, -4.55F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.286F, -0.4F, -0.35F))
                        .texOffs(20, 28).addBox(-2.0F, -2.45F, 2.75F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.056F, -0.25F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 17.0F, 0.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-2.0F, -2.6F, -2.046F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.064F, -0.2F, -0.114F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -3.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition head = neck1.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(26, 0).addBox(-2.5F, -4.1F, -3.052F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.265F, -0.065F, -0.165F))
                        .texOffs(32, 28).addBox(-2.0F, -4.65F, -2.414F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.24F, -0.05F, -0.344F))
                        .texOffs(0, 34).addBox(-2.0F, -3.4F, 1.422F, 4.0F, 4.0F, 1.0F, new CubeDeformation(-0.328F, -0.2F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -1.9F, -0.2F, 0.25F, 0.0F, 0.0F));
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-1.0F, -1.15F, -1.675F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.45F, -0.19F))
                        .texOffs(54, 10).addBox(-0.5F, -0.675F, -3.025F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.14F, -0.125F, -0.325F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, -2.852F, 0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(52, 34).addBox(-1.0F, -0.225F, -2.634F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.496F, -0.225F, -0.258F)),
                PartPose.offset(0.0F, -0.55F, -2.76F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(48, 28).addBox(-1.5F, -0.5F, -0.69F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.46F, -0.05F, -0.29F))
                        .texOffs(36, 13).addBox(-1.5F, -0.425F, 1.94F, 3.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F, -0.225F, -0.34F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, 3.8F, 0.42F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 13).addBox(left ? -0.8F : -1.2F, -0.2F, -0.022F, 2.0F, 4.0F, 4.0F, new CubeDeformation(-0.45F, -0.2F, -0.022F))
                            .texOffs(54, 13).addBox(left ? -0.35F : -0.65F, 0.45F, 3.058F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.05F, -0.15F, -0.038F))
                            .texOffs(10, 34).addBox(left ? -0.35F : -0.65F, 1.05F, 5.122F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.25F, -0.382F)),
                    PartPose.offsetAndRotation(2.55F * out, -2.4F, -2.6F, -0.04F, 0.05F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 10).addBox(left ? -0.42F : -5.58F, -0.5F, -0.7F, 6.0F, 1.0F, 2.0F, new CubeDeformation(-0.42F, 0.0F, 0.0F))
                            .texOffs(34, 34).addBox(left ? -0.42F : -5.58F, -0.5F, 0.96F, 6.0F, 1.0F, 3.0F, new CubeDeformation(-0.42F, -0.12F, -0.24F))
                            .texOffs(40, 21).addBox(left ? -0.42F : -5.58F, 0.0F, -0.2F, 6.0F, 0.0F, 6.0F, new CubeDeformation(-0.42F, 0.0F, -0.2F)),
                    PartPose.offset(2.4F * out, -2.0F, -2.4F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 10).addBox(left ? -0.0272F : -3.9728F, -0.5F, -0.7F, 4.0F, 1.0F, 2.0F, new CubeDeformation(-0.0272F, -0.1F, -0.2F))
                            .texOffs(32, 39).addBox(left ? -0.409F : -3.591F, -0.5F, 0.972F, 4.0F, 1.0F, 2.0F, new CubeDeformation(-0.409F, -0.2F, -0.028F))
                            .texOffs(14, 21).addBox(left ? -0.318F : -6.682F, 0.0F, -0.3F, 7.0F, 0.0F, 6.0F, new CubeDeformation(-0.318F, 0.0F, -0.3F)),
                    PartPose.offset(5.16F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 34).addBox(-1.0F, -1.63F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, -0.2F, 0.0F))
                            .texOffs(26, 34).addBox(-1.0F, 0.805F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.354F, -0.105F, -0.32F)),
                    PartPose.offset(1.25F * out, 19.2F, 0.7F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 10).addBox(-0.5F, -1.8F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                    PartPose.offset(0.0F, 4.7F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 39).addBox(-0.5F, -0.76F, -2.366F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.14F, -0.434F))
                            .texOffs(46, 8).addBox(-0.5F, -0.67F, -2.832F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 39).addBox(-0.5F, -0.76F, -2.555F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.01F, -0.07F, -0.175F))
                            .texOffs(50, 8).addBox(-0.5F, -0.67F, -3.21F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 39).addBox(-0.5F, -0.76F, -2.366F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.06F, 0.0F, -0.294F))
                            .texOffs(54, 8).addBox(-0.5F, -0.67F, -2.832F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 39).addBox(-0.5F, -0.76F, -1.5825F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.13F, 0.07F, -0.0075F))
                            .texOffs(58, 8).addBox(-0.5F, -0.67F, -2.265F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A canary: small and round, with a short pink bill and a notched tail. Texture 64x64. */
    static LayerDefinition canary() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.05F, -3.5F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F))
                        .texOffs(0, 13).addBox(-2.5F, -3.35F, -3.0F, 5.0F, 1.0F, 7.0F, new CubeDeformation(-0.34F, -0.05F, -0.4F))
                        .texOffs(0, 28).addBox(-2.5F, 2.25F, -2.7F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.34F, -0.05F, -0.1F))
                        .texOffs(42, 13).addBox(-2.5F, -2.5F, -4.55F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.286F, -0.4F, -0.35F))
                        .texOffs(36, 28).addBox(-2.0F, -2.45F, 2.75F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.056F, -0.25F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 17.0F, 0.0F, -0.72F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(24, 13).addBox(-2.5F, -2.6F, -2.046F, 5.0F, 4.0F, 4.0F, new CubeDeformation(-0.476F, -0.2F, -0.114F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -3.0F, 0.36F, 0.0F, 0.0F));
        PartDefinition head = neck1.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(26, 0).addBox(-2.5F, -4.15F, -3.052F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(48, 28).addBox(-2.0F, -4.75F, -2.414F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.16F, -0.05F, -0.344F))
                        .texOffs(14, 34).addBox(-2.0F, -3.435F, 1.422F, 4.0F, 4.0F, 1.0F, new CubeDeformation(-0.252F, -0.155F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -1.9F, -0.2F, 0.36F, 0.0F, 0.0F));
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-1.0F, -1.15F, -1.475F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, -0.45F, -0.43F))
                        .texOffs(56, 18).addBox(-1.0F, -0.675F, -1.925F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.49F, -0.125F, -0.025F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, -2.852F, 0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(56, 10).addBox(-1.0F, -0.225F, -1.798F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.286F, -0.225F, -0.126F)),
                PartPose.offset(0.0F, -0.55F, -2.76F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-1.5F, -0.5F, -0.87F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.46F, -0.05F, -0.47F))
                        .texOffs(20, 28).addBox(-1.5F, -0.425F, 1.92F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.225F, -0.12F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, 3.8F, 0.3F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 0).addBox(left ? -0.8F : -1.2F, -0.2F, -0.384F, 2.0F, 4.0F, 5.0F, new CubeDeformation(-0.45F, -0.2F, -0.384F))
                            .texOffs(0, 21).addBox(left ? -0.35F : -0.65F, 0.45F, 2.876F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.05F, -0.15F, -0.436F))
                            .texOffs(56, 13).addBox(left ? -0.35F : -0.65F, 1.05F, 5.584F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.25F, -0.304F)),
                    PartPose.offsetAndRotation(2.55F * out, -2.4F, -2.6F, -0.04F, 0.05F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 10).addBox(left ? -0.24F : -5.76F, -0.5F, -0.7F, 6.0F, 1.0F, 2.0F, new CubeDeformation(-0.24F, 0.0F, 0.0F))
                            .texOffs(40, 34).addBox(left ? -0.24F : -5.76F, -0.5F, 0.96F, 6.0F, 1.0F, 3.0F, new CubeDeformation(-0.24F, -0.12F, -0.24F))
                            .texOffs(36, 21).addBox(left ? -0.24F : -5.76F, 0.0F, -0.2F, 6.0F, 0.0F, 6.0F, new CubeDeformation(-0.24F, 0.0F, -0.2F)),
                    PartPose.offset(2.4F * out, -2.0F, -2.4F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 10).addBox(left ? -0.3895F : -4.6105F, -0.5F, -0.7F, 5.0F, 1.0F, 2.0F, new CubeDeformation(-0.3895F, -0.1F, -0.2F))
                            .texOffs(32, 39).addBox(left ? -0.298F : -3.702F, -0.5F, 0.972F, 4.0F, 1.0F, 2.0F, new CubeDeformation(-0.298F, -0.2F, -0.028F))
                            .texOffs(10, 21).addBox(left ? -0.096F : -6.904F, 0.0F, -0.3F, 7.0F, 0.0F, 6.0F, new CubeDeformation(-0.096F, 0.0F, -0.3F)),
                    PartPose.offset(5.52F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 34).addBox(-1.0F, -1.63F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, -0.2F, 0.0F))
                            .texOffs(32, 34).addBox(-1.0F, 0.755F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.354F, -0.155F, -0.32F)),
                    PartPose.offset(1.25F * out, 19.3F, 0.7F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 0).addBox(-0.5F, -1.8F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                    PartPose.offset(0.0F, 4.6F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 39).addBox(-0.5F, -0.76F, -2.32F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.14F, -0.48F))
                            .texOffs(60, 3).addBox(-0.5F, -0.67F, -2.74F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 39).addBox(-0.5F, -0.76F, -2.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.01F, -0.07F, -0.23F))
                            .texOffs(60, 5).addBox(-0.5F, -0.67F, -3.1F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 39).addBox(-0.5F, -0.76F, -2.32F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.06F, 0.0F, -0.34F))
                            .texOffs(60, 7).addBox(-0.5F, -0.67F, -2.74F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 34).addBox(-0.5F, -0.76F, -1.55F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.13F, 0.07F, -0.04F))
                            .texOffs(60, 21).addBox(-0.5F, -0.67F, -2.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A budgie: a hooked bill with its nostrils over it, scalloped wings, spots at its throat and a long thin tail. Texture 64x64. */
    static LayerDefinition budgie() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.05F, -3.5F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F))
                        .texOffs(20, 13).addBox(-2.5F, -3.35F, -3.0F, 5.0F, 1.0F, 7.0F, new CubeDeformation(-0.34F, -0.05F, -0.4F))
                        .texOffs(26, 29).addBox(-2.5F, 2.25F, -2.7F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.34F, -0.05F, -0.1F))
                        .texOffs(0, 22).addBox(-2.5F, -2.5F, -4.55F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.286F, -0.4F, -0.35F))
                        .texOffs(52, 22).addBox(-2.0F, -2.45F, 2.75F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.056F, -0.25F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 17.0F, 0.0F, -0.8F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(44, 13).addBox(-2.5F, -2.6F, -2.047F, 5.0F, 4.0F, 4.0F, new CubeDeformation(-0.476F, -0.2F, -0.073F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -3.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition head = neck1.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(26, 0).addBox(-2.5F, -4.8F, -3.064F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.2F, -0.4F, -0.15F))
                        .texOffs(0, 35).addBox(-2.0F, -5.05F, -2.423F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.16F, -0.05F, -0.308F))
                        .texOffs(16, 35).addBox(-2.0F, -3.54F, 1.454F, 4.0F, 4.0F, 1.0F, new CubeDeformation(-0.252F, -0.02F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -1.9F, -0.2F, 0.4F, 0.0F, 0.0F));
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(50, 35).addBox(-1.0F, -0.8F, -1.35F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F, -0.2F, -0.35F))
                        .texOffs(60, 3).addBox(-0.5F, 0.6F, -1.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, 0.0F, -0.1F))
                        .texOffs(46, 9).addBox(-1.0F, -1.225F, -0.7F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.125F, -0.05F)),
                PartPose.offset(0.0F, -1.6F, -2.9F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(60, 5).addBox(-0.5F, -0.225F, -0.878F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.003F, -0.19F, -0.051F)),
                PartPose.offset(0.0F, -0.55F, -2.82F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(46, 29).addBox(-1.0F, -0.5F, -0.56F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.28F, -0.05F, -0.16F))
                        .texOffs(0, 13).addBox(-1.0F, -0.425F, 2.76F, 2.0F, 1.0F, 8.0F, new CubeDeformation(-0.1F, -0.225F, -0.36F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, 3.8F, 0.42F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 0).addBox(left ? -0.8F : -1.2F, -0.2F, -0.085F, 2.0F, 4.0F, 5.0F, new CubeDeformation(-0.45F, -0.2F, -0.085F))
                            .texOffs(14, 22).addBox(left ? -0.35F : -0.65F, 0.45F, 3.565F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.05F, -0.15F, -0.215F))
                            .texOffs(26, 35).addBox(left ? -0.35F : -0.65F, 1.05F, 6.585F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.25F, -0.135F)),
                    PartPose.offsetAndRotation(2.55F * out, -2.4F, -2.6F, -0.04F, 0.05F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 40).addBox(left ? -0.35F : -6.65F, -0.5F, -0.7F, 7.0F, 1.0F, 2.0F, new CubeDeformation(-0.35F, 0.0F, 0.0F))
                            .texOffs(0, 40).addBox(left ? -0.35F : -6.65F, -0.5F, 0.96F, 7.0F, 1.0F, 3.0F, new CubeDeformation(-0.35F, -0.12F, -0.24F))
                            .texOffs(0, 29).addBox(left ? -0.35F : -6.65F, 0.0F, -0.2F, 7.0F, 0.0F, 6.0F, new CubeDeformation(-0.35F, 0.0F, -0.2F)),
                    PartPose.offset(2.4F * out, -2.0F, -2.4F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 44).addBox(left ? -0.0913F : -4.9087F, -0.5F, -0.7F, 5.0F, 1.0F, 2.0F, new CubeDeformation(-0.0913F, -0.1F, -0.2F))
                            .texOffs(14, 44).addBox(left ? -0.0575F : -3.9425F, -0.5F, 0.972F, 4.0F, 1.0F, 2.0F, new CubeDeformation(-0.0575F, -0.2F, -0.028F))
                            .texOffs(24, 22).addBox(left ? -0.115F : -7.885F, 0.0F, -0.3F, 8.0F, 0.0F, 6.0F, new CubeDeformation(-0.115F, 0.0F, -0.3F)),
                    PartPose.offset(6.3F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 35).addBox(-1.0F, -1.63F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, -0.2F, 0.0F))
                            .texOffs(42, 35).addBox(-1.0F, 0.705F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.354F, -0.205F, -0.32F)),
                    PartPose.offset(1.25F * out, 19.4F, 0.7F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 0).addBox(-0.5F, -1.8F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                    PartPose.offset(0.0F, 4.5F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 40).addBox(-0.5F, -0.76F, -2.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.14F, -0.4F))
                            .texOffs(60, 7).addBox(-0.5F, -0.67F, -2.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.38F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 40).addBox(-0.5F, -0.76F, -2.32F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.01F, -0.07F, -0.41F))
                            .texOffs(52, 9).addBox(-0.5F, -0.67F, -2.74F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.38F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back_out", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 35).addBox(-0.5F, -0.76F, -1.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.06F, 0.0F, -0.01F))
                            .texOffs(56, 9).addBox(-0.5F, -0.67F, -2.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.6916F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back_in", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 40).addBox(-0.5F, -0.76F, -1.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.13F, 0.07F, -0.09F))
                            .texOffs(60, 9).addBox(-0.5F, -0.67F, -2.1F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.5916F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A hamster: hardly more than a ball, with cheeks that fill up, and next to no tail. Texture 64x64. */
    static LayerDefinition hamster() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-3.0F, -2.95F, -4.4F, 6.0F, 5.0F, 4.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(0, 0).addBox(-3.5F, -3.7F, -1.8F, 7.0F, 6.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(48, 0).addBox(-3.0F, -3.05F, 3.15F, 6.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F)),
                PartPose.offset(0.0F, 22.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(26, 0).addBox(-3.0F, -3.15F, -3.1F, 6.0F, 5.0F, 5.0F, new CubeDeformation(-0.165F, -0.015F, -0.065F))
                        .texOffs(42, 12).addBox(-2.5F, -3.65F, -2.4F, 5.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.05F, -0.1F))
                        .texOffs(12, 21).addBox(-1.5F, -1.25F, -4.3F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.25F, -0.2F))
                        .texOffs(52, 10).addBox(-1.0F, -1.3F, -4.6F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.45F, -0.1F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, -3.6F, 0.06F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 21).addBox(-0.5F, -1.0F, -1.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offset(2.7F * out, -1.2F, -1.9F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "lid", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 21).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.42F, 0.0F, -0.4F)),
                    PartPose.offset(2.7F * out, -1.2F, -1.9F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 7).addBox(-1.5F, -1.7F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                            .texOffs(58, 10).addBox(-1.0F, -2.25F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.15F, -0.25F)),
                    PartPose.offsetAndRotation(1.9F * out, -2.8F, 0.7F, -0.1F, -0.35F * out, 0.5F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "cheek", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 12).addBox(left ? -0.85F : -1.15F, -1.45F, -1.5F, 2.0F, 3.0F, 3.0F, new CubeDeformation(-0.01F, -0.21F, 0.14F)),
                    PartPose.offset(2.2F * out, 0.6F, -1.6F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition whiskers = head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 10).addBox(left ? -0.3F : -3.7F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.42F, -0.42F)),
                    PartPose.offsetAndRotation(1.2F * out, 0.1F, -3.7F, 0.0F, -0.35F * out, 0.0F));
            whiskers.addOrReplaceChild(side + "whisker_up", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 10).addBox(left ? -0.038F : -2.962F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.038F, -0.42F, -0.42F)),
                    PartPose.offsetAndRotation(0.0F, -0.4F, 0.0F, 0.0F, -0.1F * out, -0.24F * out));
            whiskers.addOrReplaceChild(side + "whisker_low", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 10).addBox(left ? -0.038F : -2.962F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.038F, -0.42F, -0.42F)),
                    PartPose.offsetAndRotation(0.0F, 0.4F, 0.0F, 0.0F, 0.05F * out, 0.24F * out));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(56, 7).addBox(-0.5F, -0.5F, -0.55F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 0.6F, 4.6F, 0.3F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 21).addBox(left ? -0.95F : -1.05F, -0.65F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.05F, -0.2F))
                            .texOffs(32, 21).addBox(left ? -0.95F : -1.05F, 0.8F, -1.95F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.23F, -0.13F, -0.38F)),
                    PartPose.offset(1.9F * out, 0.4F, -2.4F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 12).addBox(left ? -0.85F : -1.15F, -1.65F, -2.0F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.02F, 0.02F, -0.23F))
                            .texOffs(0, 21).addBox(left ? -0.85F : -1.15F, 0.0F, -2.7F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.2F, -0.4F)),
                    PartPose.offset(2.3F * out, 1.2F, 2.4F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** The hamster's wheel, on its axle: two rims, twelve rungs, and spokes at the back. Texture 64x64. */
    static LayerDefinition hamsterWheel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition wheel = parts.addOrReplaceChild("wheel", CubeListBuilder.create()
                        .texOffs(10, 11).addBox(-1.0F, -1.0F, 1.35F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, -0.05F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        wheel.addOrReplaceChild("segment_0", CubeListBuilder.create()
                        .texOffs(16, 11).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(24, 11).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(12, 0).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F))
                        .texOffs(0, 0).addBox(-0.5F, -4.55F, 1.25F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.25F, -0.35F, -0.35F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        wheel.addOrReplaceChild("segment_1", CubeListBuilder.create()
                        .texOffs(32, 11).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(40, 11).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(22, 0).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.5236F));
        wheel.addOrReplaceChild("segment_2", CubeListBuilder.create()
                        .texOffs(48, 11).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(56, 11).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(32, 0).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0472F));
        wheel.addOrReplaceChild("segment_3", CubeListBuilder.create()
                        .texOffs(10, 14).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(18, 14).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(42, 0).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        wheel.addOrReplaceChild("segment_4", CubeListBuilder.create()
                        .texOffs(26, 14).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(34, 14).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(52, 0).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F))
                        .texOffs(4, 0).addBox(-0.5F, -4.55F, 1.25F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.25F, -0.35F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0944F));
        wheel.addOrReplaceChild("segment_5", CubeListBuilder.create()
                        .texOffs(42, 14).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(50, 14).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(0, 6).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.618F));
        wheel.addOrReplaceChild("segment_6", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(8, 16).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(10, 6).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.1416F));
        wheel.addOrReplaceChild("segment_7", CubeListBuilder.create()
                        .texOffs(16, 16).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(24, 16).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(20, 6).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.6652F));
        wheel.addOrReplaceChild("segment_8", CubeListBuilder.create()
                        .texOffs(32, 16).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(40, 16).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(30, 6).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F))
                        .texOffs(8, 0).addBox(-0.5F, -4.55F, 1.25F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.25F, -0.35F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 4.1888F));
        wheel.addOrReplaceChild("segment_9", CubeListBuilder.create()
                        .texOffs(48, 16).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(56, 16).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(40, 6).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 4.7124F));
        wheel.addOrReplaceChild("segment_10", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(8, 18).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(50, 6).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 5.236F));
        wheel.addOrReplaceChild("segment_11", CubeListBuilder.create()
                        .texOffs(16, 18).addBox(-1.5F, -4.75F, -2.15F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(24, 18).addBox(-1.5F, -4.75F, 1.25F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                        .texOffs(0, 11).addBox(-0.5F, -4.7F, -1.95F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 5.7596F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * What moves in a Cuckoo Clock: the cuckoo on its board, two shutters, the hands and the pendulum. In the clock as it hangs. Texture
     * 32x32.
     */
    static LayerDefinition cuckooClock() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition bird = parts.addOrReplaceChild("bird", CubeListBuilder.create()
                        .texOffs(14, 0).addBox(-1.0F, -0.95F, -0.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.15F, 0.0F))
                        .texOffs(0, 0).addBox(-1.0F, 0.65F, -1.2F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.4F, -0.35F, 0.0F)),
                PartPose.offset(0.0F, 12.9F, 3.4F));
        PartDefinition head = bird.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(10, 6).addBox(-1.0F, -1.5F, -1.1F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(0, 11).addBox(-0.5F, -0.4F, -2.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.3F, -0.4F)),
                PartPose.offset(0.0F, -0.7F, -0.5F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(6, 11).addBox(-0.5F, -0.35F, -1.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.35F, -0.4F)),
                PartPose.offset(0.0F, 0.25F, -0.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            bird.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 0).addBox(left ? -0.4F : -0.6F, -0.65F, -0.9F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.35F, -0.4F)),
                    PartPose.offset(0.95F * out, -0.5F, 0.2F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "shutter", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 6).addBox(left ? -1.625F : -0.375F, -2.0F, -0.575F, 2.0F, 4.0F, 1.0F, new CubeDeformation(-0.375F, -0.45F, -0.325F)),
                    PartPose.offset(1.25F * out, 12.7F, 1.75F));
        }
        parts.addOrReplaceChild("hour_hand", CubeListBuilder.create()
                        .texOffs(28, 6).addBox(-0.5F, -1.6F, -0.525F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.425F)),
                PartPose.offset(0.0F, 17.0F, 1.45F));
        parts.addOrReplaceChild("minute_hand", CubeListBuilder.create()
                        .texOffs(24, 6).addBox(-0.5F, -2.4F, -0.545F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.28F, -0.2F, -0.425F)),
                PartPose.offset(0.0F, 17.0F, 1.3F));
        parts.addOrReplaceChild("pendulum", CubeListBuilder.create()
                        .texOffs(6, 6).addBox(-0.5F, -0.3F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.3F, -0.3F, -0.35F))
                        .texOffs(12, 11).addBox(-1.0F, 2.55F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F, -0.05F, -0.2F))
                        .texOffs(18, 6).addBox(-1.0F, 2.05F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.45F, -0.15F, -0.25F)),
                PartPose.offset(0.0F, 19.0F, 4.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }
}
