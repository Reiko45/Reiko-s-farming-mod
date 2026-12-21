package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.AlligatorEntity;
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
 * An alligator: a long, low, armoured body with a ridge of scutes down its back, four short legs sprawled out at its sides, a
 * broad flat head with its eyes on bumps on top and a long rounded snout, a lower jaw hinged under it, and a long tail in three
 * pieces, thick at the root and flattened to a crest at the tip.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It walks with its legs going in diagonal pairs and its body
 * and tail swinging side to side; in the water it folds its legs back along its sides and sweeps itself along with its tail;
 * basking it lies flat with its legs out and its jaws wide open; and it snaps its jaws as it bites. A hatchling is the same
 * model drawn small, with a bigger head. Texture 128x64.
 */
public class AlligatorModel extends HierarchicalModel<AlligatorEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("alligator"), "main");

    /** How far its legs splay out from its sides. */
    private static final float SPRAWL = 0.55F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailTip;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public AlligatorModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.tail = body.getChild("tail");
        this.tailMiddle = tail.getChild("middle");
        this.tailTip = tailMiddle.getChild("tip");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -2.5F, -8.0F, 9.0F, 5.0F, 16.0F)
                        // The double row of scutes down its back.
                        .texOffs(0, 22).addBox(-3.0F, -3.5F, -7.0F, 6.0F, 1.0F, 14.0F),
                PartPose.offset(0.0F, 18.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        // The skull, and the eyes up on top of it.
                        .texOffs(52, 0).addBox(-3.5F, -2.5F, -4.0F, 7.0F, 4.0F, 4.0F)
                        .texOffs(104, 0).addBox(-3.0F, -3.5F, -3.0F, 2.0F, 1.0F, 2.0F)
                        .texOffs(104, 0).mirror().addBox(1.0F, -3.5F, -3.0F, 2.0F, 1.0F, 2.0F).mirror(false)
                        // The long, broad, rounded snout.
                        .texOffs(76, 0).addBox(-2.5F, -0.5F, -12.0F, 5.0F, 2.0F, 8.0F),
                PartPose.offset(0.0F, -0.5F, -8.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(52, 10).addBox(-2.5F, 0.0F, -10.0F, 5.0F, 1.0F, 10.0F),
                PartPose.offset(0.0F, 1.5F, -2.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-3.0F, -2.0F, 0.0F, 6.0F, 4.0F, 8.0F),
                PartPose.offset(0.0F, -0.5F, 7.5F));
        PartDefinition middle = tail.addOrReplaceChild("middle", CubeListBuilder.create()
                        .texOffs(30, 38).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 0.5F, 7.5F));
        middle.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(56, 38).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 8.0F)
                        // The crest it swims with, standing up along the top of the tip.
                        .texOffs(78, 38).addBox(-0.5F, -2.0F, 0.0F, 1.0F, 1.0F, 8.0F),
                PartPose.offset(0.0F, 0.5F, 7.5F));
        addLeg(body, "right_front_leg", -4.0F, -5.0F, false);
        addLeg(body, "left_front_leg", 4.0F, -5.0F, true);
        addLeg(body, "right_hind_leg", -4.0F, 5.5F, false);
        addLeg(body, "left_hind_leg", 4.0F, 5.5F, true);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A short leg hung from the side of the body at {@code x, z}, splayed out sideways ({@link #SPRAWL}). */
    private static void addLeg(PartDefinition body, String name, float x, float z, boolean left) {
        body.addOrReplaceChild(name, CubeListBuilder.create().mirror(left)
                        .texOffs(84, 10).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(x, 0.5F, z, 0.0F, 0.0F, left ? -SPRAWL : SPRAWL));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(AlligatorEntity gator, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.3F;

        float step = limbSwing * 0.9F;
        float swing = Math.min(1.0F, limbSwingAmount * 1.5F);
        // The tail always sways a little, slower when it lies still.
        float sway = Mth.sin(ageInTicks * 0.05F) * 0.05F;
        if (gator.isInWater()) {
            // Swimming: legs folded back along its sides, the tail sweeping it along.
            float sweep = Mth.sin(ageInTicks * 0.3F) * (0.15F + swing * 0.25F);
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.xRot = 1.3F;
                leg.zRot *= 0.3F;
            }
            tail.yRot = sweep;
            tailMiddle.yRot = sweep * 1.4F;
            tailTip.yRot = sweep * 1.8F;
            body.yRot = -sweep * 0.2F;
        } else {
            // Walking: diagonal pairs of legs, the body and tail swinging side to side with each stride.
            rightFrontLeg.xRot = Mth.cos(step) * 0.8F * swing;
            leftHindLeg.xRot = Mth.cos(step) * 0.8F * swing;
            leftFrontLeg.xRot = Mth.cos(step + Mth.PI) * 0.8F * swing;
            rightHindLeg.xRot = Mth.cos(step + Mth.PI) * 0.8F * swing;
            float wiggle = Mth.sin(step) * 0.12F * swing;
            body.yRot = wiggle;
            tail.yRot = -wiggle * 1.5F + sway;
            tailMiddle.yRot = -wiggle + sway;
            tailTip.yRot = -wiggle * 0.5F + sway;
        }

        if (gator.isBasking()) {
            // Lying flat out on the bank, legs splayed and jaws wide open to cool off.
            body.y += 2.5F;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.zRot *= 2.2F;
            }
            rightFrontLeg.yRot = 0.4F;
            leftFrontLeg.yRot = -0.4F;
            rightHindLeg.yRot = -0.4F;
            leftHindLeg.yRot = 0.4F;
            jaw.xRot = 0.55F;
            head.xRot = -0.1F;
        }

        // A bite: the jaws gape and slam shut.
        if (attackTime > 0.0F) {
            jaw.xRot = Mth.sin(attackTime * Mth.PI) * 0.9F;
            head.xRot -= Mth.sin(attackTime * Mth.PI) * 0.2F;
        }

        // A hatchling: a big head on a little body.
        if (young) {
            head.xScale = 1.5F;
            head.yScale = 1.5F;
            head.zScale = 1.3F;
        }
    }
}
