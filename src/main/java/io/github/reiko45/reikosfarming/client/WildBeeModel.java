package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wildbee.WildBee;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A bumblebee or a mason bee: a furry body (the face painted on its front), a pair of antennae, two flat wings on its back and
 * three pairs of legs, each pair a flat strip under it. The bumblebee's body is short and round, the mason bee's longer and
 * slimmer. It's drawn translucent, so the wings are see-through.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. In flight the wings are a blur of beats and the body hums up
 * and down; settled on a flower, it folds its wings back over its body and its legs work at the pollen.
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

    /** The bumblebee: a 6x6x8 body, round and furry. */
    public static LayerDefinition createBumblebeeLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 6.0F, 8.0F),
                PartPose.offset(0.0F, 20.0F, 0.0F));
        root.addOrReplaceChild("antennae", CubeListBuilder.create().texOffs(0, 22).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 2.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 18.0F, -4.0F, -0.3F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 16).addBox(-5.0F, 0.0F, -1.0F, 5.0F, 0.0F, 4.0F),
                PartPose.offset(-1.0F, 17.0F, -1.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(0.0F, 0.0F, -1.0F, 5.0F, 0.0F, 4.0F),
                PartPose.offset(1.0F, 17.0F, -1.0F));
        legs(root, 3.0F, 23.0F, -2.0F, 0.0F, 2.0F, 26);
        return LayerDefinition.create(mesh, 32, 32);
    }

    /** The mason bee: a 4x4x7 body, slim. */
    public static LayerDefinition createMasonBeeLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 7.0F),
                PartPose.offset(0.0F, 21.0F, 0.0F));
        root.addOrReplaceChild("antennae", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, -2.0F, 0.0F, 3.0F, 2.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 20.0F, -4.0F, -0.3F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 12).addBox(-4.0F, 0.0F, -1.0F, 4.0F, 0.0F, 3.0F),
                PartPose.offset(-0.5F, 19.0F, -1.5F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 12).mirror().addBox(0.0F, 0.0F, -1.0F, 4.0F, 0.0F, 3.0F),
                PartPose.offset(0.5F, 19.0F, -1.5F));
        legs(root, 2.0F, 23.0F, -2.0F, 0.0F, 1.5F, 19);
        return LayerDefinition.create(mesh, 32, 32);
    }

    /** Three pairs of legs, each a flat strip {@code halfWidth * 2} across hanging from {@code y}, at three places along the body. */
    private static void legs(PartDefinition root, float halfWidth, float y, float front, float middle, float back, int v) {
        String[] names = {"front_legs", "middle_legs", "back_legs"};
        float[] at = {front, middle, back};
        for (int i = 0; i < 3; i++) {
            root.addOrReplaceChild(names[i], CubeListBuilder.create().texOffs(0, v).addBox(-halfWidth, 0.0F, 0.0F, halfWidth * 2.0F, 1.0F, 0.0F),
                    PartPose.offset(0.0F, y, at[i]));
        }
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
