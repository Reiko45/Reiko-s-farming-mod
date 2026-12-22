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
 * The bodies {@link PadfootModel} moves: the small wild cats and the fennec fox. All are built from the same parts, each to its own measure.
 */
final class PadfootLayers {
    /** Long legs, a small head and the biggest ears of any cat. Texture 128x128. */
    static final PadfootModel.Build SERVAL =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("serval"), "main"), 9.0F, 9.4F, 7.4F, 0.6F);

    /** Plain red, high behind, with long black tufts on black ears. Texture 128x128. */
    static final PadfootModel.Build CARACAL =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("caracal"), "main"), 9.0F, 9.6F, 7.8F, 0.56F);

    /** Big and grey, with snowshoes for paws, a barred ruff and a bob of a tail. Texture 128x128. */
    static final PadfootModel.Build LYNX =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("lynx"), "main"), 9.4F, 9.6F, 8.8F, 0.64F);

    /** Low, wide and shaggy, with its small ears out at the sides of a flat face. Texture 128x128. */
    static final PadfootModel.Build PALLAS_CAT =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("pallas_cat"), "main"), 8.6F, 8.6F, 8.6F, 0.46F);

    /** Small and pale, with a broad head, wide low ears and black bands round its legs. Texture 128x64. */
    static final PadfootModel.Build SAND_CAT =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("sand_cat"), "main"), 7.6F, 7.8F, 6.4F, 0.46F);

    /** The smallest of the foxes, and mostly ears. Texture 128x64. */
    static final PadfootModel.Build FENNEC_FOX =
            new PadfootModel.Build(new ModelLayerLocation(ReikosFarming.id("fennec_fox"), "main"), 5.2F, 5.4F, 5.4F, 0.4F);

    private PadfootLayers() {
    }

    static LayerDefinition serval() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -4.0F, -9.3F, 7.0F, 8.0F, 19.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(30, 27).addBox(-4.0F, -4.2F, -9.81F, 8.0F, 8.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, -0.21F))
                        .texOffs(52, 0).addBox(-4.0F, -4.5F, 2.554F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-0.2F, -0.3F, -0.454F)),
                PartPose.offsetAndRotation(0.0F, 6.4F, 0.0F, -0.04F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(104, 0).addBox(-2.5F, -7.45F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(-0.1F, -0.05F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.2F, -7.6F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-4.0F, -7.0F, -5.5F, 8.0F, 7.0F, 7.0F)
                        .texOffs(110, 16).addBox(-2.0F, -3.1F, -7.65F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -5.2F, -1.0F, -0.5F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 16).addBox(-3.0F, -7.0F, -0.5F, 6.0F, 7.0F, 1.0F),
                    PartPose.offsetAndRotation(2.5F * out, -6.3F, -0.4F, -0.05F, -0.2F * out, 0.16F * out));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(104, 14).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 1.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -5.54F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(82, 16).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 9.4F, -0.95F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(96, 16).addBox(-1.0F, -1.0F, -0.7F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.1F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(112, 27).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.15F, -0.15F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.6F, 0.15F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 27).addBox(-1.5F, -2.2F, -2.5F, 3.0F, 8.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.4F)),
                    PartPose.offset(2.0F * out, 10.0F, -6.5F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 27).addBox(-1.5F, -0.7F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                    PartPose.offset(0.0F, 5.6F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 27).addBox(-1.5F, -1.7F, -2.45F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.05F, -0.1F, -0.05F)),
                    PartPose.offset(0.0F, 8.2F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 0).addBox(-2.0F, -2.8F, -3.0F, 4.0F, 10.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(1.9F * out, 9.4704F, 6.6F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 27).addBox(-1.5F, -1.8F, -1.65F, 3.0F, 9.0F, 3.0F, new CubeDeformation(-0.35F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 7.0F, 1.05F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 16).addBox(-1.5F, -1.7F, -2.85F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.05F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 7.6F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition caracal() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -4.0F, -9.2F, 7.0F, 8.0F, 19.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(0, 27).addBox(-4.0F, -4.55F, -9.81F, 8.0F, 9.0F, 6.0F, new CubeDeformation(-0.1F, -0.45F, -0.21F))
                        .texOffs(74, 0).addBox(-4.0F, -4.8F, 2.686F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F, 0.0F, -0.386F)),
                PartPose.offsetAndRotation(0.0F, 8.2F, 0.0F, -0.08F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(58, 27).addBox(-3.0F, -6.05F, -3.0F, 6.0F, 8.0F, 6.0F, new CubeDeformation(-0.3F, -0.45F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -7.6F, 0.7F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 27).addBox(-4.0F, -7.0F, -5.5F, 8.0F, 7.0F, 7.0F)
                        .texOffs(12, 42).addBox(-2.0F, -3.1F, -7.65F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -4.0F, -1.2F, -0.62F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition ear = head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 42).addBox(-2.5F, -6.0F, -0.5F, 5.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(2.9F * out, -6.3F, -0.4F, -0.05F, -0.25F * out, 0.34F * out));
            // The long black tufts on the tips of its ears.
            ear.addOrReplaceChild(side + "tuft", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 0).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.07F, 0.07F, -0.03F)),
                    PartPose.offsetAndRotation(0.0F, -5.4F, 0.1F, 0.0F, 0.0F, 0.35F * out));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(106, 12).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 1.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -5.54F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(52, 17).addBox(-1.5F, -1.5F, -0.8F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.45F, -0.45F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, 9.6F, -0.95F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(106, 17).addBox(-1.0F, -1.0F, -0.4F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.05F, -0.05F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.4F, 0.12F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(106, 27).addBox(-1.0F, -1.0F, -0.8F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.2F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 0).addBox(-2.0F, -2.0F, -2.5F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                    PartPose.offset(2.1F * out, 12.2F, -6.4F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 27).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F)),
                    PartPose.offset(0.0F, 5.0F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 17).addBox(-2.0F, -1.75F, -2.95F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.05F, -0.4F)),
                    PartPose.offset(0.0F, 6.6F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 0).addBox(-2.0F, -3.0F, -3.5F, 4.0F, 10.0F, 7.0F, new CubeDeformation(-0.05F, -0.4F, -0.2F)),
                    PartPose.offsetAndRotation(1.95F * out, 11.1701F, 6.5F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 27).addBox(-1.5F, -2.0F, -1.65F, 3.0F, 8.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 6.6F, 1.2F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 17).addBox(-2.0F, -1.75F, -2.9F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.05F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 6.2F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition lynx() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -4.5F, -9.4F, 9.0F, 9.0F, 19.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F))
                        .texOffs(0, 28).addBox(-5.0F, -5.15F, -10.086F, 10.0F, 10.0F, 6.0F, new CubeDeformation(-0.3F, -0.35F, -0.086F))
                        .texOffs(82, 0).addBox(-5.0F, -5.6F, 2.686F, 10.0F, 9.0F, 8.0F, new CubeDeformation(-0.2F, 0.0F, -0.386F)),
                PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.1F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(64, 28).addBox(-3.5F, -5.45F, -3.5F, 7.0F, 7.0F, 7.0F, new CubeDeformation(-0.2F, -0.05F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -8.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 28).addBox(-4.5F, -8.0F, -5.5F, 9.0F, 8.0F, 7.0F)
                        .texOffs(102, 18).addBox(-2.5F, -3.1F, -7.65F, 5.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, -1.4F, -0.65F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition ear = head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 44).addBox(-2.5F, -5.0F, -0.5F, 5.0F, 5.0F, 1.0F),
                    PartPose.offsetAndRotation(3.1F * out, -7.3F, -0.6F, -0.05F, -0.25F * out, 0.22F * out));
            // The long black tufts on the tips of its ears.
            ear.addOrReplaceChild(side + "tuft", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 10).addBox(-0.5F, -3.6F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.07F, -0.33F, -0.03F)),
                    PartPose.offsetAndRotation(0.0F, -4.4F, 0.1F, 0.0F, 0.0F, -0.1F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The ruff that sweeps down from its cheeks.
            head.addOrReplaceChild(side + "ruff", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 0).addBox(left ? 0.0F : -5.0F, 0.0F, 0.0F, 5.0F, 10.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(3.7F * out, -6.4F, -3.0F, 0.0F, -0.6F * out, 0.0F));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(102, 24).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 2.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -5.0F, -5.54F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(28, 44).addBox(-1.5F, -1.5F, -0.4F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -3.4F, 9.8F, -0.35F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(40, 44).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.065F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.2F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 28).addBox(-2.0F, -2.3F, -2.5F, 4.0F, 8.0F, 5.0F, new CubeDeformation(-0.15F, -0.3F, 0.0F)),
                    PartPose.offset(2.65F * out, 11.6F, -6.5F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 28).addBox(-2.0F, -0.9F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.45F, -0.3F, -0.45F)),
                    PartPose.offset(0.0F, 5.4F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 18).addBox(-2.5F, -2.5F, -3.95F, 5.0F, 3.0F, 6.0F, new CubeDeformation(-0.25F, -0.3F, -0.1F)),
                    PartPose.offset(0.0F, 6.8F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 0).addBox(-2.5F, -2.7F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.35F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(2.55F * out, 10.1701F, 6.1F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 44).addBox(-2.0F, -1.8F, -2.15F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.45F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 7.2F, 1.35F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 18).addBox(-2.5F, -2.5F, -4.45F, 5.0F, 3.0F, 7.0F, new CubeDeformation(-0.25F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 6.6F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition pallasCat() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -4.5F, -9.0F, 10.0F, 9.0F, 18.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F))
                        .texOffs(92, 0).addBox(-5.5F, -4.8F, -9.534F, 11.0F, 10.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, -0.334F))
                        .texOffs(56, 0).addBox(-5.5F, -4.95F, 2.526F, 11.0F, 10.0F, 7.0F, new CubeDeformation(-0.2F, -0.25F, -0.226F)),
                PartPose.offset(0.0F, 13.6F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(60, 27).addBox(-4.0F, -4.25F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -6.8F, 0.95F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-5.5F, -8.0F, -5.5F, 11.0F, 8.0F, 7.0F)
                        .texOffs(52, 42).addBox(-2.5F, -3.1F, -6.75F, 5.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -2.2F, -1.4F, -0.95F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 42).addBox(-2.0F, -3.0F, -0.5F, 4.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(5.2F * out, -5.4F, 0.2F, 0.0F, -0.35F * out, 1.0F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The ruff that sweeps down from its cheeks.
            head.addOrReplaceChild(side + "ruff", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 17).addBox(left ? 0.0F : -4.0F, 0.0F, 0.0F, 4.0F, 8.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(5.0F * out, -6.0F, -2.6F, 0.0F, -0.6F * out, 0.0F));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(92, 16).addBox(-5.5F, 0.0F, 0.0F, 11.0F, 1.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -5.54F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(56, 17).addBox(-2.0F, -2.0F, -0.7F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 8.6F, -0.75F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(76, 17).addBox(-2.0F, -2.0F, -0.7F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.6F, 0.3F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(96, 17).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.6F, 0.4F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 27).addBox(-2.0F, -2.3F, -2.5F, 4.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F)),
                    PartPose.offset(3.1F * out, 16.0F, -6.0F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 27).addBox(-2.0F, -0.6F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F)),
                    PartPose.offset(0.0F, 3.4F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 42).addBox(-2.0F, -1.7F, -2.8F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                    PartPose.offset(0.0F, 4.4F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 27).addBox(-2.5F, -2.6F, -3.5F, 5.0F, 7.0F, 7.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(2.9F * out, 15.5074F, 5.6F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 42).addBox(-2.0F, -1.6F, -2.15F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, 0.0F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.8F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 42).addBox(-2.0F, -1.7F, -2.7F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F)),
                    PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition sandCat() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -3.5F, -7.9F, 7.0F, 7.0F, 16.0F, new CubeDeformation(-0.3F))
                        .texOffs(0, 23).addBox(-4.0F, -3.5F, -8.344F, 8.0F, 7.0F, 5.0F, new CubeDeformation(-0.4F, -0.2F, -0.144F))
                        .texOffs(46, 0).addBox(-4.0F, -3.85F, 1.998F, 8.0F, 7.0F, 7.0F, new CubeDeformation(-0.3F, -0.25F, -0.498F)),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(26, 23).addBox(-3.0F, -4.25F, -2.5F, 6.0F, 6.0F, 5.0F, new CubeDeformation(-0.3F, -0.25F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -6.2F, 0.8F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(76, 0).addBox(-4.5F, -7.0F, -4.5F, 9.0F, 7.0F, 6.0F)
                        .texOffs(116, 14).addBox(-1.5F, -3.1F, -5.95F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, -1.0F, -0.8F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 14).addBox(-3.0F, -6.0F, -0.5F, 6.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(3.7F * out, -4.4F, -0.2F, -0.1F, -0.3F * out, 0.8F * out));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(106, 12).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 1.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -4.54F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(102, 14).addBox(-1.0F, -1.0F, -0.4F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -1.8F, 7.8F, -0.8F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(62, 23).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.05F, -0.05F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.25F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(76, 23).addBox(-1.0F, -1.0F, -0.8F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.35F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 23).addBox(-1.5F, -2.3F, -2.0F, 3.0F, 6.0F, 4.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F)),
                    PartPose.offset(1.95F * out, 15.8F, -5.5F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 14).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F)),
                    PartPose.offset(0.0F, 3.4F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 23).addBox(-2.0F, -1.65F, -2.35F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.15F, -0.05F)),
                    PartPose.offset(0.0F, 4.6F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 0).addBox(-2.0F, -2.6F, -2.5F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(1.9F * out, 15.567F, 5.5F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 14).addBox(-1.5F, -1.6F, -1.65F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 4.4F, 0.5F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(70, 14).addBox(-2.0F, -1.65F, -2.8F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.15F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition fennecFox() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.0F, -5.4F, 6.0F, 6.0F, 11.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                        .texOffs(96, 0).addBox(-3.0F, -3.0F, -6.188F, 6.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.388F))
                        .texOffs(34, 0).addBox(-3.5F, -3.25F, 1.414F, 7.0F, 6.0F, 5.0F, new CubeDeformation(-0.4F, -0.25F, -0.314F)),
                PartPose.offset(0.0F, 14.6F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-2.0F, -4.25F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.8F, -4.2F, 0.6F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(58, 0).addBox(-3.5F, -6.0F, -3.5F, 7.0F, 6.0F, 5.0F)
                        .texOffs(62, 17).addBox(-1.5F, -2.9F, -6.75F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, -0.6F, -0.6F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 0).addBox(-2.5F, -9.0F, -0.5F, 5.0F, 9.0F, 1.0F),
                    PartPose.offsetAndRotation(2.5F * out, -5.2F, -0.6F, -0.06F, -0.2F * out, 0.5F * out));
        }
        // Shut when it sleeps, and now and then for a blink.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(54, 11).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 2.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -3.54F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(76, 17).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, 5.4F, -0.75F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(16, 17).addBox(-2.0F, -2.0F, -0.4F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.3F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(34, 17).addBox(-2.0F, -2.0F, -0.8F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.2F, 0.25F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 17).addBox(-1.0F, -2.4F, -1.5F, 2.0F, 6.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, -0.3F)),
                    PartPose.offset(1.8F * out, 16.6F, -3.6F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 17).addBox(-1.0F, -0.8F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                    PartPose.offset(0.0F, 3.2F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 11).addBox(-1.0F, -1.4F, -1.65F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.4F, -0.2F)),
                    PartPose.offset(0.0F, 4.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 0).addBox(-1.5F, -2.9F, -2.0F, 3.0F, 7.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(1.7F * out, 16.1849F, 3.7F, -0.2F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 17).addBox(-1.0F, -1.6F, -1.15F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.25F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 3.8F, 0.35F, 0.5F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 11).addBox(-1.0F, -1.4F, -1.6F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, -0.3F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }
}
