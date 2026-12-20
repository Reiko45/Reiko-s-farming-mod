package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigEntity;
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
 * A guinea pig: a round, tailless body low on tiny feet, a big blunt head running straight into it, a short muzzle, and soft
 * petal ears drooping at the sides. It scurries with its body bobbing, puts its head down to nibble, and when it popcorns it
 * twists in the air with its feet kicked out. A pup has a bigger head. Texture 64x32.
 */
public class GuineaPigModel extends HierarchicalModel<GuineaPigEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("guinea_pig"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public GuineaPigModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -2.5F, -4.5F, 6.0F, 5.0F, 9.0F),
                PartPose.offset(0.0F, 20.5F, 0.5F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-2.5F, -2.5F, -4.0F, 5.0F, 5.0F, 4.0F)
                        .texOffs(48, 0).addBox(-1.5F, -0.5F, -5.0F, 3.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -1.0F, -3.5F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(48, 4).addBox(-2.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, -2.0F, -1.0F, 0.0F, 0.0F, -0.55F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(48, 4).mirror().addBox(0.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, -2.0F, -1.0F, 0.0F, 0.0F, 0.55F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F);
        body.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-1.8F, 2.5F, 3.0F));
        body.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(1.8F, 2.5F, 3.0F));
        body.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-1.8F, 2.5F, -2.5F));
        body.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(1.8F, 2.5F, -2.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GuineaPigEntity pig, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;

        // A quick, short-stepping scurry, the round body bobbing along.
        float stride = limbSwing * 1.6F;
        float swing = 1.1F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        body.y -= Math.abs(Mth.sin(stride)) * 0.5F * Math.min(1.0F, limbSwingAmount);
        // The ears twitch now and then.
        float twitch = Mth.sin(ageInTicks * 0.9F) * Math.max(0.0F, Mth.sin(ageInTicks * 0.07F) - 0.9F) * 4.0F;
        rightEar.zRot -= twitch * 0.3F;
        leftEar.zRot += twitch * 0.3F;

        float nibble = pig.getNibble(partialTick);
        if (nibble > 0.0F) {
            // Head down to the grass, chewing.
            head.xRot = 0.55F * nibble + Mth.sin(ageInTicks * 1.8F) * 0.06F * nibble;
            head.y += 0.8F * nibble;
        }

        float popcorn = pig.getPopcorn(partialTick);
        if (popcorn > 0.0F) {
            // A popcorn: a twist one way and back in the air, feet kicked out, head flicked up.
            float arc = Mth.sin(popcorn * Mth.PI);
            body.yRot = Mth.sin(popcorn * Mth.PI * 2.0F) * 0.7F;
            body.zRot = Mth.sin(popcorn * Mth.PI * 2.0F) * 0.25F;
            head.xRot = -0.35F * arc;
            rightHindLeg.xRot = 0.9F * arc;
            leftHindLeg.xRot = 0.9F * arc;
            rightFrontLeg.xRot = -0.8F * arc;
            leftFrontLeg.xRot = -0.8F * arc;
        }

        if (young) {
            // A pup: a big head on a little body.
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
            head.z += 0.4F;
        }
    }
}
