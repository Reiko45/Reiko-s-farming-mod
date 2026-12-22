package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.Set;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;

/**
 * The shapes of the apes, lemurs and rainforest animals, built finer than their size in the world for the detail in their coats and
 * faces. Each is a tree of parts named for what they are. Laid out by the drawing tools the textures come from, so each box and its
 * patch of the texture always match.
 */
final class RainforestLayers {
    static final ModelLayerLocation GORILLA = layer("gorilla");
    static final ModelLayerLocation CHIMPANZEE = layer("chimpanzee");
    static final ModelLayerLocation ORANGUTAN = layer("orangutan");
    static final ModelLayerLocation LEMUR = layer("ring_tailed_lemur");
    static final ModelLayerLocation TAPIR = layer("tapir");
    static final ModelLayerLocation ANTEATER = layer("giant_anteater");
    static final ModelLayerLocation DART_FROG = layer("poison_dart_frog");
    static final ModelLayerLocation JAGUAR = layer("jaguar");
    /**
     * A sheet of hair, seen from in front or from the side, is drawn once and seen from both sides: its front and back drawn in one
     * place would flicker into each other.
     */
    private static final Set<Direction> FRONT = Set.of(Direction.NORTH);
    private static final Set<Direction> SIDE = Set.of(Direction.WEST);

    private RainforestLayers() {
    }

    private static ModelLayerLocation layer(String animal) {
        return new ModelLayerLocation(ReikosFarming.id(animal), "main");
    }

