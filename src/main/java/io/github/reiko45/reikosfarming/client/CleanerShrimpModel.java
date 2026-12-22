package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coralreef.CleanerShrimpEntity;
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
 * A cleaner shrimp: a humped little body on thread-thin legs, with white feelers longer than itself. It waves them slowly round and round;
 * faster, and swaying from side to side, when there's a customer about; and picks and dabs with its claws while it cleans. Texture 64x32.
 */
public class CleanerShrimpModel extends HierarchicalModel<CleanerShrimpEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("cleaner_shrimp"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.42F;
    private static final int LEGS = 3;

    /** Its walking legs, those on its right first, from the front. */
    private final ModelPart[][] legs = new ModelPart[2][LEGS];
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart rightClaw;
    private final ModelPart rightPincer;
    private final ModelPart leftClaw;
    private final ModelPart leftPincer;
    private final ModelPart rightFeeler;
    private final ModelPart rightFeelerTip;
    private final ModelPart leftFeeler;
    private final ModelPart leftFeelerTip;
    private final ModelPart rightLowFeeler;
    private final ModelPart leftLowFeeler;
    private final ModelPart tail;
    private final ModelPart rear;

    public CleanerShrimpModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.rightClaw = body.getChild("head").getChild("right_claw");
        this.rightPincer = rightClaw.getChild("right_pincer");
        this.leftClaw = body.getChild("head").getChild("left_claw");
        this.leftPincer = leftClaw.getChild("left_pincer");
        this.rightFeeler = body.getChild("head").getChild("right_feeler");
        this.rightFeelerTip = rightFeeler.getChild("right_feeler_tip");
        this.leftFeeler = body.getChild("head").getChild("left_feeler");
        this.leftFeelerTip = leftFeeler.getChild("left_feeler_tip");
        this.rightLowFeeler = body.getChild("head").getChild("right_low_feeler");
        this.leftLowFeeler = body.getChild("head").getChild("left_low_feeler");
        this.tail = body.getChild("tail");
        this.rear = tail.getChild("rear");
        for (int leg = 0; leg < LEGS; leg++) {
            legs[0][leg] = body.getChild("right_leg_" + leg);
            legs[1][leg] = body.getChild("left_leg_" + leg);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 18.6F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -2.0F, -4.6F, 3.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, -0.2F))
                        .texOffs(30, 0).addBox(-1.5F, -2.1F, -3.9F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F))
                        .texOffs(30, 10).addBox(-0.5F, -1.8F, -6.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 16).addBox(left ? -0.4F : -0.6F, -0.5F, -1.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(1.3F * out, -1.0F, -4.4F, 0.0F, -0.4F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Small claws, for picking about in somebody's teeth.
            PartDefinition claw = head.addOrReplaceChild(side + "claw", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 0).addBox(-0.5F, -0.2F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(1.0F * out, 0.8F, -3.2F, -0.7F, -0.35F * out, -0.2F * out));
            claw.addOrReplaceChild(side + "pincer", CubeListBuilder.create().mirror(left)
                            .texOffs(6, 16).addBox(-0.5F, -0.1F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                            .texOffs(10, 16).addBox(left ? -0.275F : -0.725F, 1.2F, -0.55F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.325F, -0.4F, -0.1F))
                            .texOffs(14, 16).addBox(left ? -0.775F : -0.225F, 1.2F, -0.55F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.325F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 2.4F, 0.0F, -0.9F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The long white feelers it waves its customers in with.
            PartDefinition feeler = head.addOrReplaceChild(side + "feeler", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 0).addBox(-0.5F, -5.6F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(0.6F * out, -0.6F, -4.6F, 0.55F, -0.45F * out, 0.0F));
            feeler.addOrReplaceChild(side + "feeler_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 0).addBox(-0.5F, -5.7F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.35F, -0.1F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, -5.2F, 0.0F, 0.5F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "low_feeler", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 0).addBox(-0.5F, -6.4F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(-0.32F, -0.4F, -0.32F)),
                    PartPose.offsetAndRotation(0.9F * out, 0.2F, -4.6F, 1.1F, -0.9F * out, 0.0F));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-1.5F, -1.45F, -0.2F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.15F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.3F, 1.0F, -0.25F, 0.0F, 0.0F));
        PartDefinition rear = tail.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-1.0F, -1.45F, -0.2F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.45F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 2.4F, -0.45F, 0.0F, 0.0F));
        PartDefinition fan = rear.addOrReplaceChild("fan", CubeListBuilder.create()
                        .texOffs(10, 10).addBox(-1.0F, -0.5F, -0.2F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 2.6F, 0.35F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            fan.addOrReplaceChild(side + "fan_side", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 10).addBox(left ? -0.7F : -1.3F, -0.5F, -0.3F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F)),
                    PartPose.offsetAndRotation(0.6F * out, 0.0F, 0.2F, 0.0F, 0.45F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg0 = body.addOrReplaceChild(side + "leg_0", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 10).addBox(-0.5F, -0.2F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(1.1F * out, 1.2F, -1.6F, 0.0F, -0.45F * out, -0.55F * out));
            leg0.addOrReplaceChild(side + "foot_0", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 10).addBox(-0.5F, -0.1F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F, -0.1F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 2.6F, 0.0F, 0.0F, 0.0F, 0.45F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg1 = body.addOrReplaceChild(side + "leg_1", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 10).addBox(-0.5F, -0.2F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(1.1F * out, 1.2F, -0.1F, 0.0F, -0.15F * out, -0.55F * out));
            leg1.addOrReplaceChild(side + "foot_1", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 10).addBox(-0.5F, -0.1F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F, -0.1F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 2.6F, 0.0F, 0.0F, 0.0F, 0.45F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg2 = body.addOrReplaceChild(side + "leg_2", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 10).addBox(-0.5F, -0.2F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(1.1F * out, 1.2F, 1.4F, 0.0F, 0.15F * out, -0.55F * out));
            leg2.addOrReplaceChild(side + "foot_2", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 10).addBox(-0.5F, -0.1F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F, -0.1F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 2.6F, 0.0F, 0.0F, 0.0F, 0.45F * out));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CleanerShrimpEntity shrimp, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + shrimp.getId() * 5.0F;
        CleanerShrimpEntity.Action action = shrimp.getAction();
        boolean waving = action == CleanerShrimpEntity.Action.WAVING;
        float quick = waving ? 0.42F : 0.13F;
        float wide = waving ? 0.5F : 0.22F;
        rightFeeler.xRot += Mth.sin(age * quick) * wide;
        rightFeeler.zRot += Mth.cos(age * quick) * wide * 0.8F;
        leftFeeler.xRot += Mth.sin(age * quick + 2.4F) * wide;
        leftFeeler.zRot -= Mth.cos(age * quick + 2.4F) * wide * 0.8F;
        rightFeelerTip.xRot += Mth.sin(age * quick - 0.8F) * wide * 0.7F;
        leftFeelerTip.xRot += Mth.sin(age * quick + 1.6F) * wide * 0.7F;
        rightLowFeeler.xRot += Mth.sin(age * quick * 0.8F + 1.0F) * wide * 0.7F;
        leftLowFeeler.xRot += Mth.sin(age * quick * 0.8F + 3.0F) * wide * 0.7F;
        if (waving) {
            // It rocks from side to side: come in, come in.
            body.x += Mth.sin(age * 0.3F) * 1.1F;
            body.zRot += Mth.sin(age * 0.3F) * 0.16F;
        }
        float pick = action == CleanerShrimpEntity.Action.CLEANING ? 1.0F : 0.12F;
        rightClaw.xRot -= (0.3F + Mth.sin(age * 0.9F) * 0.35F) * pick;
        leftClaw.xRot -= (0.3F - Mth.sin(age * 0.9F) * 0.35F) * pick;
        rightPincer.xRot += Mth.sin(age * 0.9F + 0.7F) * 0.4F * pick;
        leftPincer.xRot -= Mth.sin(age * 0.9F + 0.7F) * 0.4F * pick;
        tail.xRot += Mth.sin(age * 0.08F) * 0.05F;
        rear.xRot += Mth.sin(age * 0.08F - 0.6F) * 0.06F;
        float going = Math.min(1.0F, limbSwingAmount * 3.0F);
        for (int leg = 0; leg < LEGS; leg++) {
            float step = limbSwing * 2.6F + leg * 2.1F;
            legs[0][leg].yRot += Mth.sin(step) * 0.35F * going;
            legs[1][leg].yRot += Mth.sin(step + Mth.PI) * 0.35F * going;
            legs[0][leg].zRot += Math.max(0.0F, Mth.cos(step)) * 0.3F * going;
            legs[1][leg].zRot -= Math.max(0.0F, Mth.cos(step + Mth.PI)) * 0.3F * going;
        }
        // Off the bottom, its legs trail.
        if (shrimp.isInWater() && !shrimp.onGround()) {
            for (int leg = 0; leg < LEGS; leg++) {
                legs[0][leg].xRot += 0.6F;
                legs[1][leg].xRot += 0.6F;
            }
        }
    }
}
