package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ferret.FerretEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A ferret: a long, low body on short legs, a small round-eared head with a pointed snout, and a long tail. Asleep (told to
 * stay) it lies flat out, legs splayed, as ferrets do. In its war dance it twists and hops with its head up and its tail
 * fluffed. Texture 64x32.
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
        PartDefinition torso = mesh.getRoot().addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -1.5F, -5.0F, 3.0F, 3.0F, 10.0F),
                PartPose.offset(0.0F, 20.5F, 0.0F));
        torso.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(26, 0).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(26, 6).addBox(-1.0F, -0.5F, -5.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(38, 0).addBox(-2.0F, -2.0F, -1.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(38, 0).mirror().addBox(1.0F, -2.0F, -1.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -0.5F, -4.5F));
        torso.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(42, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, 4.5F, -0.35F, 0.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 14).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 14).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F);
        torso.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-1.0F, 1.5F, 3.5F));
        torso.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(1.0F, 1.5F, 3.5F));
        torso.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-1.0F, 1.5F, -3.5F));
        torso.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(1.0F, 1.5F, -3.5F));
        return LayerDefinition.create(mesh, 64, 32);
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