    /** A gorilla on its knuckles: a great sloping back, a crest (only a silverback has it) and a face like old leather. Texture 256x128. */
    static LayerDefinition gorilla() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(68, 0).addBox(-8.5F, -8.6F, -8.0F, 17.0F, 15.0F, 11.0F)
                        .texOffs(152, 31).addBox(-7.5F, -7.4F, 2.3F, 15.0F, 11.0F, 3.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 11.0F, 9.0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-10.0F, -9.4F, -18.5F, 20.0F, 17.0F, 14.0F)
                        .texOffs(124, 0).addBox(-9.5F, -8.8F, -5.0F, 19.0F, 16.0F, 7.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                        .texOffs(64, 31).addBox(-8.0F, -11.3F, -16.5F, 16.0F, 3.0F, 12.0F, new CubeDeformation(0.04F, -0.26F, 0.04F))
                        .texOffs(120, 31).addBox(-6.0F, -8.5F, -20.2F, 12.0F, 11.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, -5.0F, -0.34F, 0.0F, 0.0F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(176, 0).addBox(-5.5F, -6.0F, -7.0F, 11.0F, 11.0F, 10.0F)
                        .texOffs(68, 50).addBox(-5.0F, -3.9F, -8.4F, 10.0F, 7.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(68, 26).addBox(-6.0F, -4.6F, -9.4F, 12.0F, 2.0F, 3.0F, new CubeDeformation(-0.36F, 0.04F, -0.16F))
                        .texOffs(92, 50).addBox(-4.0F, -0.4F, -10.6F, 8.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(160, 50).addBox(-3.5F, 3.4F, -9.8F, 7.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(30, 50).addBox(-6.5F, 1.0F, -5.0F, 13.0F, 5.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -5.5F, -18.5F, 0.34F, 0.0F, 0.0F));
        head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(188, 31).addBox(-3.5F, -3.6F, -2.6F, 7.0F, 5.0F, 9.0F)
                        .texOffs(116, 50).addBox(-2.0F, -4.9F, -1.0F, 4.0F, 2.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, -5.6F, -3.0F, 0.12F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(248, 0).addBox(left ? 0.0F : -1.0F, -1.5F, -1.0F, 1.0F, 3.0F, 2.0F),
                    PartPose.offsetAndRotation(5.6F * out, -1.4F, -1.4F, 0.0F, -0.35F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = chest.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(218, 0).addBox(left ? -3.0F : -4.0F, -3.0F, -4.0F, 7.0F, 13.0F, 8.0F),
                    PartPose.offsetAndRotation(9.5F * out, -4.5F, -12.5F, 0.34F, 0.0F, 0.0F));
            PartDefinition forearm = arm.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 31).addBox(left ? -3.4F : -3.6F, -1.3F, -4.0F, 7.0F, 11.0F, 8.0F, new CubeDeformation(0.0F, -0.3F, -0.4F))
                            .texOffs(244, 31).addBox(left ? -2.6F : -3.4F, 1.0F, 3.55F, 6.0F, 9.0F, 0.0F, FRONT),
                    PartPose.offset(0.6F * out, 9.4F, 0.0F));
            forearm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(138, 50).addBox(-3.0F, -0.7F, -3.0F, 6.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(200, 50).addBox(-3.0F, 1.6F, -4.4F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.04F, -0.36F, 0.04F))
                            .texOffs(98, 26).addBox(left ? -3.2F : 1.2F, 0.8F, -4.0F, 2.0F, 2.0F, 3.0F),
                    PartPose.offset(0.0F, 8.8F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 31).addBox(left ? -3.7F : -4.3F, -4.3F, -4.6F, 8.0F, 10.0F, 9.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                    PartPose.offset(5.4F * out, 11.5F, 9.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(220, 31).addBox(left ? -2.8F : -3.2F, -1.0F, -3.0F, 6.0F, 7.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                    PartPose.offset(0.0F, 4.6F, 0.6F));
            shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 50).addBox(left ? -2.8F : -3.2F, -0.15F, -6.0F, 6.0F, 3.0F, 9.0F, new CubeDeformation(-0.16F, -0.11F, 0.04F))
                            .texOffs(184, 50).addBox(left ? -4.4F : 1.4F, 0.7F, -4.9F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.32F, 0.08F, -0.22F)),
                    PartPose.offset(0.0F, 5.2F, 0.0F));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** A chimpanzee: long arms, a bare face under a heavy brow, and ears that stick out. Texture 128x128. */
    static LayerDefinition chimpanzee() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-5.5F, -6.3F, -6.2F, 11.0F, 11.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(94, 39).addBox(-5.0F, -5.2F, 2.1F, 10.0F, 8.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F)),
                PartPose.offset(0.0F, 12.4F, 7.0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.5F, -6.4F, -12.7F, 13.0F, 12.0F, 10.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(22, 22).addBox(-6.0F, -5.9F, -3.6F, 12.0F, 11.0F, 5.0F)
                        .texOffs(0, 39).addBox(-5.0F, -7.5F, -11.0F, 10.0F, 2.0F, 9.0F, new CubeDeformation(0.04F, -0.06F, 0.04F))
                        .texOffs(0, 50).addBox(-4.0F, -6.0F, -14.0F, 8.0F, 7.0F, 3.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -3.6F, -0.3F, 0.0F, 0.0F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(86, 0).addBox(-4.5F, -5.6F, -5.0F, 9.0F, 9.0F, 8.0F)
                        .texOffs(44, 50).addBox(-3.5F, -7.0F, -3.6F, 7.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(70, 50).addBox(-4.0F, -3.8F, -6.3F, 8.0F, 5.0F, 2.0F, new CubeDeformation(0.04F, 0.04F, -0.26F))
                        .texOffs(0, 60).addBox(-4.5F, -4.9F, -7.2F, 9.0F, 2.0F, 3.0F, new CubeDeformation(0.02F, -0.18F, -0.28F))
                        .texOffs(68, 39).addBox(-4.0F, -0.6F, -9.2F, 8.0F, 5.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.4F))
                        .texOffs(106, 50).addBox(-3.5F, 3.3F, -8.0F, 7.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(38, 39).addBox(-5.0F, -1.5F, -4.0F, 10.0F, 6.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, -12.2F, 0.3F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 22).addBox(left ? -0.6F : -3.4F, -2.6F, -0.5F, 4.0F, 5.0F, 1.0F),
                    PartPose.offsetAndRotation(4.4F * out, -1.6F, -2.2F, 0.0F, -0.55F * out, 0.12F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = chest.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 22).addBox(left ? -2.2F : -2.8F, -2.0F, -3.1F, 5.0F, 11.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(6.6F * out, -3.4F, -9.0F, 0.3F, 0.0F, 0.0F));
            PartDefinition forearm = arm.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 22).addBox(left ? -1.8F : -2.2F, -0.8F, -2.6F, 4.0F, 8.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                    PartPose.offset(0.3F * out, 8.2F, 0.0F));
            forearm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 50).addBox(-2.0F, -0.3F, -2.2F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                            .texOffs(24, 60).addBox(-2.0F, 1.3F, -3.7F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.06F, -0.06F, -0.26F))
                            .texOffs(120, 0).addBox(left ? -2.75F : 0.75F, 0.1F, -2.9F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.3F, 0.0F)),
                    PartPose.offset(0.0F, 6.7F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 22).addBox(left ? -2.8F : -3.2F, -3.8F, -3.6F, 6.0F, 9.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F)),
                    PartPose.offset(3.6F * out, 13.4F, 7.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 22).addBox(left ? -1.9F : -2.1F, -0.7F, -2.5F, 4.0F, 6.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.3F)),
                    PartPose.offset(0.0F, 4.0F, 0.5F));
            shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 50).addBox(left ? -1.9F : -2.1F, 0.0F, -4.6F, 4.0F, 2.0F, 7.0F, new CubeDeformation(-0.06F, 0.04F, -0.16F))
                            .texOffs(118, 28).addBox(left ? -3.15F : 1.15F, 0.25F, -3.2F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.17F, -0.17F, 0.08F)),
                    PartPose.offset(0.0F, 4.6F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** An orangutan: arms down to the ground, hair hanging off it in sheets, and a grown male's cheek pads. Texture 128x128. */
    static LayerDefinition orangutan() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-6.0F, -6.6F, -5.8F, 12.0F, 11.0F, 9.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(0, 53).addBox(-5.0F, -5.4F, 2.6F, 10.0F, 8.0F, 2.0F)
                        .texOffs(80, 63).addBox(-6.0F, 1.6F, 3.0F, 12.0F, 6.0F, 0.0F, FRONT),
                PartPose.offset(0.0F, 13.2F, 6.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "skirt", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 63).addBox(left ? -0.2F : -8.8F, 1.2F, 0.0F, 9.0F, 7.0F, 0.0F, FRONT),
                    PartPose.offsetAndRotation(6.05F * out, 0.0F, -5.6F, 0.0F, -1.5708F * out, 0.0F));
        }
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, -7.0F, -12.6F, 14.0F, 13.0F, 10.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(22, 23).addBox(-6.5F, -6.6F, -3.4F, 13.0F, 12.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(30, 41).addBox(-5.5F, -8.2F, -11.0F, 11.0F, 2.0F, 9.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                        .texOffs(70, 41).addBox(-4.0F, -6.6F, -14.0F, 8.0F, 8.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -0.8F, -3.0F, -0.32F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            chest.addOrReplaceChild(side + "flank", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 53).addBox(left ? 0.0F : -13.0F, 2.6F, 0.0F, 13.0F, 8.0F, 0.0F, FRONT),
                    PartPose.offsetAndRotation(6.85F * out, 0.0F, -12.2F, 0.0F, -1.5708F * out, 0.0F));
        }
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-4.5F, -6.4F, -4.6F, 9.0F, 10.0F, 8.0F)
                        .texOffs(92, 53).addBox(-3.5F, -7.9F, -3.8F, 7.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F))
                        .texOffs(0, 71).addBox(-2.5F, -8.3F, -2.7F, 5.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(26, 63).addBox(-4.0F, -4.5F, -6.0F, 8.0F, 6.0F, 2.0F, new CubeDeformation(0.04F, -0.26F, -0.16F))
                        .texOffs(42, 71).addBox(-3.5F, -5.4F, -6.3F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F))
                        .texOffs(92, 41).addBox(-4.0F, -0.4F, -8.8F, 8.0F, 5.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.4F))
                        .texOffs(0, 63).addBox(-4.0F, 3.9F, -7.8F, 8.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                        .texOffs(104, 63).addBox(-3.0F, 6.4F, -7.0F, 6.0F, 3.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(0, 41).addBox(-5.0F, -1.6F, -3.8F, 10.0F, 7.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -5.2F, -11.4F, 0.32F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "flange", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 23).addBox(left ? -0.4F : -3.6F, -4.2F, -1.1F, 4.0F, 9.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                            .texOffs(118, 53).addBox(left ? 3.5F : -4.5F, -2.8F, -0.6F, 1.0F, 6.0F, 2.0F)
                            .texOffs(48, 20).addBox(left ? -0.2F : -2.8F, -5.0F, -0.6F, 3.0F, 1.0F, 2.0F),
                    PartPose.offsetAndRotation(3.6F * out, -0.6F, -5.4F, 0.0F, 0.42F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = chest.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 23).addBox(left ? -2.3F : -2.7F, -2.5F, -3.0F, 5.0F, 12.0F, 6.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F))
                            .texOffs(118, 23).addBox(left ? -2.3F : -2.7F, 4.0F, 2.85F, 5.0F, 8.0F, 0.0F, FRONT),
                    PartPose.offsetAndRotation(6.8F * out, -3.6F, -9.0F, 0.32F, 0.0F, 0.0F));
            PartDefinition forearm = arm.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 23).addBox(left ? -2.4F : -2.6F, -0.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                            .texOffs(118, 41).addBox(left ? -2.4F : -2.6F, 1.0F, 2.55F, 5.0F, 8.0F, 0.0F, FRONT),
                    PartPose.offset(0.2F * out, 8.7F, 0.0F));
            forearm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 63).addBox(-2.0F, -0.3F, -2.2F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                            .texOffs(18, 71).addBox(-2.0F, 1.4F, -3.8F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.06F, -0.16F, -0.16F))
                            .texOffs(118, 31).addBox(left ? -2.75F : 0.75F, 0.1F, -2.9F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.3F, 0.0F)),
                    PartPose.offset(0.0F, 5.95F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 23).addBox(left ? -2.8F : -3.2F, -3.6F, -3.6F, 6.0F, 8.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                    PartPose.offset(4.0F * out, 14.4F, 6.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 53).addBox(left ? -2.4F : -2.6F, -0.5F, -2.4F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F)),
                    PartPose.offset(0.0F, 3.6F, 0.5F));
            shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 53).addBox(left ? -1.9F : -2.1F, 0.0F, -4.8F, 4.0F, 2.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                            .texOffs(32, 71).addBox(left ? -3.15F : 1.15F, 0.25F, -3.2F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.21F, -0.21F, 0.04F)),
                    PartPose.offset(0.0F, 4.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A ring-tailed lemur: a fox's face, and a ringed tail in four joints. Texture 128x64. */
    static LayerDefinition lemur() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-4.0F, -4.0F, -5.3F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.01F, 0.01F, -0.29F)),
                PartPose.offset(0.0F, 12.4F, 6.0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -4.1F, -7.6F, 7.0F, 8.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(0, 30).addBox(-3.0F, -4.4F, -8.4F, 6.0F, 6.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, -4.0F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(64, 0).addBox(-4.0F, -4.0F, -5.0F, 8.0F, 7.0F, 7.0F)
                        .texOffs(18, 30).addBox(-2.0F, -0.1F, -8.1F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F))
                        .texOffs(98, 30).addBox(-1.5F, -0.6F, -8.8F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F))
                        .texOffs(62, 30).addBox(-3.0F, 2.6F, -3.8F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.04F, 0.04F, -0.16F)),
                PartPose.offset(0.0F, -3.6F, -6.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 30).addBox(left ? -1.9F : -2.1F, -4.2F, -1.0F, 4.0F, 5.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F))
                            .texOffs(120, 0).addBox(left ? -0.9F : -1.1F, -5.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(3.2F * out, -3.0F, -1.6F, 0.05F, -0.3F * out, 0.55F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = chest.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 17).addBox(left ? -1.4F : -1.6F, -1.9F, -2.0F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                    PartPose.offset(2.7F * out, 0.6F, -5.4F));
            PartDefinition forearm = arm.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 17).addBox(left ? -0.9F : -1.1F, -0.2F, -1.5F, 2.0F, 6.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                    PartPose.offset(0.0F, 4.2F, 0.0F));
            forearm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 30).addBox(-1.5F, -0.3F, -2.6F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                    PartPose.offset(0.0F, 5.4F, 0.0F));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(52, 17).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -2.4F, 1.6F, 1.15F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 9.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.6F, 0.35F, 0.0F, 0.0F));
        PartDefinition tailUpper = tailMiddle.addOrReplaceChild("tail_upper", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 9.0F, new CubeDeformation(-0.05F, -0.05F, 0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.6F, -0.6F, 0.0F, 0.0F));
        tailUpper.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(26, 17).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 9.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.6F, -0.8F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 17).addBox(left ? -1.9F : -2.1F, -2.6F, -2.6F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.36F, 0.04F, 0.04F)),
                    PartPose.offset(2.8F * out, 12.6F, 6.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 17).addBox(left ? -0.9F : -1.1F, -0.3F, -1.5F, 2.0F, 7.0F, 3.0F, new CubeDeformation(0.08F, -0.02F, -0.22F)),
                    PartPose.offset(0.0F, 3.6F, 1.2F));
            shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 30).addBox(-1.5F, -0.25F, -3.5F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.25F, -0.1F)),
                    PartPose.offset(0.0F, 6.3F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A tapir: a barrel on short legs, with a trunk of a nose in two joints. Texture 128x64. */
    static LayerDefinition tapir() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-5.0F, -5.5F, -8.0F, 10.0F, 11.0F, 9.0F)
                        .texOffs(0, 0).addBox(-5.5F, -6.2F, 0.0F, 11.0F, 12.0F, 9.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(50, 21).addBox(-4.5F, -5.2F, 8.6F, 9.0F, 9.0F, 2.0F),
                PartPose.offset(0.0F, 12.2F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(78, 0).addBox(-3.5F, -4.0F, -6.0F, 7.0F, 9.0F, 8.0F)
                        .texOffs(26, 21).addBox(-0.5F, -6.0F, -7.6F, 1.0F, 3.0F, 11.0F),
                PartPose.offsetAndRotation(0.0F, -1.2F, -6.6F, 0.12F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-3.0F, -3.5F, -5.0F, 6.0F, 8.0F, 7.0F)
                        .texOffs(88, 21).addBox(-2.5F, -2.4F, -8.0F, 5.0F, 6.0F, 4.0F)
                        .texOffs(74, 36).addBox(-2.0F, 2.0F, -8.8F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.2F, -5.4F, 0.32F, 0.0F, 0.0F));
        PartDefinition snout = head.addOrReplaceChild("snout", CubeListBuilder.create()
                        .texOffs(106, 21).addBox(-2.0F, -1.8F, -3.9F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -7.4F, 0.35F, 0.0F, 0.0F));
        snout.addOrReplaceChild("snout_tip", CubeListBuilder.create()
                        .texOffs(36, 36).addBox(-1.5F, -1.5F, -3.4F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.01F, 0.01F, -0.19F))
                        .texOffs(108, 13).addBox(-1.5F, -1.5F, -3.8F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.04F, 0.04F, -0.16F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, -3.2F, 0.5F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 36).addBox(-1.5F, -3.1F, -0.5F, 3.0F, 4.0F, 1.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(2.4F * out, -3.0F, 0.6F, 0.05F, -0.35F * out, 0.38F * out));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(98, 36).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 10.4F, 0.5F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 21).addBox(-2.0F, -2.3F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                    PartPose.offset(3.0F * out, 15.8F, -5.4F));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 36).addBox(-1.5F, -0.3F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(0, 36).addBox(-2.0F, 2.4F, -2.8F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                    PartPose.offset(0.0F, 4.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 0).addBox(-2.0F, -2.8F, -2.6F, 4.0F, 8.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                    PartPose.offset(3.2F * out, 14.8F, 6.2F));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 36).addBox(-1.5F, -0.2F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                            .texOffs(18, 36).addBox(-2.0F, 2.6F, -3.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F)),
                    PartPose.offset(0.0F, 4.8F, 0.8F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A giant anteater: a snout in three joints, a crest down its back, and a tail hung with hair. Texture 128x128. */
    static LayerDefinition anteater() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -5.0F, -8.8F, 8.0F, 10.0F, 10.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(36, 0).addBox(-4.5F, -5.9F, 0.6F, 9.0F, 11.0F, 9.0F, new CubeDeformation(0.01F, -0.29F, 0.01F))
                        .texOffs(72, 0).addBox(-0.5F, -7.4F, -7.6F, 1.0F, 3.0F, 17.0F),
                PartPose.offset(0.0F, 11.8F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(96, 20).addBox(-3.0F, -3.2F, -5.0F, 6.0F, 7.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(44, 53).addBox(-0.5F, -4.7F, -4.0F, 1.0F, 3.0F, 6.0F, new CubeDeformation(0.04F, -0.26F, 0.04F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -8.0F, 0.08F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(42, 40).addBox(-2.5F, -2.4F, -5.0F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -4.2F, 0.42F, 0.0F, 0.0F));
        PartDefinition snout = head.addOrReplaceChild("snout", CubeListBuilder.create()
                        .texOffs(64, 40).addBox(-2.0F, -1.8F, -6.6F, 4.0F, 4.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, -4.6F, 0.1F, 0.0F, 0.0F));
        PartDefinition snoutTip = snout.addOrReplaceChild("snout_tip", CubeListBuilder.create()
                        .texOffs(102, 40).addBox(-1.5F, -1.4F, -6.3F, 3.0F, 3.0F, 7.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(22, 36).addBox(-1.5F, -1.5F, -7.1F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.26F, -0.16F, -0.36F)),
                PartPose.offsetAndRotation(0.0F, 0.3F, -6.4F, 0.1F, 0.0F, 0.0F));
        snoutTip.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(72, 53).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 0.9F, -5.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 20).addBox(-1.0F, -2.1F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(2.1F * out, -2.0F, 0.0F, 0.0F, -0.2F * out, 0.6F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(68, 20).addBox(-2.5F, -2.6F, -1.0F, 5.0F, 6.0F, 9.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                        .texOffs(52, 20).addBox(-1.7F, 2.4F, 0.0F, 0.0F, 8.0F, 8.0F, SIDE)
                        .texOffs(52, 20).addBox(1.7F, 2.4F, 0.0F, 0.0F, 8.0F, 8.0F, SIDE),
                PartPose.offsetAndRotation(0.0F, -2.6F, 9.4F, -0.12F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(22, 20).addBox(-3.0F, -3.4F, 0.0F, 6.0F, 7.0F, 9.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(108, 0).addBox(-1.6F, 2.0F, 0.0F, 0.0F, 9.0F, 9.0F, SIDE)
                        .texOffs(108, 0).addBox(1.6F, 2.0F, 0.0F, 0.0F, 9.0F, 9.0F, SIDE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 7.6F, 0.1F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-2.0F, -2.6F, 0.0F, 4.0F, 5.0F, 8.0F)
                        .texOffs(0, 53).addBox(-3.0F, -3.4F, 1.4F, 6.0F, 1.0F, 8.0F)
                        .texOffs(0, 20).addBox(0.0F, 1.6F, 0.0F, 0.0F, 9.0F, 11.0F, SIDE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.4F, 0.12F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 40).addBox(left ? -1.8F : -2.2F, -2.2F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                    PartPose.offset(3.0F * out, 13.6F, -5.8F));
            PartDefinition forearm = frontLeg.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 53).addBox(left ? -1.9F : -2.1F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                    PartPose.offset(0.0F, 4.0F, 0.0F));
            forearm.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 53).addBox(left ? -1.9F : -2.1F, -0.2F, -2.4F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                            .texOffs(0, 62).addBox(left ? 0.7F : -1.7F, 0.6F, -1.3F, 1.0F, 1.0F, 5.0F, new CubeDeformation(0.04F, 0.04F, -0.26F))
                            .texOffs(12, 62).addBox(left ? -0.6F : -0.4F, 0.6F, -1.1F, 1.0F, 1.0F, 5.0F, new CubeDeformation(0.04F, 0.04F, -0.06F)),
                    PartPose.offset(0.0F, 4.8F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 40).addBox(left ? -1.9F : -2.1F, -2.9F, -2.6F, 4.0F, 8.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                    PartPose.offset(3.0F * out, 13.8F, 6.0F));
            PartDefinition shin = hindLeg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 53).addBox(left ? -1.4F : -1.6F, 0.0F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                    PartPose.offset(0.0F, 4.4F, 0.6F));
            shin.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 53).addBox(left ? -1.9F : -2.1F, -0.3F, -2.9F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F)),
                    PartPose.offset(0.0F, 4.4F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A poison dart frog, with a tadpole for when it carries one. Texture 64x64. */
    static LayerDefinition frog() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.4F, -4.0F, 6.0F, 5.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 20.4F, 0.0F, -0.28F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 0).addBox(-3.5F, -2.0F, -4.0F, 7.0F, 4.0F, 4.0F)
                        .texOffs(16, 13).addBox(-4.0F, -3.4F, -3.3F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(26, 13).addBox(2.0F, -3.4F, -3.3F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, -1.6F, -3.4F));
        head.addOrReplaceChild("throat", CubeListBuilder.create()
                        .texOffs(44, 8).addBox(-2.0F, -0.6F, -1.4F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.25F, -0.05F)),
                PartPose.offset(0.0F, 1.8F, -2.4F));
        body.addOrReplaceChild("tadpole", CubeListBuilder.create()
                        .texOffs(44, 13).addBox(-1.0F, -1.5F, -1.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(54, 13).addBox(-0.5F, -1.0F, 0.8F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -3.4F, 0.5F, 0.12F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 13).addBox(left ? -0.8F : -1.2F, -0.6F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(2.9F * out, 20.6F, -2.6F, 0.0F, 0.0F, -0.28F * out));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 21).addBox(left ? -1.2F : -1.8F, -0.5F, -2.2F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.2F, -0.15F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 3.2F, 0.0F, 0.0F, 0.0F, 0.28F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 13).addBox(left ? -0.5F : -2.5F, -2.2F, -4.0F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(2.6F * out, 21.6F, 2.4F, 0.0F, -0.45F * out, 0.0F));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 0).addBox(left ? -0.9F : -1.1F, -0.2F, -4.2F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                            .texOffs(28, 8).addBox(left ? -1.8F : -2.2F, 1.15F, -6.3F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.4F, -0.15F, -0.3F)),
                    PartPose.offset(1.4F * out, 0.4F, 0.4F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A jaguar: a leopard's heavier cousin, broad in the head. It has the same parts as the other big cats ({@link BigCatLayers}). Texture 128x128. */
    static LayerDefinition jaguar() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -4.0F, -17.0F, 12.0F, 13.0F, 14.0F)
                        .texOffs(52, 0).addBox(-5.5F, -3.0F, -4.0F, 11.0F, 12.0F, 13.0F)
                        .texOffs(42, 25).addBox(-5.5F, -4.0F, 6.0F, 11.0F, 12.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(54, 47).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 15.4F, -1.0F, 0.0F, 0.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(0, 49).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, 0.4F, 0.0F, 0.0F));
        tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(54, 57).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, 0.65F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(20, 47).addBox(-4.5F, -5.0F, -8.0F, 9.0F, 10.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 0.6F, -14.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(75, 40).addBox(-6.0F, -5.0F, -9.0F, 12.0F, 10.0F, 9.0F)
                        .texOffs(74, 59).addBox(-4.0F, 0.0F, -13.0F, 8.0F, 5.0F, 4.0F)
                        .texOffs(0, 0).addBox(-2.0F, -0.4F, -13.4F, 4.0F, 2.0F, 2.0F)
                        .texOffs(38, 0).addBox(-2.8F, 4.7F, -12.2F, 1.0F, 2.0F, 1.0F)
                        .mirror().texOffs(38, 0).addBox(1.8F, 4.7F, -12.2F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -3.5F, -20.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(20, 27).addBox(-3.5F, -0.2F, -4.7F, 7.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 5.0F, -8.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(99, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(109, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-4.7F, -4.5F, -3.78F, -0.05F, 0.3F, -0.38F));
        head.addOrReplaceChild("right_whiskers", CubeListBuilder.create()
                        .texOffs(53, 0).addBox(-4.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, FRONT),
                PartPose.offsetAndRotation(-3.9F, 1.0F, -11.8F, 0.0F, 0.5F, 0.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(99, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(109, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(4.7F, -4.5F, -3.78F, -0.05F, -0.3F, 0.38F));
        head.addOrReplaceChild("left_whiskers", CubeListBuilder.create()
                        .mirror().texOffs(53, 0).addBox(0.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, FRONT),
                PartPose.offsetAndRotation(3.9F, 1.0F, -11.8F, 0.0F, -0.5F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-3.0F, -1.0F, -4.0F, 6.0F, 14.0F, 8.0F),
                PartPose.offset(-3.4F, 2.0F, -12.5F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 8.0F, 5.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        rightFrontShin.addOrReplaceChild("right_front_paw", CubeListBuilder.create()
                        .texOffs(100, 5).addBox(-3.0F, 0.0F, -4.3F, 6.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(91, 16).addBox(-3.0F, -2.0F, -4.5F, 6.0F, 15.0F, 9.0F),
                PartPose.offset(-3.0F, 2.0F, 10.0F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(87, 0).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 8.0F, 4.0F),
                PartPose.offset(0.0F, 12.0F, 2.3F));
        rightHindShin.addOrReplaceChild("right_hind_paw", CubeListBuilder.create()
                        .texOffs(100, 5).addBox(-3.0F, 0.0F, -3.4F, 6.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(0, 27).addBox(-3.0F, -1.0F, -4.0F, 6.0F, 14.0F, 8.0F),
                PartPose.offset(3.4F, 2.0F, -12.5F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(38, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 8.0F, 5.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        leftFrontShin.addOrReplaceChild("left_front_paw", CubeListBuilder.create()
                        .mirror().texOffs(100, 5).addBox(-3.0F, 0.0F, -4.3F, 6.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(91, 16).addBox(-3.0F, -2.0F, -4.5F, 6.0F, 15.0F, 9.0F),
                PartPose.offset(3.0F, 2.0F, 10.0F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(87, 0).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 8.0F, 4.0F),
                PartPose.offset(0.0F, 12.0F, 2.3F));
        leftHindShin.addOrReplaceChild("left_hind_paw", CubeListBuilder.create()
                        .mirror().texOffs(100, 5).addBox(-3.0F, 0.0F, -3.4F, 6.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
