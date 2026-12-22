package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The bodies of the pet breeds of cat, which {@link PetCatModel} moves. They're built from the same parts as the small wild cats
 * ({@link PadfootLayers}), each to its own measure.
 */
final class PetCatLayers {
    /** The size of a small lynx: a shaggy coat, a ruff, tufted ears and a plume of a tail. Texture 128x128. */
    static final PadfootModel.Build MAINE_COON =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("maine_coon"), "main"), 9.6F, 9.6F, 8.2F, 0.62F);

    /** Long, slender and wedge-faced, with great ears. Texture 128x128. */
    static final PadfootModel.Build SIAMESE =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("siamese"), "main"), 9.0F, 9.0F, 6.0F, 0.52F);

    /** A ball of fluff on short legs, its face as flat as a plate. Texture 128x128. */
    static final PadfootModel.Build PERSIAN =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("persian"), "main"), 8.6F, 8.6F, 8.8F, 0.52F);

    /** Bare, wrinkled and pot-bellied, with ears like a bat's. And a sweater, for when it has one on. Texture 128x128. */
    static final PadfootModel.Build SPHYNX =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("sphynx"), "main"), 8.6F, 8.6F, 6.2F, 0.5F);

    /** A small leopard, sleek and long. Texture 128x128. */
    static final PadfootModel.Build BENGAL =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("bengal"), "main"), 9.4F, 9.4F, 6.8F, 0.54F);

    /** Round all over, its ears folded down on its head. Texture 128x128. */
    static final PadfootModel.Build SCOTTISH_FOLD =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("scottish_fold"), "main"), 8.0F, 8.0F, 7.4F, 0.5F);

    private PetCatLayers() {
    }

    static LayerDefinition maineCoon() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.5F, -10.0F, 8.0F, 9.0F, 20.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F))
                        .texOffs(90, 0).addBox(-4.5F, -4.85F, -10.224F, 9.0F, 11.0F, 6.0F, new CubeDeformation(-0.3F, -0.45F, -0.024F))
                        .texOffs(56, 0).addBox(-4.5F, -4.95F, 2.686F, 9.0F, 11.0F, 8.0F, new CubeDeformation(-0.2F, -0.45F, -0.386F))
                        .texOffs(46, 45).addBox(-3.0F, -3.7F, -11.6F, 6.0F, 8.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(88, 19).addBox(-2.5F, -4.6F, -12.4F, 5.0F, 7.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 9.6F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(86, 29).addBox(-3.0F, -5.35F, -3.5F, 6.0F, 7.0F, 7.0F, new CubeDeformation(0.0F, -0.15F, -0.4F))
                        .texOffs(24, 29).addBox(-4.0F, -3.9F, -4.1F, 8.0F, 6.0F, 8.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, -8.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(56, 29).addBox(-4.0F, -7.0F, -5.5F, 8.0F, 7.0F, 7.0F)
                        .texOffs(0, 57).addBox(-2.0F, -3.1F, -7.85F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.15F))
                        .texOffs(82, 45).addBox(-4.75F, -4.2F, -3.4F, 2.0F, 4.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.2F))
                        .texOffs(94, 45).addBox(2.75F, -4.2F, -3.4F, 2.0F, 4.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -4.0F, -1.4F, -0.75F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition ear = head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 57).addBox(-2.5F, -5.0F, -0.5F, 5.0F, 5.0F, 1.0F),
                    PartPose.offsetAndRotation(2.6F * out, -6.4F, -0.4F, -0.05F, -0.2F * out, 0.24F * out));
            // The long black tufts on the tips of its ears.
            ear.addOrReplaceChild(side + "tuft", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 8).addBox(-0.5F, -1.9F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(0.4F * out, -4.4F, 0.1F, 0.0F, 0.0F, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The ruff that sweeps down from its cheeks.
            head.addOrReplaceChild(side + "ruff", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 0).addBox(left ? 0.0F : -4.0F, 0.0F, 0.0F, 4.0F, 8.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(3.6F * out, -4.8F, -2.4F, 0.0F, -0.7F * out, 0.0F));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(90, 17).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 2.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -5.54F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(56, 19).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, 9.6F, -0.55F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(0, 45).addBox(-2.5F, -2.5F, -0.8F, 5.0F, 5.0F, 7.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, 0.35F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(24, 45).addBox(-2.5F, -2.5F, -0.6F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.4F, 0.45F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 45).addBox(-2.0F, -2.0F, -2.5F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F)),
                    PartPose.offset(2.2F * out, 14.2F, -7.0F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 19).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F)),
                    PartPose.offset(0.0F, 4.0F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 45).addBox(-2.0F, -1.8F, -3.1F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.05F, 0.0F, -0.1F)),
                    PartPose.offset(0.0F, 5.6F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 29).addBox(-2.5F, -3.0F, -3.5F, 5.0F, 9.0F, 7.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(2.0F * out, 13.1055F, 6.4F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 29).addBox(-1.5F, -2.0F, -2.15F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.1F, -0.4F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, 5.6F, 1.2F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 19).addBox(-2.0F, -1.8F, -3.6F, 4.0F, 2.0F, 6.0F, new CubeDeformation(-0.05F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 5.2F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition siamese() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.0F, -9.0F, 6.0F, 6.0F, 18.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(28, 24).addBox(-3.0F, -3.55F, -9.81F, 6.0F, 7.0F, 6.0F, new CubeDeformation(0.0F, -0.45F, -0.21F))
                        .texOffs(66, 0).addBox(-3.5F, -3.85F, 2.79F, 7.0F, 7.0F, 7.0F, new CubeDeformation(-0.4F, -0.45F, -0.09F)),
                PartPose.offset(0.0F, 9.4F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-2.0F, -7.05F, -2.5F, 4.0F, 9.0F, 5.0F, new CubeDeformation(-0.1F, -0.45F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -7.6F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-3.5F, -6.0F, -5.5F, 7.0F, 6.0F, 7.0F)
                        .texOffs(94, 15).addBox(-1.5F, -2.9F, -8.55F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, -0.8F, -0.5F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 24).addBox(-2.5F, -6.0F, -0.5F, 5.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(2.7F * out, -5.0F, -0.2F, -0.05F, -0.25F * out, 0.42F * out));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 2.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -5.54F));
        neck.addOrReplaceChild("throat", CubeListBuilder.create()
                        .texOffs(80, 15).addBox(-2.0F, -0.1F, -0.2F, 4.0F, 5.0F, 3.0F, new CubeDeformation(-0.05F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -5.8F, -1.6F, -0.55F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(48, 15).addBox(-1.0F, -1.0F, -0.4F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.25F, -0.25F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, 9.0F, -0.7F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(64, 15).addBox(-1.0F, -1.0F, -0.4F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.35F, -0.35F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.2F, 0.5F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(108, 15).addBox(-0.5F, -0.5F, -0.7F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.2F, 0.6F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(-1.5F, -2.2F, -2.0F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.4F)),
                    PartPose.offset(1.55F * out, 12.2F, -7.0F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 24).addBox(-1.0F, -0.8F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offset(0.0F, 4.6F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 24).addBox(-1.5F, -1.6F, -2.3F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                    PartPose.offset(0.0F, 7.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 0).addBox(-1.5F, -2.7F, -3.0F, 3.0F, 9.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(1.5F * out, 11.4505F, 6.6F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 24).addBox(-1.0F, -1.9F, -1.65F, 2.0F, 8.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, 6.2F, 0.8F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 24).addBox(-1.5F, -1.6F, -2.25F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 6.4F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition persian() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -4.5F, -9.0F, 10.0F, 9.0F, 18.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                        .texOffs(92, 0).addBox(-5.5F, -5.1F, -9.534F, 11.0F, 12.0F, 6.0F, new CubeDeformation(-0.3F, -0.3F, -0.334F))
                        .texOffs(56, 0).addBox(-5.5F, -5.2F, 2.526F, 11.0F, 12.0F, 7.0F, new CubeDeformation(-0.2F, -0.3F, -0.226F))
                        .texOffs(0, 42).addBox(-4.5F, -4.2F, -11.2F, 9.0F, 9.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F))
                        .texOffs(26, 42).addBox(-3.5F, -5.4F, -11.8F, 7.0F, 9.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 13.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(96, 27).addBox(-4.5F, -4.25F, -3.5F, 9.0F, 6.0F, 7.0F, new CubeDeformation(-0.3F, -0.25F, -0.2F))
                        .texOffs(34, 27).addBox(-5.5F, -3.2F, -4.2F, 11.0F, 6.0F, 8.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -6.8F, 0.95F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-5.0F, -8.0F, -5.3F, 10.0F, 8.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(92, 19).addBox(-2.0F, -3.0F, -6.25F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.35F))
                        .texOffs(34, 55).addBox(-5.85F, -5.0F, -3.6F, 2.0F, 5.0F, 4.0F, new CubeDeformation(-0.15F, -0.4F, -0.2F))
                        .texOffs(46, 55).addBox(3.85F, -5.0F, -3.6F, 2.0F, 5.0F, 4.0F, new CubeDeformation(-0.15F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -1.4F, -0.95F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 19).addBox(-2.0F, -3.0F, -0.5F, 4.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(3.7F * out, -7.2F, -0.2F, 0.0F, -0.3F * out, 0.5F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The ruff that sweeps down from its cheeks.
            head.addOrReplaceChild(side + "ruff", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 42).addBox(left ? 0.0F : -5.0F, 0.0F, 0.0F, 5.0F, 10.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(4.6F * out, -6.4F, -2.4F, 0.0F, -0.65F * out, 0.0F));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(92, 24).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 2.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -5.0F, -5.14F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(16, 55).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, 8.6F, -0.6F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(62, 42).addBox(-2.5F, -2.5F, -0.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.8F, 0.35F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(82, 42).addBox(-2.5F, -2.5F, -0.7F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.4F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 42).addBox(-2.0F, -2.4F, -2.5F, 4.0F, 6.0F, 5.0F, new CubeDeformation(0.0F, -0.4F, -0.2F)),
                    PartPose.offset(3.0F * out, 15.6F, -5.9F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 42).addBox(-2.0F, -0.8F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F)),
                    PartPose.offset(0.0F, 3.2F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 19).addBox(-2.0F, -1.7F, -2.6F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.2F)),
                    PartPose.offset(0.0F, 5.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 27).addBox(-2.5F, -2.6F, -3.5F, 5.0F, 7.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(2.8F * out, 15.165F, 5.6F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 55).addBox(-2.0F, -1.9F, -2.15F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.6F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 19).addBox(-2.0F, -1.7F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition sphynx() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.5F, -9.0F, 6.0F, 7.0F, 18.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F))
                        .texOffs(90, 25).addBox(-3.5F, -3.5F, -9.534F, 7.0F, 7.0F, 6.0F, new CubeDeformation(-0.3F, -0.3F, -0.334F))
                        .texOffs(30, 25).addBox(-3.5F, -3.9F, 2.526F, 7.0F, 7.0F, 7.0F, new CubeDeformation(-0.2F, -0.3F, -0.226F))
                        .texOffs(58, 25).addBox(-3.5F, 0.5F, -3.0F, 7.0F, 4.0F, 9.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, 10.2F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(106, 0).addBox(-2.0F, -6.15F, -2.5F, 4.0F, 8.0F, 5.0F, new CubeDeformation(0.0F, -0.35F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -7.2F, 0.6F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 25).addBox(-4.0F, -7.0F, -5.3F, 8.0F, 7.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(76, 19).addBox(-2.0F, -3.0F, -6.55F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, -0.05F))
                        .texOffs(88, 19).addBox(-4.75F, -4.4F, -3.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.25F, 0.0F, -0.2F))
                        .texOffs(98, 19).addBox(2.75F, -4.4F, -3.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.25F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -4.6F, -0.8F, -0.55F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 39).addBox(-3.0F, -7.0F, -0.5F, 6.0F, 7.0F, 1.0F),
                    PartPose.offsetAndRotation(3.0F * out, -5.6F, -0.2F, -0.05F, -0.25F * out, 0.38F * out));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(106, 13).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 2.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -5.14F));
        neck.addOrReplaceChild("throat", CubeListBuilder.create()
                        .texOffs(62, 39).addBox(-2.5F, -0.3F, -0.2F, 5.0F, 5.0F, 3.0F, new CubeDeformation(-0.45F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, -1.7F, -0.6F, 0.0F, 0.0F));
        neck.addOrReplaceChild("sweater_neck", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-2.5F, -3.75F, -3.0F, 5.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, -0.35F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(78, 39).addBox(-1.0F, -1.0F, -0.6F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.35F, -0.35F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, 8.6F, -0.35F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(94, 39).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.475F, -0.475F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.8F, 0.55F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(0, 51).addBox(-0.5F, -0.5F, -0.7F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, 0.7F, 0.0F, 0.0F));
        // A sweater, if it has one on: its own texture has nothing here.
        body.addOrReplaceChild("sweater", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-4.0F, -4.0F, -9.784F, 8.0F, 8.0F, 11.0F, new CubeDeformation(-0.35F, -0.35F, -0.134F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 39).addBox(-1.5F, -2.3F, -2.0F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F)),
                    PartPose.offset(1.7F * out, 13.2F, -6.5F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 39).addBox(-1.0F, -0.7F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offset(0.0F, 4.4F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 19).addBox(-1.5F, -1.55F, -2.5F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.25F, -0.1F)),
                    PartPose.offset(0.0F, 6.2F, 0.0F));
            frontLeg.addOrReplaceChild(side + "sleeve", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 39).addBox(-2.0F, -1.65F, -2.5F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.25F, -0.25F, -0.35F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 0).addBox(-2.0F, -2.9F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(1.5F * out, 12.5671F, 6.0F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 25).addBox(-1.0F, -1.8F, -1.65F, 2.0F, 7.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, 5.8F, 1.0F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 19).addBox(-1.5F, -1.55F, -2.4F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.25F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 5.6F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition bengal() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -3.5F, -9.5F, 7.0F, 7.0F, 19.0F, new CubeDeformation(-0.4F, -0.1F, -0.1F))
                        .texOffs(30, 26).addBox(-3.5F, -4.05F, -10.086F, 7.0F, 8.0F, 6.0F, new CubeDeformation(0.0F, -0.45F, -0.086F))
                        .texOffs(52, 0).addBox(-4.0F, -4.1F, 2.554F, 8.0F, 7.0F, 8.0F, new CubeDeformation(-0.4F, 0.0F, -0.454F)),
                PartPose.offsetAndRotation(0.0F, 9.6F, 0.0F, -0.05F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(104, 0).addBox(-2.5F, -6.05F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(-0.1F, -0.45F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.2F, -7.8F, 0.65F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-4.0F, -7.0F, -5.5F, 8.0F, 7.0F, 7.0F)
                        .texOffs(102, 26).addBox(-2.0F, -3.1F, -7.65F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -4.2F, -1.0F, -0.6F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 26).addBox(-2.5F, -5.0F, -0.5F, 5.0F, 5.0F, 1.0F),
                    PartPose.offsetAndRotation(2.8F * out, -6.3F, -0.3F, -0.05F, -0.25F * out, 0.28F * out));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(104, 13).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 2.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -5.54F));
        neck.addOrReplaceChild("throat", CubeListBuilder.create()
                        .texOffs(90, 15).addBox(-2.5F, -0.2F, -0.6F, 5.0F, 5.0F, 4.0F, new CubeDeformation(-0.05F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -4.8F, -2.0F, -0.65F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(108, 15).addBox(-1.0F, -1.0F, -0.8F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, 9.4F, -0.8F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(56, 26).addBox(-1.0F, -1.0F, -0.8F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.4F, 0.35F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(88, 26).addBox(-1.0F, -1.0F, -0.6F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.4F, 0.5F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 15).addBox(-1.5F, -2.2F, -2.0F, 3.0F, 7.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.1F)),
                    PartPose.offset(1.8F * out, 13.2F, -7.1F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 15).addBox(-1.5F, -0.8F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                    PartPose.offset(0.0F, 4.6F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 34).addBox(-1.5F, -1.65F, -2.35F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.15F, -0.05F)),
                    PartPose.offset(0.0F, 6.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 0).addBox(-2.0F, -2.7F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(-0.15F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(1.65F * out, 12.175F, 6.6F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 15).addBox(-1.5F, -1.8F, -1.65F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 6.2F, 1.0F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 26).addBox(-1.5F, -1.65F, -2.8F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.15F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 5.6F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition scottishFold() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -8.0F, 8.0F, 8.0F, 16.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(0, 24).addBox(-4.5F, -3.95F, -8.62F, 9.0F, 8.0F, 5.0F, new CubeDeformation(-0.2F, -0.05F, -0.02F))
                        .texOffs(48, 0).addBox(-4.5F, -4.25F, 2.13F, 9.0F, 8.0F, 7.0F, new CubeDeformation(-0.1F, -0.05F, -0.43F)),
                PartPose.offset(0.0F, 12.6F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(50, 24).addBox(-3.5F, -4.45F, -3.0F, 7.0F, 6.0F, 6.0F, new CubeDeformation(-0.2F, -0.05F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -6.4F, 0.85F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(80, 0).addBox(-4.5F, -8.0F, -5.5F, 9.0F, 8.0F, 7.0F)
                        .texOffs(112, 10).addBox(-2.0F, -2.9F, -6.7F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(76, 24).addBox(-5.35F, -5.6F, -4.3F, 2.0F, 5.0F, 5.0F, new CubeDeformation(-0.15F, 0.0F, -0.3F))
                        .texOffs(90, 24).addBox(3.35F, -5.6F, -4.3F, 2.0F, 5.0F, 5.0F, new CubeDeformation(-0.15F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.8F, -1.2F, -0.85F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 27).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 1.0F, 1.0F)
                            .texOffs(36, 37).addBox(-2.0F, -1.4F, -2.6F, 4.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.05F, -0.2F))
                            .texOffs(118, 24).addBox(-2.0F, -1.1F, -3.0F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                            .texOffs(118, 29).addBox(-1.0F, 0.55F, -3.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.05F, -0.15F)),
                    PartPose.offsetAndRotation(3.3F * out, -7.5F, -2.6F, 0.12F, -0.3F * out, 0.42F * out));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(76, 34).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 2.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -5.54F));
        neck.addOrReplaceChild("throat", CubeListBuilder.create()
                        .texOffs(108, 15).addBox(-3.5F, 0.0F, -0.2F, 7.0F, 4.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, -2.4F, -0.85F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(60, 15).addBox(-1.5F, -1.5F, -0.4F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, 8.0F, -0.6F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(76, 15).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.25F, -0.25F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.35F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(92, 15).addBox(-1.5F, -1.5F, -0.8F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.35F, -0.35F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.4F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(-2.0F, -2.3F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.25F, -0.3F, 0.0F)),
                    PartPose.offset(2.35F * out, 15.6F, -5.6F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 15).addBox(-1.5F, -0.9F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                    PartPose.offset(0.0F, 3.4F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 37).addBox(-2.0F, -1.7F, -2.7F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F)),
                    PartPose.offset(0.0F, 4.8F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 24).addBox(-2.5F, -2.6F, -3.0F, 5.0F, 7.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(2.2F * out, 15.165F, 5.3F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 24).addBox(-1.5F, -1.9F, -2.15F, 3.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.6F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 37).addBox(-2.0F, -1.7F, -2.6F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }
}
