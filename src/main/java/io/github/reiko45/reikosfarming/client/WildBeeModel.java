package io.github.reiko45.reikosfarming.client;


import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wildbee.WildBee;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A bumblebee or a mason bee: a furry body with rings of fur standing out round it, a head with big dark eyes and elbowed
 * antennae, two pairs of veined wings and three pairs of legs, a bumblebee's hind ones loaded with pollen. The bumblebee's
 * body is short and round, the mason bee's longer and slimmer. It's drawn translucent, so the wings are see-through.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. In flight the wings are a blur of beats and the body
 * hums up and down; settled on a flower, it folds its wings back over its body and its legs work at the pollen.
 */
public class WildBeeModel<T extends WildBee> extends HierarchicalModel<T> {
    public static final ModelLayerLocation BUMBLEBEE = new ModelLayerLocation(ReikosFarming.id("bumblebee"), "main");
    public static final ModelLayerLocation MASON_BEE = new ModelLayerLocation(ReikosFarming.id("mason_bee"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart antennae;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart frontLegs;
    private final ModelPart middleLegs;
    private final ModelPart backLegs;

    public WildBeeModel(ModelPart root) {
        // Translucent, for the see-through wings.
        super(RenderType::entityTranslucent);
        this.root = root;
        this.body = root.getChild("body");
        this.antennae = root.getChild("antennae");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.frontLegs = root.getChild("front_legs");
        this.middleLegs = root.getChild("middle_legs");
        this.backLegs = root.getChild("back_legs");
    }

    /** The bumblebee: a body about 6x6x8, round and furry. Texture 128x64. */
    public static LayerDefinition createBumblebeeLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(18, 0).addBox(-2.5F, -2.8F, -2.85F, 5.0F, 5.0F, 3.5F, new CubeDeformation(-0.2F, -0.2F, -0.05F))
                        .texOffs(49, 0).addBox(-2.0F, -3.15F, -2.35F, 4.0F, 5.5F, 2.5F, new CubeDeformation(-0.2F, -0.05F, -0.05F))
                        .texOffs(0, 0).addBox(-2.75F, -2.85F, 0.3F, 5.5F, 5.5F, 3.5F, new CubeDeformation(-0.05F, -0.15F, -0.1F))
                        .texOffs(41, 9).addBox(-3.25F, -1.75F, 0.8F, 6.5F, 3.5F, 2.5F, new CubeDeformation(-0.2F, -0.05F, -0.1F))
                        .texOffs(35, 0).addBox(-2.25F, -3.3F, 0.75F, 4.5F, 6.0F, 2.5F, new CubeDeformation(-0.1F, -0.05F, -0.1F))
                        .texOffs(12, 16).addBox(-2.0F, -2.1F, 3.4F, 4.0F, 4.0F, 1.5F, new CubeDeformation(-0.1F))
                        .texOffs(50, 16).addBox(-1.0F, -1.1F, 4.45F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.15F))
                        .texOffs(0, 16).addBox(-3.0F, -3.4F, -1.9F, 6.0F, 6.0F, 0.0F, ONE_FACE)
                        .texOffs(28, 9).addBox(-3.1F, -3.5F, -0.6F, 6.2F, 6.2F, 0.0F, ONE_FACE)
                        .texOffs(0, 9).addBox(-3.5F, -3.7F, 1.3F, 7.0F, 7.0F, 0.0F, ONE_FACE)
                        .texOffs(14, 9).addBox(-3.4F, -3.6F, 2.8F, 6.8F, 6.8F, 0.0F, ONE_FACE)
                        .texOffs(23, 16).addBox(-2.6F, -2.7F, 4.2F, 5.2F, 5.2F, 0.0F, ONE_FACE)
                        .texOffs(34, 16).addBox(-1.75F, -1.5F, -4.4F, 3.5F, 3.5F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.1F))
                        .texOffs(59, 9).addBox(-1.95F, -1.35F, -4.45F, 1.0F, 2.5F, 1.5F, new CubeDeformation(-0.05F, -0.15F, -0.05F))
                        .texOffs(45, 16).addBox(0.95F, -1.35F, -4.45F, 1.0F, 2.5F, 1.5F, new CubeDeformation(-0.05F, -0.15F, -0.05F))
                        .texOffs(59, 13).addBox(-0.5F, 1.5F, -4.6F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 20.0F, 0.0F));
        parts.addOrReplaceChild("antennae", CubeListBuilder.create()
                        .texOffs(45, 20).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 2.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 18.9F, -4.2F, 0.75F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 22).addBox(left ? 0.0F : -6.0F, 0.0F, -1.4F, 6.0F, 0.0F, 4.0F, FLAT_FACE)
                            .texOffs(20, 22).addBox(left ? 0.0F : -4.2F, 0.12F, 1.2F, 4.2F, 0.0F, 2.6F, FLAT_FACE),
                    PartPose.offset(1.0F * out, 17.0F, -1.0F));
        }
        parts.addOrReplaceChild("front_legs", CubeListBuilder.create()
                        .texOffs(56, 16).addBox(-2.1F, -1.425F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.175F, -0.15F))
                        .texOffs(62, 0).addBox(-1.97F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(60, 16).addBox(1.1F, -1.425F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.175F, -0.15F))
                        .texOffs(62, 2).addBox(1.47F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 23.0F, -2.0F));
        parts.addOrReplaceChild("middle_legs", CubeListBuilder.create()
                        .texOffs(35, 22).addBox(-2.6F, -1.425F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.225F, -0.2F))
                        .texOffs(62, 4).addBox(-2.47F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(39, 22).addBox(1.6F, -1.425F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.225F, -0.2F))
                        .texOffs(62, 6).addBox(1.97F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 23.0F, 0.0F));
        parts.addOrReplaceChild("back_legs", CubeListBuilder.create()
                        .texOffs(43, 22).addBox(-2.7F, -1.525F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.125F, -0.2F))
                        .texOffs(53, 20).addBox(-2.57F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(51, 22).addBox(-2.9F, -0.97F, -0.1F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.05F, -0.1F, 0.1F))
                        .texOffs(47, 22).addBox(1.7F, -1.525F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.125F, -0.2F))
                        .texOffs(55, 20).addBox(2.07F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(55, 22).addBox(1.9F, -0.97F, -0.1F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.05F, -0.1F, 0.1F)),
                PartPose.offset(0.0F, 23.0F, 2.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** The mason bee: a body about 4x4x7, slim, in metal blue. Texture 64x48. */
    public static LayerDefinition createMasonBeeLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.75F, -1.95F, -2.45F, 3.5F, 3.5F, 2.5F, new CubeDeformation(-0.15F, -0.15F, -0.05F))
                        .texOffs(0, 16).addBox(-1.25F, -2.3F, -2.1F, 2.5F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.2F, -0.1F))
                        .texOffs(12, 0).addBox(-1.75F, -1.75F, -0.25F, 3.5F, 3.5F, 2.5F, new CubeDeformation(0.0F, -0.15F, -0.15F))
                        .texOffs(10, 6).addBox(-1.5F, -1.45F, 1.75F, 3.0F, 3.0F, 1.5F, new CubeDeformation(0.0F, -0.15F, -0.15F))
                        .texOffs(9, 16).addBox(-1.0F, -0.9F, 2.8F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F))
                        .texOffs(19, 6).addBox(-2.1F, -2.4F, -1.6F, 4.2F, 4.2F, 0.0F, ONE_FACE)
                        .texOffs(0, 11).addBox(-2.1F, -2.4F, -0.6F, 4.2F, 4.2F, 0.0F, ONE_FACE)
                        .texOffs(0, 6).addBox(-1.5F, -1.35F, -4.1F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.1F))
                        .texOffs(24, 0).addBox(-1.75F, -1.1F, -4.05F, 1.0F, 2.0F, 1.5F, new CubeDeformation(-0.15F, -0.1F, -0.15F))
                        .texOffs(26, 11).addBox(0.75F, -1.1F, -4.05F, 1.0F, 2.0F, 1.5F, new CubeDeformation(-0.15F, -0.1F, -0.15F))
                        .texOffs(28, 9).addBox(-0.5F, 1.0F, -4.3F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.1F, -0.1F)),
                PartPose.offset(0.0F, 21.0F, 0.0F));
        parts.addOrReplaceChild("antennae", CubeListBuilder.create()
                        .texOffs(24, 4).addBox(-1.5F, -2.0F, 0.0F, 3.0F, 2.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 20.0F, -3.9F, 0.75F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(9, 11).addBox(left ? 0.0F : -4.8F, 0.0F, -1.2F, 4.8F, 0.0F, 3.2F, FLAT_FACE)
                            .texOffs(15, 16).addBox(left ? 0.0F : -3.4F, 0.12F, 0.9F, 3.4F, 0.0F, 2.1F, FLAT_FACE),
                    PartPose.offset(0.5F * out, 19.0F, -1.5F));
        }
        parts.addOrReplaceChild("front_legs", CubeListBuilder.create()
                        .texOffs(28, 6).addBox(-1.7F, -1.075F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(-0.2F, -0.075F, -0.2F))
                        .texOffs(29, 0).addBox(-1.57F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(27, 16).addBox(0.7F, -1.075F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(-0.2F, -0.075F, -0.2F))
                        .texOffs(29, 2).addBox(1.07F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 23.0F, -2.0F));
        parts.addOrReplaceChild("middle_legs", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-2.0F, -1.075F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(-0.2F, -0.075F, -0.2F))
                        .texOffs(30, 4).addBox(-1.87F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(4, 19).addBox(1.0F, -1.075F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(-0.2F, -0.075F, -0.2F))
                        .texOffs(16, 19).addBox(1.37F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 23.0F, 0.0F));
        parts.addOrReplaceChild("back_legs", CubeListBuilder.create()
                        .texOffs(8, 19).addBox(-2.0F, -1.125F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(-0.2F, -0.025F, -0.2F))
                        .texOffs(18, 19).addBox(-1.87F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(12, 19).addBox(1.0F, -1.125F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(-0.2F, -0.025F, -0.2F))
                        .texOffs(20, 19).addBox(1.37F, 0.1F, -0.5F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.05F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 23.0F, 1.5F));
        return LayerDefinition.create(mesh, 32, 24);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T bee, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float phase = bee.getId() * 0.7F;
        if (bee.isPerched()) {
            // Wings folded back flat over the body, and legs busy at the pollen.
            rightWing.yRot = 0.35F;
            leftWing.yRot = -0.35F;
            rightWing.zRot = 0.05F;
            leftWing.zRot = -0.05F;
            frontLegs.xRot = Mth.sin(ageInTicks * 0.9F + phase) * 0.35F;
            middleLegs.xRot = Mth.sin(ageInTicks * 0.9F + phase + 2.0F) * 0.2F;
            backLegs.xRot = Mth.sin(ageInTicks * 0.9F + phase + 4.0F) * 0.3F;
        } else {
            // A blur of wing beats, and a humming body.
            float beat = Mth.cos(ageInTicks * 2.6F + phase) * Mth.PI * 0.18F;
            rightWing.zRot = beat;
            leftWing.zRot = -beat;
            float hum = Mth.cos(ageInTicks * 0.25F + phase) * 0.5F;
            for (ModelPart part : new ModelPart[] {body, antennae, rightWing, leftWing, frontLegs, middleLegs, backLegs}) {
                part.y += hum;
            }
            // Legs hang back a little in flight.
            frontLegs.xRot = 0.45F;
            middleLegs.xRot = 0.55F;
            backLegs.xRot = 0.65F;
        }
        antennae.xRot += Mth.sin(ageInTicks * 0.2F + phase) * 0.08F;
    }
}
