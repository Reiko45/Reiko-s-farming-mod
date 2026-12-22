package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.downunder.KiwiEntity;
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
 * A kiwi: a round, shaggy bird with no wings or tail, big feet, whiskers and a bill like a knitting needle, with its nostrils at the far
 * end of it. It hurries along bent forward, tapping; pushes its bill in up to its face after worms; and sits on its one enormous egg, or
 * sleeps the day away, with its legs folded under it. Texture 128x64.
 */
public class KiwiModel extends HierarchicalModel<KiwiEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("kiwi"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.42F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart bill;
    private final ModelPart rightLeg;
    private final ModelPart rightShin;
    private final ModelPart leftLeg;
    private final ModelPart leftShin;

    public KiwiModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.bill = head.getChild("bill");
        this.rightLeg = body.getChild("right_leg");
        this.rightShin = rightLeg.getChild("right_shin");
        this.leftLeg = body.getChild("left_leg");
        this.leftShin = leftLeg.getChild("left_shin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A pear of shaggy feathers, with no wings to be seen and no tail at all.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-4.5F, -3.2F, -3.7F, 9.0F, 7.0F, 9.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(0, 0).addBox(-4.0F, -5.0F, -3.85F, 8.0F, 10.0F, 9.0F, new CubeDeformation(-0.3F, -0.3F, -0.05F))
                        .texOffs(108, 0).addBox(-4.0F, -3.3F, -5.7F, 8.0F, 7.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.1F))
                        .texOffs(0, 19).addBox(-3.5F, -3.8F, 4.75F, 7.0F, 7.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, -0.15F))
                        .texOffs(66, 19).addBox(-3.0F, -5.6F, -2.1F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 15.35F, 0.0F, 0.2F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(70, 0).addBox(-2.5F, -3.8F, -2.6F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -4.0F, -0.02F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(18, 19).addBox(-2.0F, -2.6F, -3.2F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(70, 11).addBox(-1.5F, -3.15F, -2.5F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.05F, -0.3F))
                        .texOffs(84, 11).addBox(-1.5F, -1.7F, -4.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, -1.4F, 0.02F, 0.0F, 0.0F));
        // Its bill, a third as long as it is, with its nose at the very tip.
        PartDefinition bill = head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(90, 19).addBox(-1.0F, -0.95F, -4.3F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.35F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.2F, -4.0F, 0.22F, 0.0F, 0.0F));
        bill.addOrReplaceChild("bill_tip", CubeListBuilder.create()
                        .texOffs(104, 19).addBox(-0.5F, -0.47F, -4.7F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.05F, -0.05F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -3.8F, 0.14F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Whiskers like a cat, to feel its way about in the dark.
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 16).addBox(left ? 0.0F : -2.4F, -1.0F, 0.0F, 2.4F, 2.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(1.2F * out, -0.3F, -3.8F, 0.0F, -0.6F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Big strong legs.
            PartDefinition leg = body.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 0).addBox(-2.0F, -2.3F, -2.5F, 4.0F, 5.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(2.6F * out, 3.0F, 0.2F, -0.5F, 0.0F, 0.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 19).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.1F)),
                    PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, 0.44F, 0.0F, 0.0F));
            shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 11).addBox(-1.0F, -0.8F, -0.95F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.05F))
                            .texOffs(94, 11).addBox(-0.5F, -0.075F, -3.9F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.075F, -0.3F))
                            .texOffs(112, 11).addBox(left ? 0.775F : -1.775F, -0.08F, -2.85F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.025F, -0.05F, -0.0F))
                            .texOffs(120, 11).addBox(left ? -1.775F : 0.775F, -0.08F, -2.85F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.025F, -0.05F, -0.0F))
                            .texOffs(34, 16).addBox(-0.5F, 0.05F, -5.05F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.2F, -0.35F))
                            .texOffs(40, 16).addBox(left ? 0.775F : -1.775F, 0.06F, -4.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.21F, -0.4F))
                            .texOffs(46, 16).addBox(left ? -1.775F : 0.775F, 0.06F, -4.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.21F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 3.0F, -0.1F, -0.141F, -0.119F * out, 0.017F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Loose ends of feathers all round it.
            body.addOrReplaceChild(side + "tuft0", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 19).addBox(-0.5F, -0.4F, -1.5F, 1.0F, 5.0F, 3.0F),
                    PartPose.offsetAndRotation(1.47F * out, -3.0F, -3.76F, 0.0F, -1.221F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft1", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 19).addBox(-0.5F, -0.4F, -1.5F, 1.0F, 5.0F, 3.0F),
                    PartPose.offsetAndRotation(3.59F * out, -3.0F, -1.96F, 0.0F, -0.583F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft2", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 19).addBox(-0.5F, -0.4F, -1.5F, 1.0F, 5.0F, 3.0F),
                    PartPose.offsetAndRotation(4.29F * out, -3.0F, 0.85F, 0.0F, 0.054F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft3", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 19).addBox(-0.5F, -0.4F, -1.5F, 1.0F, 5.0F, 3.0F),
                    PartPose.offsetAndRotation(3.31F * out, -3.0F, 3.56F, 0.0F, 0.692F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft4", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 19).addBox(-0.5F, -0.4F, -1.5F, 1.0F, 5.0F, 3.0F),
                    PartPose.offsetAndRotation(1.03F * out, -3.0F, 5.11F, 0.0F, 1.329F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft5", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 19).addBox(-0.5F, -0.6F, -1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(2.58F * out, -0.4F, -4.15F, 0.0F, -1.041F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft6", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 19).addBox(-0.5F, -0.6F, -1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(4.4F * out, -0.4F, -2.19F, 0.0F, -0.531F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft7", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 19).addBox(-0.5F, -0.6F, -1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(5.1F * out, -0.4F, 0.49F, 0.0F, -0.021F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft8", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 19).addBox(-0.5F, -0.6F, -1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(4.5F * out, -0.4F, 3.19F, 0.0F, 0.489F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft9", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 19).addBox(-0.5F, -0.6F, -1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(2.76F * out, -0.4F, 5.23F, 0.0F, 0.999F * out, -0.16F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "tuft10", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 19).addBox(-0.5F, -0.6F, -1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.31F * out, -0.4F, 6.1F, 0.0F, 1.509F * out, -0.16F * out));
        }
        body.addOrReplaceChild("rump_tuft", CubeListBuilder.create()
                        .texOffs(36, 19).addBox(-2.5F, -0.7F, -0.95F, 5.0F, 6.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, 5.6F, 0.32F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(KiwiEntity kiwi, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.2F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float partialTick = ageInTicks - kiwi.tickCount;
        boolean asleep = kiwi.isAsleep();
        if (asleep || kiwi.isBrooding()) {
            // Down on its feet, and its feathers over them.
            body.y += 3.7F;
            body.xRot -= 0.15F;
            for (ModelPart leg : new ModelPart[] {rightLeg, leftLeg}) {
                leg.visible = false;
            }
            if (asleep) {
                neck.xRot += 0.5F;
                neck.y += 0.6F + Mth.sin(ageInTicks * 0.06F) * 0.1F;
                neck.z += 0.6F;
                head.xRot += 0.25F;
                head.yRot = -1.2F;
            } else {
                head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
            }
            return;
        }
        rightLeg.visible = true;
        leftLeg.visible = true;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
        float step = limbSwing * 1.5F;
        float amount = Math.min(1.0F, limbSwingAmount * 1.5F);
        rightLeg.xRot += Mth.cos(step) * 0.7F * amount;
        leftLeg.xRot += Mth.cos(step + Mth.PI) * 0.7F * amount;
        rightShin.xRot += Math.max(0.0F, Mth.sin(step)) * 0.8F * amount;
        leftShin.xRot += Math.max(0.0F, Mth.sin(step + Mth.PI)) * 0.8F * amount;
        body.zRot = Mth.sin(step) * 0.08F * amount;
        body.xRot += 0.12F * amount;
        rightLeg.xRot -= 0.12F * amount;
        leftLeg.xRot -= 0.12F * amount;

        // Its bill in the ground up to its whiskers, working about.
        float probe = kiwi.getProbe(partialTick);
        if (probe > 0.0F) {
            float push = Mth.sin(ageInTicks * 0.7F) * 0.1F;
            body.xRot += 0.42F * probe;
            rightLeg.xRot -= 0.42F * probe;
            leftLeg.xRot -= 0.42F * probe;
            neck.xRot += (0.6F + push) * probe;
            head.xRot += 0.2F * probe;
            bill.xRot += 0.2F * probe;
            head.zRot = Mth.sin(ageInTicks * 0.35F) * 0.12F * probe;
        }
    }
}
