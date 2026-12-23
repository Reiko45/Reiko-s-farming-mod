package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ferret.FerretEntity;
import net.minecraft.client.model.HierarchicalModel;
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
 * A ferret: a long, low body on short legs, a small round-eared head with a pointed snout, and a long tail. Asleep (told to
 * stay) it lies flat out, legs splayed, as ferrets do. In its war dance it twists and hops with its head up and its tail
 * fluffed. Texture 128x48, drawn twice as fine as usual.
 */
public class FerretModel extends HierarchicalModel<FerretEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("ferret"), "main");

    private final ModelPart root;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public FerretModel(ModelPart root) {
        this.root = root;
        this.torso = root.getChild("torso");
        this.head = torso.getChild("head");
        this.tail = torso.getChild("tail");
        this.rightHindLeg = torso.getChild("right_hind_leg");
        this.leftHindLeg = torso.getChild("left_hind_leg");
        this.rightFrontLeg = torso.getChild("right_front_leg");
        this.leftFrontLeg = torso.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition torso = parts.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(41, 7).addBox(-1.5F, -1.7F, -5.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, 0.0F))
                        .texOffs(0, 0).addBox(-1.75F, -1.9F, -4.05F, 3.5F, 3.5F, 3.5F, new CubeDeformation(-0.15F, -0.2F, -0.15F))
                        .texOffs(0, 7).addBox(-1.5F, -2.15F, -1.2F, 3.0F, 3.5F, 3.0F, new CubeDeformation(0.0F, -0.15F, 0.0F))
                        .texOffs(28, 0).addBox(-1.75F, -2.15F, 1.35F, 3.5F, 3.5F, 3.0F, new CubeDeformation(-0.1F, -0.05F, -0.05F))
                        .texOffs(51, 7).addBox(-1.5F, -1.8F, 3.7F, 3.0F, 3.0F, 1.5F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(28, 7).addBox(-1.25F, -2.6F, -0.4F, 2.5F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.15F, 0.0F)),
                PartPose.offset(0.0F, 20.5F, 0.0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(14, 0).addBox(-1.75F, -1.7F, -3.15F, 3.5F, 3.0F, 3.5F, new CubeDeformation(0.0F, 0.0F, -0.15F))
                        .texOffs(7, 14).addBox(-2.0F, -0.65F, -1.95F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.15F, -0.05F))
                        .texOffs(35, 14).addBox(-1.5F, -2.0F, -2.35F, 3.0F, 0.5F, 2.5F, new CubeDeformation(-0.1F, 0.0F, -0.15F))
                        .texOffs(27, 14).addBox(-1.0F, -0.35F, -4.5F, 2.0F, 1.5F, 2.0F, new CubeDeformation(-0.1F, -0.05F, -0.2F))
                        .texOffs(60, 7).addBox(-0.5F, -0.6F, -4.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, -0.15F))
                        .texOffs(0, 19).addBox(-0.75F, 0.95F, -4.0F, 1.5F, 0.5F, 2.0F),
                PartPose.offset(0.0F, -0.5F, -4.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(21, 19).addBox(-0.75F, -1.05F, -0.5F, 1.5F, 1.5F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(1.55F * out, -1.5F, -0.8F, 0.0F, -0.25F * out, 0.4F * out));
        }
        torso.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(19, 14).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(41, 0).addBox(-1.25F, -1.25F, 0.7F, 2.5F, 2.5F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(46, 14).addBox(-0.75F, -0.75F, 4.15F, 1.5F, 1.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                        .texOffs(60, 9).addBox(-0.5F, -0.5F, 5.25F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.1F, -0.05F))
                        .texOffs(12, 7).addBox(-1.3F, 0.0F, 1.0F, 2.6F, 0.0F, 4.6F, FLAT_FACE),
                PartPose.offsetAndRotation(0.0F, -0.5F, 4.5F, -0.35F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            torso.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 0).addBox(left ? -0.9F : -1.1F, -1.95F, -1.3F, 2.0F, 3.0F, 2.5F, new CubeDeformation(-0.2F, -0.15F, 0.0F))
                            .texOffs(52, 14).addBox(-0.75F, 0.35F, -0.55F, 1.5F, 1.5F, 1.5F, new CubeDeformation(-0.1F, -0.15F, -0.15F))
                            .texOffs(7, 19).addBox(-0.75F, 1.5F, -1.2F, 1.5F, 0.5F, 2.0F, new CubeDeformation(-0.0F, 0.05F, 0.05F))
                            .texOffs(54, 6).addBox(left ? 0.28F : -0.78F, 1.6F, -1.5F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.13F, -0.1F, -0.05F))
                            .texOffs(56, 6).addBox(left ? -0.0733F : -0.4267F, 1.6F, -1.5F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.13F, -0.1F, -0.05F))
                            .texOffs(58, 6).addBox(left ? -0.4267F : -0.0733F, 1.6F, -1.5F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.13F, -0.1F, -0.05F))
                            .texOffs(60, 6).addBox(left ? -0.78F : 0.28F, 1.6F, -1.5F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.13F, -0.1F, -0.05F)),
                    PartPose.offset(1.0F * out, 1.5F, 3.5F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            torso.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 14).addBox(left ? -0.7F : -0.8F, -1.55F, -1.0F, 1.5F, 2.5F, 2.0F, new CubeDeformation(-0.05F, -0.15F, -0.2F))
                            .texOffs(58, 14).addBox(-0.75F, 0.3F, -0.75F, 1.5F, 1.5F, 1.5F, new CubeDeformation(-0.15F, -0.1F, -0.2F))
                            .texOffs(14, 19).addBox(-0.75F, 1.5F, -1.2F, 1.5F, 0.5F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                            .texOffs(62, 6).addBox(left ? 0.23F : -0.73F, 1.6F, -1.325F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.13F, -0.1F, -0.025F))
                            .texOffs(60, 11).addBox(left ? -0.09F : -0.41F, 1.6F, -1.325F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.13F, -0.1F, -0.025F))
                            .texOffs(62, 11).addBox(left ? -0.41F : -0.09F, 1.6F, -1.325F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.13F, -0.1F, -0.025F))
                            .texOffs(12, 12).addBox(left ? -0.73F : 0.23F, 1.6F, -1.325F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.13F, -0.1F, -0.025F)),
                    PartPose.offset(1.0F * out, 1.5F, -3.5F));
        }
        return LayerDefinition.create(mesh, 64, 24);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(FerretEntity ferret, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (ferret.isInSittingPose()) {
            // Asleep, flat out: belly on the ground, front legs stretched forward and hind legs back, chin down.
            torso.y += 1.5F;
            rightFrontLeg.xRot = -1.45F;
            leftFrontLeg.xRot = -1.35F;
            rightHindLeg.xRot = 1.45F;
            leftHindLeg.xRot = 1.35F;
            head.yRot = 0.45F;
            head.xRot = 0.15F;
            head.y += 0.5F;
            tail.xRot = -0.05F;
            tail.yRot = 0.3F;
            // Breathing.
            torso.yScale = 1.0F + Mth.sin(ageInTicks * 0.12F) * 0.04F;
            return;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        // A quick scampering gait, the body bobbing as it bounds along.
        float stride = limbSwing * 1.1F;
        float swing = 1.3F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + 0.4F) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride + Mth.PI + 0.4F) * swing;
        torso.y -= Math.abs(Mth.sin(stride)) * 0.6F * Math.min(1.0F, limbSwingAmount);
        torso.xRot = Mth.sin(stride) * 0.08F * Math.min(1.0F, limbSwingAmount);
        tail.xRot = -0.35F + Mth.sin(ageInTicks * 0.15F) * 0.05F;
        tail.yRot = Mth.sin(ageInTicks * 0.1F) * 0.15F;

        float dance = ferret.getDance(Mth.frac(ageInTicks));
        if (dance > 0.0F) {
            // The war dance: twisting side to side, rolling, head up and mouth to the sky, tail fluffed up.
            torso.yRot = Mth.sin(dance * Mth.PI * 6.0F) * 0.7F;
            torso.zRot = Mth.sin(dance * Mth.PI * 4.0F) * 0.3F;
            head.xRot = -0.5F;
            tail.xRot = 0.35F;
            tail.xScale = 1.3F;
            tail.yScale = 1.3F;
        }
        // A kit: a big head.
        if (young) {
            head.xScale = 1.3F;
            head.yScale = 1.3F;
            head.zScale = 1.3F;
        }
    }
}
