package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.predator.BobcatEntity;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * A bobcat: a spotted, short-backed cat, higher behind than in front, with black-backed, tufted ears, a barred ruff sweeping
 * back from each cheek, a white bib and the bobbed tail it's named for. It creeps belly to the ground when it stalks, stretches
 * right out as it clears a fence, and sleeps with its chin on its paws. Built nearly twice as fine as its size in the world, for
 * the detail in its coat: its renderer draws it at {@value #SCALE}. Texture 128x64.
 */
public class BobcatModel extends HierarchicalModel<BobcatEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("bobcat"), "main");
    /** How big it's drawn. */
    public static final float SCALE = 0.55F;
    /** A sheet of fur is drawn once and seen from both sides: its front and back drawn in one place would flicker into each other. */
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public BobcatModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = body.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // The trunk, its haunches, its shoulders, its white bib and its neck.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -5.0F, -10.0F, 10.0F, 9.0F, 20.0F)
                        .texOffs(0, 29).addBox(-5.5F, -5.8F, 2.8F, 11.0F, 10.0F, 8.0F)
                        .texOffs(38, 29).addBox(-5.5F, -5.3F, -10.4F, 11.0F, 9.0F, 6.0F)
                        .texOffs(38, 44).addBox(-3.5F, -0.8F, -12.0F, 7.0F, 5.0F, 2.0F)
                        .texOffs(96, 0).addBox(-4.0F, -6.0F, -13.0F, 8.0F, 7.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(106, 36).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 10.2F, 0.35F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(60, 0).addBox(-5.0F, -5.0F, -6.5F, 10.0F, 8.0F, 8.0F)
                        .texOffs(60, 16).addBox(-3.0F, 0.0F, -9.0F, 6.0F, 4.0F, 3.0F)
                        .texOffs(0, 48).addBox(-5.9F, -3.5F, -3.6F, 1.0F, 8.0F, 4.0F)
                        .mirror().addBox(4.9F, -3.5F, -3.6F, 1.0F, 8.0F, 4.0F),
                PartPose.offset(0.0F, 4.5F, -10.5F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // An ear in two steps, with its tuft of black hair.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 16).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 2.0F, 1.0F)
                            .texOffs(78, 20).addBox(-1.5F, -4.0F, -0.5F, 3.0F, 2.0F, 1.0F)
                            .texOffs(86, 20).addBox(-0.5F, -5.8F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(3.2F * out, -4.6F, -1.6F, -0.08F, -0.3F * out, 0.28F * out));
            // The ruff: two sheets of long fur, one behind the other, swept back from the cheek to a point below the jaw.
            head.addOrReplaceChild(side + "ruff", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 12).addBox(left ? -1.0F : -4.0F, 0.0F, 0.0F, 5.0F, 9.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(4.6F * out, -3.6F, -4.2F, 0.0F, -0.6F * out, -0.12F * out));
            head.addOrReplaceChild(side + "back_ruff", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 12).addBox(left ? -1.0F : -5.0F, 0.0F, 0.0F, 6.0F, 10.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(4.4F * out, -4.2F, -1.8F, 0.0F, -1.15F * out, -0.1F * out));
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 23).addBox(left ? 0.0F : -4.0F, -1.0F, 0.0F, 4.0F, 3.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(2.9F * out, 1.2F, -8.2F, 0.0F, -0.45F * out, 0.0F));
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 29).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 13.0F, 3.0F)
                            .texOffs(84, 29).addBox(-2.0F, 12.0F, -3.2F, 4.0F, 2.0F, 5.0F),
                    PartPose.offset(3.2F * out, 10.0F, -7.0F));
            // The hind legs are longer, with a heavy thigh, which is what makes a bobcat stand high behind.
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 36).addBox(-2.0F, -2.0F, -3.5F, 4.0F, 9.0F, 7.0F)
                            .texOffs(72, 45).addBox(-1.5F, 6.5F, 0.2F, 3.0F, 9.0F, 3.0F)
                            .texOffs(84, 29).addBox(-2.0F, 15.0F, -1.9F, 4.0F, 2.0F, 5.0F),
                    PartPose.offset(3.6F * out, 7.0F, 6.5F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BobcatEntity bobcat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
        ModelPart[] legs = {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg};
        if (bobcat.isAsleep()) {
            // Down on its chest, its hind legs tucked under and its chin on its paws.
            body.y += 12.0F;
            body.xRot = 0.0F;
            head.y += 13.1F;
            head.z -= 0.5F;
            head.xRot = 0.05F;
            head.yRot = -0.35F;
            rightHindLeg.visible = false;
            leftHindLeg.visible = false;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg}) {
                leg.visible = true;
                leg.y = 22.4F;
                leg.xRot = -Mth.HALF_PI;
            }
            return;
        }
        for (ModelPart leg : legs) {
            leg.visible = true;
        }

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        tail.xRot += Mth.sin(ageInTicks * 0.12F) * 0.08F;
        if (bobcat.isLeaping()) {
            // At full stretch over the rails.
            body.xRot = -0.3F;
            head.y -= 2.5F;
            rightFrontLeg.xRot = -1.3F;
            leftFrontLeg.xRot = -1.2F;
            rightHindLeg.xRot = 1.2F;
            leftHindLeg.xRot = 1.1F;
            return;
        }
        float amount = Math.min(1.0F, limbSwingAmount);
        float stride = limbSwing * 0.9F;
        rightHindLeg.xRot = Mth.cos(stride) * 1.1F * amount;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * 1.1F * amount;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 1.1F * amount;
        leftFrontLeg.xRot = Mth.cos(stride) * 1.1F * amount;

        if (bobcat.isStalking()) {
            // Creeping, belly to the ground, the stub of its tail twitching.
            body.y += 5.2F;
            head.y += 8.0F;
            head.z -= 1.3F;
            rightEar.xRot -= 0.3F;
            leftEar.xRot -= 0.3F;
            // Its legs folded under it, taking short steps.
            for (ModelPart leg : legs) {
                leg.xRot *= 0.4F;
                leg.yScale = 0.8F;
            }
            rightFrontLeg.y += 2.8F;
            leftFrontLeg.y += 2.8F;
            rightHindLeg.y += 3.4F;
            leftHindLeg.y += 3.4F;
            rightFrontLeg.xRot -= 0.3F;
            leftFrontLeg.xRot += 0.1F;
            rightHindLeg.xRot += 0.1F;
            leftHindLeg.xRot += 0.25F;
            tail.yRot = Mth.sin(ageInTicks * 0.9F) * 0.4F;
        }
    }
}
