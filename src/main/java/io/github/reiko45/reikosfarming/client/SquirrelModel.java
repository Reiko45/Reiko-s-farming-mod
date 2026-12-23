package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.squirrel.SquirrelEntity;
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
 * A squirrel: a slim body on springy haunches, a round head with a short muzzle and tufted ears, and a great bushy tail that
 * curls up in an S over its back. It bounds along with its front and hind feet together, sits up on its haunches to nibble a
 * nut held in its paws, scrabbles at the ground to dig, runs straight up a trunk, and clings there flicking its tail and
 * scolding. Texture 128x64, drawn twice as fine as usual.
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
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(45, 9).addBox(-1.75F, -1.85F, -3.8F, 3.5F, 3.5F, 3.0F, new CubeDeformation(-0.15F, -0.05F, -0.2F))
                        .texOffs(47, 0).addBox(-2.0F, -2.15F, -1.7F, 4.0F, 4.0F, 3.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F))
                        .texOffs(32, 0).addBox(-2.25F, -2.4F, 0.35F, 4.5F, 4.5F, 3.0F, new CubeDeformation(-0.15F, -0.1F, -0.05F))
                        .texOffs(35, 22).addBox(-1.5F, -1.7F, 2.9F, 3.0F, 3.0F, 1.0F)
                        .texOffs(0, 22).addBox(-1.5F, -2.85F, -0.65F, 3.0F, 1.0F, 3.5F, new CubeDeformation(-0.1F, -0.15F, -0.05F)),
                PartPose.offset(0.0F, 19.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(4, 0).addBox(-2.0F, -2.95F, -3.7F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, -0.15F, 0.0F))
                        .texOffs(23, 22).addBox(-1.5F, -3.4F, -3.1F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.1F))
                        .texOffs(43, 16).addBox(-2.25F, -1.15F, -2.75F, 4.5F, 2.0F, 2.5F, new CubeDeformation(-0.1F, -0.05F, -0.15F))
                        .texOffs(17, 27).addBox(-1.25F, -1.2F, -4.85F, 2.5F, 2.0F, 1.5F, new CubeDeformation(-0.2F, -0.1F, -0.05F))
                        .texOffs(36, 27).addBox(-0.5F, -1.4F, -5.3F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.15F, -0.2F))
                        .texOffs(47, 7).addBox(-0.5F, 0.6F, -4.675F, 1.0F, 0.5F, 0.5F, new CubeDeformation(-0.1F, 0.0F, -0.075F)),
                PartPose.offset(0.0F, -1.0F, -3.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 13).addBox(-0.75F, -1.7F, -0.5F, 1.5F, 2.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.15F))
                            .texOffs(40, 27).addBox(-0.5F, -2.45F, -0.225F, 1.0F, 1.0F, 0.5F, new CubeDeformation(-0.1F, -0.05F, -0.075F))
                            .texOffs(43, 27).addBox(left ? -0.255F : -0.245F, -3.05F, -0.225F, 0.5F, 1.0F, 0.5F, new CubeDeformation(-0.025F, -0.15F, -0.125F)),
                    PartPose.offsetAndRotation(1.3F * out, -2.8F, -1.5F, 0.05F, -0.2F * out, 0.12F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(43, 22).addBox(-1.0F, -1.1F, -0.6F, 2.0F, 2.0F, 2.0F)
                        .texOffs(0, 16).addBox(-1.5F, -1.6F, 0.8F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                        .texOffs(0, 27).addBox(-2.4F, 0.0F, 0.6F, 4.8F, 0.0F, 3.4F, FLAT_FACE),
                PartPose.offsetAndRotation(0.0F, -1.0F, 3.5F, 0.9F, 0.0F, 0.0F));
        PartDefinition plume = tail.addOrReplaceChild("plume", CubeListBuilder.create()
                        .texOffs(12, 16).addBox(-1.5F, -2.5F, -1.55F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, -0.05F))
                        .texOffs(16, 9).addBox(-2.0F, -4.4F, -1.9F, 4.0F, 3.0F, 3.5F)
                        .texOffs(31, 9).addBox(-1.75F, -6.6F, -1.65F, 3.5F, 3.0F, 3.5F, new CubeDeformation(0.0F, -0.2F, -0.15F))
                        .texOffs(0, 9).addBox(-3.2F, -6.6F, -0.7F, 1.6F, 6.8F, 0.0F, ONE_FACE)
                        .texOffs(4, 9).addBox(-3.2F, -6.6F, 0.7F, 1.6F, 6.8F, 0.0F, ONE_FACE)
                        .texOffs(8, 9).addBox(1.6F, -6.6F, -0.7F, 1.6F, 6.8F, 0.0F, ONE_FACE)
                        .texOffs(12, 9).addBox(1.6F, -6.6F, 0.7F, 1.6F, 6.8F, 0.0F, ONE_FACE)
                        .texOffs(0, 0).addBox(0.0F, -6.6F, 1.3F, 0.0F, 7.0F, 1.6F, SIDE_FACE)
                        .texOffs(61, 0).addBox(0.0F, -6.0F, -3.0F, 0.0F, 5.4F, 1.4F, SIDE_FACE),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.5F, -0.4F, 0.0F, 0.0F));
        plume.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-1.5F, -2.6F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(51, 22).addBox(-1.25F, -3.75F, -0.95F, 2.5F, 1.5F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.05F))
                        .texOffs(58, 9).addBox(-2.5F, -3.6F, 0.0F, 1.3F, 3.6F, 0.0F, ONE_FACE)
                        .texOffs(61, 9).addBox(1.2F, -3.6F, 0.0F, 1.3F, 3.6F, 0.0F, ONE_FACE)
                        .texOffs(31, 27).addBox(-1.2F, -4.9F, 0.1F, 2.4F, 1.6F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, -5.8F, 0.3F, -0.6F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 16).addBox(left ? -0.7F : -0.8F, -1.9F, -1.0F, 1.5F, 3.0F, 2.0F, new CubeDeformation(-0.05F, -0.1F, -0.2F))
                            .texOffs(60, 22).addBox(-0.5F, 0.6F, -0.5F, 1.0F, 2.0F, 1.0F)
                            .texOffs(25, 27).addBox(-0.75F, 2.5F, -1.0F, 1.5F, 0.5F, 1.5F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                            .texOffs(50, 7).addBox(left ? 0.125F : -0.625F, 2.6F, -1.325F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, -0.025F))
                            .texOffs(52, 7).addBox(-0.25F, 2.6F, -1.325F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, -0.025F))
                            .texOffs(54, 7).addBox(left ? -0.625F : 0.125F, 2.6F, -1.325F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, -0.025F)),
                    PartPose.offset(1.2F * out, 2.0F, -2.5F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 0).addBox(left ? -0.95F : -1.05F, -1.9F, -2.2F, 2.0F, 4.0F, 4.0F, new CubeDeformation(-0.05F, -0.1F, -0.2F))
                            .texOffs(57, 16).addBox(-0.75F, 1.4F, -1.0F, 1.5F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.1F))
                            .texOffs(13, 22).addBox(-0.75F, 3.2F, -2.35F, 1.5F, 1.0F, 3.5F, new CubeDeformation(-0.05F, -0.2F, -0.05F))
                            .texOffs(56, 7).addBox(left ? 0.275F : -0.775F, 3.6F, -2.65F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(58, 7).addBox(left ? -0.075F : -0.425F, 3.6F, -2.65F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(60, 7).addBox(left ? -0.425F : -0.075F, 3.6F, -2.65F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F))
                            .texOffs(62, 7).addBox(left ? -0.775F : 0.275F, 3.6F, -2.65F, 0.5F, 0.5F, 0.5F, new CubeDeformation(-0.125F, -0.1F, 0.0F)),
                    PartPose.offset(1.5F * out, 1.0F, 2.0F));
        }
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
