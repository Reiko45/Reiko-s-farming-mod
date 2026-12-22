package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.downunder.CassowaryEntity;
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
 * A cassowary: a great heap of black plumes on two strong scaly legs, with a bare blue neck, red down the back of it, a helmet on its
 * head and a dagger on the inside toe of each foot. It walks like something out of an older world, puts its head down and booms before
 * it charges, and kicks with both feet. Its chick is another model. Texture 128x128.
 */
public class CassowaryModel extends HierarchicalModel<CassowaryEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("cassowary"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.62F;
    /** How many loose plumes hang down each side of it. */
    private static final int PLUMES = 8;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart neckTop;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightWattle;
    private final ModelPart leftWattle;
    private final ModelPart oneWattle;
    private final ModelPart rightLeg;
    private final ModelPart rightShank;
    private final ModelPart rightShin;
    private final ModelPart rightFoot;
    private final ModelPart leftLeg;
    private final ModelPart leftShank;
    private final ModelPart leftShin;
    private final ModelPart leftFoot;
    private final ModelPart[] rightPlumes = new ModelPart[PLUMES];
    private final ModelPart[] leftPlumes = new ModelPart[PLUMES];

    public CassowaryModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.neckTop = neck.getChild("neck_top");
        this.head = neckTop.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightWattle = neckTop.getChild("right_wattle");
        this.leftWattle = neckTop.getChild("left_wattle");
        this.oneWattle = neckTop.getChild("one_wattle");
        this.rightLeg = body.getChild("right_leg");
        this.rightShank = rightLeg.getChild("right_shank");
        this.rightShin = rightShank.getChild("right_shin");
        this.rightFoot = rightShin.getChild("right_foot");
        this.leftLeg = body.getChild("left_leg");
        this.leftShank = leftLeg.getChild("left_shank");
        this.leftShin = leftShank.getChild("left_shin");
        this.leftFoot = leftShin.getChild("left_foot");
        for (int i = 0; i < PLUMES; i++) {
            rightPlumes[i] = body.getChild("right_plume" + i);
            leftPlumes[i] = body.getChild("left_plume" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A heap of black plumes, more like hair than feathers.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-6.0F, -4.8F, -7.4F, 12.0F, 10.0F, 15.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(0, 0).addBox(-5.0F, -6.5F, -5.6F, 10.0F, 13.0F, 13.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(32, 41).addBox(-5.0F, -3.8F, -9.4F, 10.0F, 8.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F))
                        .texOffs(72, 26).addBox(-4.5F, -4.8F, 7.1F, 9.0F, 9.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F))
                        .texOffs(0, 41).addBox(-3.5F, -7.3F, -3.0F, 7.0F, 2.0F, 9.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                PartPose.offset(0.0F, 4.6F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(24, 26).addBox(-3.0F, -4.3F, -2.8F, 6.0F, 7.0F, 6.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -7.0F, 0.3F, 0.0F, 0.0F));
        // A bare neck in blue and red.
        PartDefinition neckTop = neck.addOrReplaceChild("neck_top", CubeListBuilder.create()
                        .texOffs(100, 0).addBox(-2.0F, -11.8F, -1.95F, 4.0F, 13.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F))
                        .texOffs(0, 52).addBox(-2.5F, -3.4F, -2.45F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, -0.2F, -0.36F, 0.0F, 0.0F));
        PartDefinition head = neckTop.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(58, 41).addBox(-2.5F, -3.8F, -3.8F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.4F))
                        .texOffs(14, 61).addBox(-1.5F, -2.05F, -6.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F, -0.35F, 0.0F))
                        .texOffs(100, 52).addBox(-1.0F, -2.275F, -8.8F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.05F, -0.325F, -0.4F))
                        .texOffs(48, 61).addBox(-1.0F, -2.0F, -9.7F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F)),
                PartPose.offsetAndRotation(0.0F, -11.2F, -0.6F, 0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 61).addBox(-1.5F, -0.1F, -3.6F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.25F, -0.1F, -0.2F))
                        .texOffs(116, 48).addBox(-1.0F, -0.13F, -5.8F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F, -0.1F, -0.15F)),
                PartPose.offset(0.0F, -0.4F, -2.6F));
        // The helmet on its head.
        head.addOrReplaceChild("casque", CubeListBuilder.create()
                        .texOffs(20, 52).addBox(-1.5F, -2.4F, -3.2F, 3.0F, 3.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(38, 52).addBox(-1.5F, -5.4F, -2.0F, 3.0F, 4.0F, 5.0F, new CubeDeformation(-0.45F, -0.4F, -0.1F))
                        .texOffs(116, 41).addBox(-1.0F, -7.3F, -1.0F, 2.0F, 3.0F, 4.0F, new CubeDeformation(-0.25F, -0.4F, -0.3F))
                        .texOffs(116, 14).addBox(-0.5F, -7.7F, 0.15F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, -0.4F, -0.2F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // A southern cassowary's two wattles.
            neckTop.addOrReplaceChild(side + "wattle", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 26).addBox(-1.0F, -0.6F, -1.05F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.45F, -0.2F, -0.45F))
                            .texOffs(56, 61).addBox(left ? -0.95F : -1.05F, 2.35F, -1.075F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.25F, -0.325F)),
                    PartPose.offsetAndRotation(0.8F * out, -6.2F, -1.7F, -0.12F, 0.0F, -0.08F * out));
        }
        // A northern one's only one.
        neckTop.addOrReplaceChild("one_wattle", CubeListBuilder.create()
                        .texOffs(120, 32).addBox(-1.0F, -0.5F, -1.05F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.25F, -0.1F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, -6.4F, -1.7F, -0.12F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Loose plumes hanging over its sides and its tail.
            body.addOrReplaceChild(side + "plume0", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 41).addBox(-1.0F, -0.4F, -2.0F, 2.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.35F)),
                    PartPose.offsetAndRotation(6.0F * out, -1.6F, -5.2F, 0.12F, 0.0F, -0.14F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "plume1", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 26).addBox(-1.0F, -0.7F, -2.0F, 2.0F, 9.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.35F)),
                    PartPose.offsetAndRotation(6.0F * out, -2.4F, -2.2F, 0.12F, 0.0F, -0.14F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "plume2", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 0).addBox(-1.0F, -0.8F, -2.0F, 2.0F, 10.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, -0.35F)),
                    PartPose.offsetAndRotation(6.0F * out, -2.8F, 0.8F, 0.12F, 0.0F, -0.14F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "plume3", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 26).addBox(-1.0F, -0.4F, -2.0F, 2.0F, 9.0F, 4.0F, new CubeDeformation(-0.2F, 0.1F, -0.25F)),
                    PartPose.offsetAndRotation(6.0F * out, -2.6F, 3.8F, 0.12F, 0.0F, -0.14F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "plume4", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 26).addBox(-1.0F, -0.4F, -2.0F, 2.0F, 8.0F, 4.0F, new CubeDeformation(-0.25F, 0.05F, -0.3F)),
                    PartPose.offsetAndRotation(6.0F * out, -1.8F, 6.6F, 0.12F, 0.0F, -0.14F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "plume5", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 41).addBox(-2.0F, -0.6F, -1.0F, 4.0F, 9.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(4.6F * out, -1.2F, 9.4F, 0.42F, -0.2F * out, -0.05F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "plume6", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 26).addBox(-2.0F, -0.7F, -1.0F, 4.0F, 10.0F, 2.0F, new CubeDeformation(-0.3F)),
                    PartPose.offsetAndRotation(1.7F * out, -1.8F, 10.6F, 0.46F, -0.05F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "plume7", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 17).addBox(-3.0F, -0.4F, -1.0F, 6.0F, 6.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.35F)),
                    PartPose.offsetAndRotation(3.2F * out, -3.4F, 8.6F, 0.7F, -0.1F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its legs, scaled and strong, and on each foot the claw that all the stories are about.
            PartDefinition leg = body.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 26).addBox(-2.5F, -3.7F, -3.4F, 5.0F, 8.0F, 7.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                            .texOffs(70, 52).addBox(-2.0F, 3.2F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.1F)),
                    PartPose.offsetAndRotation(3.3F * out, 4.2F, 1.2F, -0.3F, 0.0F, 0.0F));
            PartDefinition shank = leg.addOrReplaceChild(side + "shank", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 17).addBox(-1.5F, -0.9F, -1.45F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 5.0F, 0.2F, 0.62F, 0.0F, 0.0F));
            PartDefinition shin = shank.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 41).addBox(-1.5F, -0.7F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 3.2F, 0.2F, -0.62F, 0.0F, 0.0F));
            shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 61).addBox(-1.5F, -0.9F, -1.4F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F))
                            .texOffs(54, 52).addBox(left ? -1.075F : -0.925F, -0.4F, -5.6F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.325F, -0.4F, -0.2F))
                            .texOffs(86, 52).addBox(left ? -2.6F : 0.6F, -0.405F, -4.5F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.425F, -0.3F))
                            .texOffs(122, 14).addBox(left ? -0.575F : -0.425F, 0.225F, -6.9F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.075F, -0.075F, -0.2F))
                            .texOffs(64, 61).addBox(left ? -2.1F : 1.1F, 0.2F, -5.6F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                            .texOffs(112, 52).addBox(left ? 0.475F : -2.475F, -0.395F, -3.8F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.375F, -0.425F, 0.0F))
                            .texOffs(38, 61).addBox(left ? 1.0F : -2.0F, 0.1F, -7.6F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F, 0.0F, 0.0F))
                            .texOffs(70, 61).addBox(left ? 1.0F : -2.0F, 0.175F, -9.3F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.175F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 6.6F, 0.0F, 0.302F, -0.115F * out, -0.036F * out));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CassowaryEntity cassowary, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = ageInTicks - cassowary.tickCount;
        String kind = cassowary.kindName();
        rightWattle.visible = kind.equals("southern");
        leftWattle.visible = rightWattle.visible;
        oneWattle.visible = kind.equals("northern");

        float step = limbSwing * 0.55F;
        float amount = Math.min(1.0F, limbSwingAmount * 1.2F);
        stride(rightLeg, rightShank, rightShin, rightFoot, step, amount);
        stride(leftLeg, leftShank, leftShin, leftFoot, step + Mth.PI, amount);
        body.y += Mth.sin(step * 2.0F) * 0.5F * amount;
        // Its head stays where it is while its body catches up with it, and then goes on ahead.
        neck.xRot += Mth.sin(step * 2.0F) * 0.12F * amount;
        neckTop.xRot -= Mth.sin(step * 2.0F) * 0.12F * amount;
        neckTop.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        float sway = Mth.sin(ageInTicks * 0.06F) * 0.02F + Mth.sin(step * 2.0F) * 0.05F * amount;
        for (int i = 0; i < rightPlumes.length; i++) {
            rightPlumes[i].zRot += sway + 0.02F * Mth.sin(ageInTicks * 0.09F + i);
            leftPlumes[i].zRot -= sway + 0.02F * Mth.sin(ageInTicks * 0.09F + i);
        }

        // Its head right down under it, shaking, as it booms.
        float boom = cassowary.getBoom(partialTick);
        neck.xRot += 1.05F * boom;
        neck.y += 2.0F * boom;
        neckTop.xRot += 0.55F * boom;
        head.xRot += (0.25F + Mth.sin(ageInTicks * 1.7F) * 0.05F) * boom;
        jaw.xRot = 0.3F * boom;

        // A kick: up on one leg, the other lashing out and down.
        float kick = cassowary.getKick(partialTick);
        if (kick > 0.0F) {
            body.xRot = -0.3F * kick;
            rightLeg.xRot -= 1.3F * kick;
            rightShank.xRot -= 0.2F * kick;
            rightShin.xRot += 0.3F * kick;
            rightFoot.xRot -= 0.6F * kick;
            leftLeg.xRot += 0.3F * kick;
        }

        // A cock on his eggs: his legs folded away under him, his plumes over them.
        boolean sitting = cassowary.isSittingDown();
        rightLeg.visible = !sitting;
        leftLeg.visible = !sitting;
        if (sitting) {
            body.y += 13.6F;
        }
    }

    /** A long stride, the leg folding as the foot comes up and opening again to put it down flat. */
    private static void stride(ModelPart leg, ModelPart shank, ModelPart shin, ModelPart foot, float step, float amount) {
        float swing = Mth.cos(step) * 0.65F * amount;
        float fold = Math.max(0.0F, Mth.sin(step)) * 0.7F * amount;
        leg.xRot += swing - fold * 0.5F;
        shank.xRot += fold * 1.3F;
        shin.xRot -= fold * 0.6F;
        foot.xRot += fold * 0.7F - swing * 0.6F;
    }
}
