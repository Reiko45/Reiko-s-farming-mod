package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.squirrel.SquirrelEntity;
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
 * A squirrel: a slim body on springy haunches, a round head with a short muzzle and tufted ears, and a great bushy tail that
 * curls up in an S over its back. It bounds along with its front and hind feet together, sits up on its haunches to nibble a
 * nut held in its paws, scrabbles at the ground to dig, runs straight up a trunk, and clings there flicking its tail and
 * scolding. Texture 64x32.
 */
public class SquirrelModel extends HierarchicalModel<SquirrelEntity> implements MouthItemLayer.Mouth<SquirrelEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("squirrel"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart plume;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public SquirrelModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.tail = body.getChild("tail");
        this.plume = tail.getChild("plume");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -2.0F, -3.5F, 4.0F, 4.0F, 7.0F),
                PartPose.offset(0.0F, 19.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(24, 0).addBox(-2.0F, -3.0F, -4.0F, 4.0F, 4.0F, 4.0F)
                        // The short muzzle, its nose dark at the tip.
                        .texOffs(40, 0).addBox(-1.0F, -1.0F, -5.0F, 2.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -1.0F, -3.5F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(46, 0).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(-1.3F, -3.0F, -1.5F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(46, 0).mirror().addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(1.3F, -3.0F, -1.5F));
        // The tail: its root sweeping up and back from the rump, then the great plume standing up over the back.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 3.5F, 0.9F, 0.0F, 0.0F));
        tail.addOrReplaceChild("plume", CubeListBuilder.create().texOffs(16, 12).addBox(-2.0F, -6.0F, -1.5F, 4.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.5F, -0.4F, 0.0F, 0.0F));
        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(50, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F);
        CubeListBuilder mirroredFrontLeg = CubeListBuilder.create().texOffs(50, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F);
        CubeListBuilder hindLeg = CubeListBuilder.create().texOffs(54, 0).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 4.0F, 3.0F);
        CubeListBuilder mirroredHindLeg = CubeListBuilder.create().texOffs(54, 0).mirror().addBox(-1.0F, 0.0F, -1.5F, 2.0F, 4.0F, 3.0F);
        body.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-1.2F, 2.0F, -2.5F));
        body.addOrReplaceChild("left_front_leg", mirroredFrontLeg, PartPose.offset(1.2F, 2.0F, -2.5F));
        body.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-1.5F, 1.0F, 2.0F));
        body.addOrReplaceChild("left_hind_leg", mirroredHindLeg, PartPose.offset(1.5F, 1.0F, 2.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SquirrelEntity squirrel, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        float moving = Math.min(1.0F, limbSwingAmount * 1.4F);

        // A bounding run: the front feet together, then the hind, the back arching with each bound and the tail streaming out.
        float stride = limbSwing * 1.3F;
        float front = Mth.cos(stride) * 1.1F * moving;
        float hind = Mth.cos(stride + Mth.PI) * 1.1F * moving;
        rightFrontLeg.xRot = front;
        leftFrontLeg.xRot = front;
        rightHindLeg.xRot = hind;
        leftHindLeg.xRot = hind;
        body.xRot = Mth.sin(stride) * 0.12F * moving;
        tail.xRot -= 0.45F * moving;
        plume.xRot -= 0.35F * moving;
        // A tail is never quite still.
        plume.xRot += Mth.sin(ageInTicks * 0.17F) * 0.06F;
        plume.zRot = Mth.sin(ageInTicks * 0.11F) * 0.05F;

        SquirrelEntity.Action action = squirrel.getAction();
        float actionTicks = squirrel.getActionTicks() + Mth.frac(ageInTicks);
        if (squirrel.isClimbing()) {
            // Straight up the trunk, belly to the bark, the tail hanging out below.
            body.xRot = -Mth.HALF_PI;
            body.z -= 1.5F;
            body.y -= 1.0F;
            tail.xRot = -0.3F;
            plume.xRot = 0.5F;
            float climb = Mth.cos(ageInTicks * 1.2F) * 0.7F * (isClinging(squirrel) ? 0.0F : 1.0F);
            rightFrontLeg.xRot = -0.9F + climb;
            leftFrontLeg.xRot = -0.9F - climb;
            rightHindLeg.xRot = -0.9F - climb;
            leftHindLeg.xRot = -0.9F + climb;
            head.xRot = -0.2F;
            if (action == SquirrelEntity.Action.SCOLDING) {
                // Head craned round at whatever chased it up there, the tail jerking with each angry chirr.
                head.yRot = 1.1F + Mth.sin(ageInTicks * 0.09F) * 0.3F;
                head.xRot = -0.5F;
                plume.zRot = Mth.sin(ageInTicks * 1.6F) * 0.35F;
                tail.zRot = Mth.sin(ageInTicks * 1.6F + 0.8F) * 0.15F;
            }
        } else if (action == SquirrelEntity.Action.NIBBLING) {
            // Sat up on its haunches, the nut held to its mouth in both paws, turning it as it gnaws.
            body.xRot = -0.95F;
            body.y -= 1.2F;
            body.z += 1.0F;
            head.xRot = 0.75F + Mth.sin(actionTicks * 1.9F) * 0.06F;
            head.yRot *= 0.3F;
            rightFrontLeg.xRot = -0.9F + Mth.sin(actionTicks * 0.9F) * 0.1F;
            leftFrontLeg.xRot = -0.9F - Mth.sin(actionTicks * 0.9F) * 0.1F;
            rightFrontLeg.zRot = 0.25F;
            leftFrontLeg.zRot = -0.25F;
            rightHindLeg.xRot = 0.95F;
            leftHindLeg.xRot = 0.95F;
            tail.xRot = 1.6F;
            plume.xRot = -0.2F;
        } else if (action == SquirrelEntity.Action.DIGGING) {
            // Nose down, front paws scrabbling fast at the earth, the tail held up for balance.
            body.xRot = 0.25F;
            head.xRot = 0.65F;
            head.yRot = Mth.sin(actionTicks * 0.5F) * 0.15F;
            rightFrontLeg.xRot = -0.4F + Mth.sin(actionTicks * 2.6F) * 0.9F;
            leftFrontLeg.xRot = -0.4F + Mth.sin(actionTicks * 2.6F + Mth.PI) * 0.9F;
            tail.xRot = 1.1F;
        }

        if (young) {
            // A kit: a big head and a thin little tail still filling out.
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
            plume.xScale = 0.8F;
            plume.zScale = 0.8F;
        }
    }

    private static boolean isClinging(SquirrelEntity squirrel) {
        return squirrel.isNoGravity();
    }

    @Override
    public void translateToMouth(SquirrelEntity squirrel, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 0.6F / 16.0F, -4.8F / 16.0F);
    }
}
