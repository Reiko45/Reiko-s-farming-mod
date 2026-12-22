package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.downunder.DingoEntity;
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
 * A dingo: a lean, ginger dog with upright ears, white socks and a white tip to its bushy tail. It trots with its tail up, creeps low to
 * the ground after its dinner, sleeps with its chin between its paws, and points its nose at the sky to howl. Texture 128x64.
 */
public class DingoModel extends HierarchicalModel<DingoEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("dingo"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.6F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart jaw;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontPaw;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontPaw;
    private final ModelPart rightHindLeg;
    private final ModelPart rightHindShin;
    private final ModelPart rightHock;
    private final ModelPart rightHindPaw;
    private final ModelPart leftHindLeg;
    private final ModelPart leftHindShin;
    private final ModelPart leftHock;
    private final ModelPart leftHindPaw;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailTip;

    public DingoModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head_joint").getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.jaw = head.getChild("jaw");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.rightFrontPaw = rightFrontLeg.getChild("right_front_paw");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.leftFrontPaw = leftFrontLeg.getChild("left_front_paw");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.rightHindShin = rightHindLeg.getChild("right_hind_shin");
        this.rightHock = rightHindShin.getChild("right_hock");
        this.rightHindPaw = rightHock.getChild("right_hind_paw");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.leftHindShin = leftHindLeg.getChild("left_hind_shin");
        this.leftHock = leftHindShin.getChild("left_hock");
        this.leftHindPaw = leftHock.getChild("left_hind_paw");
        this.tail = body.getChild("tail");
        this.tailMiddle = tail.getChild("tail_middle");
        this.tailTip = tailMiddle.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A lean, deep-chested dog.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.2F, -7.9F, 8.0F, 9.0F, 9.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(76, 0).addBox(-3.5F, -3.8F, 0.1F, 7.0F, 7.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(72, 18).addBox(-3.5F, -3.9F, 4.75F, 7.0F, 7.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                        .texOffs(34, 0).addBox(-3.0F, -4.5F, -7.0F, 6.0F, 1.0F, 15.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 13.8F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(102, 0).addBox(-3.0F, -5.8F, -3.0F, 6.0F, 8.0F, 5.0F, new CubeDeformation(-0.25F, -0.15F, -0.15F))
                        .texOffs(46, 18).addBox(-3.5F, -2.7F, -3.2F, 7.0F, 5.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, 0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -6.4F, 0.62F, 0.0F, 0.0F));
        PartDefinition headJoint = neck.addOrReplaceChild("head_joint", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // A broad head with a fine muzzle.
        PartDefinition head = headJoint.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(20, 18).addBox(-3.5F, -3.4F, -5.0F, 7.0F, 6.0F, 6.0F)
                        .texOffs(104, 31).addBox(-3.0F, -3.9F, -4.2F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(12, 31).addBox(-2.0F, -0.95F, -10.3F, 4.0F, 3.0F, 6.0F, new CubeDeformation(-0.2F, -0.35F, -0.3F))
                        .texOffs(42, 41).addBox(-1.5F, -1.2F, -8.6F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F, -0.05F, 0.05F))
                        .texOffs(66, 41).addBox(-1.0F, -1.3F, -11.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.4F))
                        .texOffs(124, 0).addBox(-1.85F, 1.45F, -9.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F))
                        .texOffs(124, 2).addBox(0.85F, 1.45F, -9.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -5.6F, -1.6F, -0.5F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears that never flop.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 41).addBox(-1.5F, -2.4F, -0.95F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, -0.2F, -0.35F))
                            .texOffs(76, 13).addBox(-1.5F, -3.95F, -0.45F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.45F, -0.05F, 0.0F))
                            .texOffs(84, 13).addBox(-1.0F, -5.3F, -0.445F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.4F, -0.125F)),
                    PartPose.offsetAndRotation(2.3F * out, -3.3F, -1.4F, 0.0F, -0.2F * out, 0.12F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(32, 31).addBox(-1.5F, -0.45F, -5.4F, 3.0F, 2.0F, 6.0F, new CubeDeformation(0.1F, -0.35F, 0.1F))
                        .texOffs(0, 41).addBox(-1.0F, -0.55F, -5.2F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.2F, -0.1F)),
                PartPose.offset(0.0F, 1.5F, -4.2F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // White socks.
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 18).addBox(left ? -1.4F : -1.6F, -3.0F, -1.95F, 3.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, -0.05F))
                            .texOffs(0, 31).addBox(-1.5F, 1.9F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.3F)),
                    PartPose.offset(2.4F * out, 0.6F, -5.2F));
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 41).addBox(-1.5F, -0.8F, -2.65F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.15F, -0.2F, -0.35F))
                            .texOffs(124, 4).addBox(left ? 0.275F : -1.275F, 0.175F, -2.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 6).addBox(left ? -0.475F : -0.525F, 0.175F, -2.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(124, 8).addBox(left ? -1.225F : 0.225F, 0.175F, -2.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 8.6F, 0.1F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 18).addBox(left ? -1.9F : -2.1F, -2.6F, -3.0F, 4.0F, 7.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(2.2F * out, -0.6F, 6.2F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 31).addBox(-1.5F, -1.1F, -1.45F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.25F, -0.3F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 3.4F, 0.6F, 0.6F, 0.0F, 0.0F));
            PartDefinition hock = hindShin.addOrReplaceChild(side + "hock", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 31).addBox(-1.5F, -0.65F, -1.45F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.45F, -0.05F, -0.45F)),
                    PartPose.offsetAndRotation(0.0F, 3.0F, 0.3F, -0.48F, 0.0F, 0.0F));
            hock.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 41).addBox(-1.5F, -0.8F, -2.65F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.15F, -0.2F, -0.35F))
                            .texOffs(124, 10).addBox(left ? 0.275F : -1.275F, 0.175F, -2.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(90, 13).addBox(left ? -0.475F : -0.525F, 0.175F, -2.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F))
                            .texOffs(94, 13).addBox(left ? -1.225F : 0.225F, 0.175F, -2.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.225F, -0.225F, -0.2F)),
                    PartPose.offset(0.0F, 3.9F, 0.0F));
        }
        // A bushy tail with a white tip.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(50, 31).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 8.2F, -0.72F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(94, 18).addBox(-2.0F, -2.0F, -0.7F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.2F, 0.2F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(90, 31).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.15F, -0.15F, 0.0F))
                        .texOffs(74, 41).addBox(-1.0F, -1.0F, 3.45F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.6F, 0.2F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(DingoEntity dingo, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        if (dingo.isAsleep()) {
            // Down on its belly, its chin between its paws and its tail round its side.
            body.y += 5.8F;
            body.yScale = 1.0F + Mth.sin(ageInTicks * 0.06F) * 0.015F;
            neck.xRot += 0.75F;
            neck.y += 1.4F;
            head.xRot -= 0.55F;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg}) {
                leg.y += 1.6F;
                leg.xRot = -1.45F;
            }
            rightFrontPaw.xRot = 1.2F;
            leftFrontPaw.xRot = 1.2F;
            for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg}) {
                leg.y += 2.0F;
                leg.xRot = -1.2F;
            }
            rightHindShin.xRot += 1.4F;
            leftHindShin.xRot += 1.4F;
            rightHock.xRot -= 1.6F;
            leftHock.xRot -= 1.6F;
            rightHindPaw.xRot = 0.8F;
            leftHindPaw.xRot = 0.8F;
            tail.xRot += 0.5F;
            tail.yRot = 1.0F;
            tailMiddle.yRot = 0.6F;
            tailTip.yRot = 0.6F;
            return;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.35F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.8F;
        float amount = Math.min(1.0F, limbSwingAmount * 1.1F);
        float stride = limbSwing * 0.95F;
        rightHindLeg.xRot += Mth.cos(stride) * 0.9F * amount;
        leftHindLeg.xRot += Mth.cos(stride + Mth.PI) * 0.9F * amount;
        rightFrontLeg.xRot += Mth.cos(stride + Mth.PI) * 0.9F * amount;
        leftFrontLeg.xRot += Mth.cos(stride) * 0.9F * amount;
        rightHock.xRot += Math.max(0.0F, Mth.sin(stride)) * 0.5F * amount;
        leftHock.xRot += Math.max(0.0F, Mth.sin(stride + Mth.PI)) * 0.5F * amount;
        tail.xRot += 0.4F * amount;
        // One it knows gets a wag.
        tail.yRot = dingo.isTrusting() ? Mth.sin(ageInTicks * 0.35F) * 0.3F : Mth.sin(ageInTicks * 0.06F) * 0.08F;

        if (dingo.isStalking()) {
            body.y += 3.0F;
            neck.xRot += 0.75F;
            head.xRot -= 0.7F;
            rightEar.xRot -= 0.6F;
            leftEar.xRot -= 0.6F;
            crouch(rightFrontLeg, rightFrontPaw);
            crouch(leftFrontLeg, leftFrontPaw);
            rightHindLeg.xRot -= 0.75F;
            leftHindLeg.xRot -= 0.75F;
            rightHindShin.xRot += 0.95F;
            leftHindShin.xRot += 0.95F;
            rightHock.xRot -= 0.4F;
            leftHock.xRot -= 0.4F;
            rightHindPaw.xRot += 0.2F;
            leftHindPaw.xRot += 0.2F;
        }
        float howl = dingo.getHowl(ageInTicks - dingo.tickCount);
        if (howl > 0.0F) {
            // Nose to the sky.
            neck.xRot -= 0.35F * howl;
            head.xRot = Mth.lerp(howl, head.xRot, -1.25F + Mth.sin(ageInTicks * 1.3F) * 0.03F);
            head.yRot *= 1.0F - howl;
            jaw.xRot = 0.3F * howl;
            rightEar.xRot -= 0.6F * howl;
            leftEar.xRot -= 0.6F * howl;
        }
    }

    /** Down on its elbows, its front feet out ahead of it. */
    private static void crouch(ModelPart leg, ModelPart paw) {
        leg.y -= 0.6F;
        leg.xRot = leg.xRot * 0.5F - 0.55F;
        paw.xRot = 0.55F;
    }
}
