package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogEntity;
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
 * A prairie dog: a plump, short-legged body, a blunt head with hardly any ears, and a short tail with a black tip. On watch it stands
 * bolt upright with its hands on its belly; it jerks as it barks, flings itself back with its arms in the air to yip, and leans in
 * nose to nose for a kiss. Texture 64x32.
 */
public class PrairieDogModel extends HierarchicalModel<PrairieDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("prairie_dog"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public PrairieDogModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.tail = body.getChild("tail");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        // Pivoted at its haunches, so it can stand up on them.
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -4.5F, -7.0F, 6.0F, 5.0F, 9.0F),
                PartPose.offset(0.0F, 21.5F, 3.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-2.5F, -2.5F, -4.0F, 5.0F, 4.0F, 4.0F)
                        .texOffs(48, 0).addBox(-1.5F, -0.5F, -5.0F, 3.0F, 2.0F, 1.0F)
                        .texOffs(56, 0).addBox(-2.6F, -3.0F, -1.2F, 1.0F, 1.0F, 1.0F)
                        .texOffs(56, 0).mirror().addBox(1.6F, -3.0F, -1.2F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -2.8F, -6.7F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(30, 8).addBox(-1.0F, -0.5F, 0.0F, 2.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 1.8F, -0.25F, 0.0F, 0.0F));
        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(48, 4).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F);
        CubeListBuilder mirroredFrontLeg = CubeListBuilder.create().texOffs(48, 4).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F);
        CubeListBuilder hindLeg = CubeListBuilder.create().texOffs(0, 14).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 3.0F, 4.0F);
        CubeListBuilder mirroredHindLeg = CubeListBuilder.create().texOffs(0, 14).mirror().addBox(-1.0F, -1.0F, -2.0F, 2.0F, 3.0F, 4.0F);
        body.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-2.0F, -0.5F, -6.0F));
        body.addOrReplaceChild("left_front_leg", mirroredFrontLeg, PartPose.offset(2.0F, -0.5F, -6.0F));
        body.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-2.4F, 0.5F, 0.0F));
        body.addOrReplaceChild("left_hind_leg", mirroredHindLeg, PartPose.offset(2.4F, 0.5F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PrairieDogEntity dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        float upright = dog.getUpright(partialTick);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;

        // A low, waddling scamper.
        float moving = Math.min(1.0F, limbSwingAmount * 1.4F) * (1.0F - upright);
        float stride = limbSwing * 1.4F;
        rightFrontLeg.xRot = Mth.cos(stride) * 0.9F * moving;
        leftFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 0.9F * moving;
        rightHindLeg.xRot = Mth.cos(stride + Mth.PI) * 0.8F * moving;
        leftHindLeg.xRot = Mth.cos(stride) * 0.8F * moving;
        body.zRot = Mth.sin(stride) * 0.06F * moving;
        tail.xRot += Mth.sin(ageInTicks * 0.3F) * 0.08F;

        PrairieDogEntity.Action action = dog.getAction();
        float actionTicks = dog.getActionTicks() + partialTick;
        if (upright > 0.0F) {
            // Up on its haunches, straight as a post, its hands folded on its belly.
            float lean = action == PrairieDogEntity.Action.KISSING ? 0.95F : 1.42F;
            body.xRot = -lean * upright;
            body.y -= 0.6F * upright;
            body.z -= 2.4F * upright;
            head.xRot += lean * upright;
            rightHindLeg.xRot = lean * upright;
            leftHindLeg.xRot = lean * upright;
            rightFrontLeg.xRot = -0.35F * upright;
            leftFrontLeg.xRot = -0.35F * upright;
            rightFrontLeg.zRot = -0.3F * upright;
            leftFrontLeg.zRot = 0.3F * upright;
            tail.xRot = Mth.lerp(upright, tail.xRot, 1.15F);
            if (action == PrairieDogEntity.Action.BARKING) {
                // Each bark jerks all of it, tail and all.
                float jerk = Math.max(0.0F, Mth.sin(actionTicks * 1.25F));
                head.xRot -= 0.35F * jerk;
                body.y -= 0.35F * jerk;
                tail.xRot += 0.5F * jerk;
            } else if (action == PrairieDogEntity.Action.JUMP_YIP) {
                // Flung back, arms out and nose to the sky, and a little hop off the ground.
                float fling = Mth.sin(Math.min(1.0F, actionTicks / PrairieDogEntity.YIP_TIME) * Mth.PI);
                body.xRot -= 0.45F * fling;
                body.y -= 1.6F * fling;
                head.xRot -= 0.75F * fling;
                rightFrontLeg.xRot = -0.35F - 1.7F * fling;
                leftFrontLeg.xRot = -0.35F - 1.7F * fling;
                rightFrontLeg.zRot = 0.6F * fling;
                leftFrontLeg.zRot = -0.6F * fling;
            } else if (action == PrairieDogEntity.Action.KISSING) {
                // Chin up, leaning in.
                head.xRot -= 0.35F;
                rightFrontLeg.xRot = -0.9F;
                leftFrontLeg.xRot = -0.9F;
            }
        } else if (action == PrairieDogEntity.Action.GRAZING) {
            body.xRot = 0.08F;
            head.xRot = 0.7F + Mth.sin(actionTicks * 0.9F) * 0.08F;
            head.yRot = Mth.sin(actionTicks * 0.25F) * 0.15F;
        } else if (action == PrairieDogEntity.Action.DIGGING) {
            body.xRot = 0.15F;
            head.xRot = 0.55F;
            rightFrontLeg.xRot = -0.3F + Mth.sin(actionTicks * 2.4F) * 1.0F;
            leftFrontLeg.xRot = -0.3F - Mth.sin(actionTicks * 2.4F) * 1.0F;
            tail.xRot = 0.6F;
        }

        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }
}
