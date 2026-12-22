package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crag.SnowLeopardEntity;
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
 * A snow leopard: smoky fur with open black rosettes, a broad face with pale green eyes, snowshoes of paws and a thick tail as long
 * as the rest of it, held in a curve behind it and wrapped round it when it sleeps.
 */
public class SnowLeopardModel extends HierarchicalModel<SnowLeopardEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("snow_leopard"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.62F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailMid;
    private final ModelPart tailEnd;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public SnowLeopardModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.tail = body.getChild("tail");
        this.tailMid = tail.getChild("tail_mid");
        this.tailEnd = tailMid.getChild("tail_end");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -5.0F, -10.0F, 9.0F, 10.0F, 21.0F)
                        .texOffs(60, 0).addBox(-5.0F, -5.6F, -12.0F, 10.0F, 11.0F, 9.0F)
                        .texOffs(60, 20).addBox(-5.0F, -5.4F, 4.0F, 10.0F, 10.0F, 8.0F),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(96, 32).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, 11.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition tailMid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create()
                        .texOffs(34, 38).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 10.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, 0.5F, 0.0F, 0.0F));
        tailMid.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(62, 38).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 10.0F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 31).addBox(-4.5F, -4.5F, -6.0F, 9.0F, 8.0F, 8.0F)
                        .texOffs(10, 47).addBox(-2.5F, -0.5F, -9.0F, 5.0F, 4.0F, 3.0F)
                        .texOffs(26, 52).addBox(-3.0F, -5.2F, -5.0F, 6.0F, 1.0F, 5.0F),
                PartPose.offset(0.0F, 5.5F, -11.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "cheek", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 47).addBox(left ? 0.0F : -1.0F, -2.0F, -2.5F, 1.0F, 5.0F, 4.0F),
                    PartPose.offset(4.4F * out, 0.0F, -1.0F));
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 52).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(3.4F * out, -4.2F, -0.6F, -0.1F, -0.25F * out, 0.35F * out));
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 52).addBox(left ? 0.0F : -4.0F, -1.0F, 0.0F, 4.0F, 3.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.4F * out, 1.2F, -8.2F, 0.0F, -0.45F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 16).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.08F))
                            .texOffs(104, 46).addBox(-2.5F, 9.0F, -3.6F, 5.0F, 3.0F, 6.0F, new CubeDeformation(0.12F)),
                    PartPose.offset(3.0F * out, 12.0F, -7.5F));
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 0).addBox(left ? -2.7F : -2.3F, -3.0F, -3.5F, 5.0F, 9.0F, 7.0F)
                            .texOffs(90, 46).addBox(left ? -1.4F : -1.6F, 5.0F, 0.0F, 3.0F, 8.0F, 4.0F)
                            .texOffs(104, 46).addBox(-2.5F, 10.0F, -2.6F, 5.0F, 3.0F, 6.0F, new CubeDeformation(0.12F)),
                    PartPose.offset(3.0F * out, 11.0F, 8.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SnowLeopardEntity leopard, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
        ModelPart[] legs = {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg};
        if (leopard.isAsleep()) {
            // Curled up on its chest, its head laid back along its side and its tail wrapped round to its nose.
            body.y += 10.0F;
            body.zScale = 0.85F;
            head.x -= 1.5F;
            head.y += 13.0F;
            head.z += 3.0F;
            head.xRot = 0.05F;
            head.yRot = -1.4F;
            tail.y += 5.6F;
            tail.xRot = 0.0F;
            tail.yRot = 1.35F;
            tailMid.xRot = 0.0F;
            tailMid.yRot = 1.65F;
            tailMid.zScale = 1.18F;
            tailEnd.xRot = 0.0F;
            rightHindLeg.visible = false;
            leftHindLeg.visible = false;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg}) {
                leg.y = 22.2F;
                leg.z += 1.5F;
                leg.xRot = -Mth.HALF_PI;
            }
            return;
        }
        for (ModelPart leg : legs) {
            leg.visible = true;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float sway = Mth.sin(ageInTicks * 0.07F);
        tail.yRot = sway * 0.12F;
        tailMid.yRot = sway * 0.2F;
        tailEnd.yRot = Mth.sin(ageInTicks * 0.07F - 0.8F) * 0.35F;
        if (leopard.isLeaping()) {
            // At full stretch, its tail streaming out behind it for balance.
            body.xRot = -0.22F;
            head.y -= 2.0F;
            tail.xRot = 0.1F;
            tailMid.xRot = 0.1F;
            tailEnd.xRot = 0.1F;
            rightFrontLeg.xRot = -1.35F;
            leftFrontLeg.xRot = -1.2F;
            rightHindLeg.xRot = 1.2F;
            leftHindLeg.xRot = 1.05F;
            return;
        }
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, limbSwingAmount, 0.7F, 1.0F);
        if (leopard.isStalking()) {
            // Creeping, belly to the snow, the end of its tail twitching.
            body.y += 4.4F;
            head.y += 6.5F;
            head.z -= 1.0F;
            tail.xRot = -0.2F;
            tailMid.xRot = 0.1F;
            tailEnd.yRot = Mth.sin(ageInTicks * 0.8F) * 0.5F;
            for (ModelPart leg : legs) {
                leg.xRot *= 0.4F;
                leg.yScale = 0.68F;
            }
            rightFrontLeg.y += 3.8F;
            leftFrontLeg.y += 3.8F;
            rightHindLeg.y += 4.2F;
            leftHindLeg.y += 4.2F;
            rightFrontLeg.xRot -= 0.3F;
            leftHindLeg.xRot += 0.2F;
        }
    }
}
