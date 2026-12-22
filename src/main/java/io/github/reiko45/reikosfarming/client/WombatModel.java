package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wombat.WombatEntity;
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
 * A wombat: a furry barrel on four short legs, with a broad flat head, a bare black nose, little round ears and a digger's claws. It
 * trundles along, nose down to graze, throws earth out behind it when it digs, and sleeps flat on its belly. A joey looks out of the
 * pouch behind, which opens backwards so it doesn't fill with earth. Texture 128x128.
 */
public class WombatModel extends HierarchicalModel<WombatEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("wombat"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.6F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart joey;
    private final ModelPart head;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public WombatModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.joey = body.getChild("joey");
        this.head = root.getChild("head");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A barrel of a body, with a joey looking out backwards from the pouch.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.0F, -5.0F, -10.0F, 16.0F, 10.0F, 21.0F)
                        .texOffs(0, 31).addBox(-7.0F, -7.0F, -9.0F, 14.0F, 2.0F, 19.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(0, 73).addBox(-5.5F, -7.9F, -7.0F, 11.0F, 1.0F, 15.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(0, 52).addBox(-7.0F, 4.4F, -9.0F, 14.0F, 2.0F, 19.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(66, 31).addBox(-9.0F, -4.8F, 0.6F, 18.0F, 10.0F, 9.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F))
                        .texOffs(74, 0).addBox(-7.5F, -6.1F, 1.9F, 15.0F, 12.0F, 10.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F))
                        .texOffs(64, 89).addBox(-6.0F, -4.6F, 11.0F, 12.0F, 9.0F, 2.0F)
                        .texOffs(78, 73).addBox(-7.0F, -5.2F, -12.0F, 14.0F, 10.0F, 3.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(118, 27).addBox(-1.5F, -3.4F, 12.3F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 13.0F, 0.0F));
        body.addOrReplaceChild("joey", CubeListBuilder.create()
                        .texOffs(98, 22).addBox(-3.0F, -2.5F, -1.5F, 6.0F, 5.0F, 4.0F)
                        .texOffs(108, 63).addBox(-2.0F, -0.6F, 2.0F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(112, 78).addBox(-1.5F, -1.1F, 2.6F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.4F))
                        .texOffs(116, 68).addBox(-2.8F, -4.0F, -0.6F, 2.0F, 2.0F, 1.0F)
                        .texOffs(122, 68).addBox(0.8F, -4.0F, -0.6F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 2.4F, 11.8F, 0.3F, 0.0F, 0.0F));
        // A broad, blunt head with little eyes and a bare black nose.
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(66, 52).addBox(-6.0F, -4.9F, -8.0F, 12.0F, 10.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(26, 102).addBox(-5.0F, -5.5F, -6.6F, 10.0F, 1.0F, 7.0F)
                        .texOffs(24, 89).addBox(-7.0F, -1.8F, -5.8F, 14.0F, 6.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(92, 89).addBox(-4.5F, -1.5F, -11.3F, 9.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.3F))
                        .texOffs(108, 52).addBox(-3.5F, -2.4F, -12.0F, 7.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(108, 58).addBox(-3.5F, 1.0F, -12.1F, 7.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 12.6F, -10.5F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 73).addBox(-2.0F, -2.4F, -1.0F, 4.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                            .texOffs(108, 68).addBox(-1.0F, -3.2F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(4.4F * out, -4.6F, -2.4F, 0.0F, -0.3F * out, 0.35F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Short legs and a digger's claws.
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 89).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 7.0F, 6.0F)
                            .texOffs(74, 22).addBox(-3.0F, 4.2F, -3.6F, 6.0F, 3.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                            .texOffs(118, 22).addBox(left ? 1.4F : -2.4F, 5.3F, -6.0F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.35F, -0.2F))
                            .texOffs(120, 31).addBox(-0.5F, 5.3F, -6.0F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.35F, -0.2F))
                            .texOffs(120, 36).addBox(left ? -2.4F : 1.4F, 5.3F, -6.0F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.35F, -0.2F)),
                    PartPose.offset(4.9F * out, 17.0F, -6.5F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 73).addBox(-3.0F, -2.0F, -3.5F, 6.0F, 7.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                            .texOffs(0, 102).addBox(-3.0F, 4.3F, -4.2F, 6.0F, 3.0F, 7.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                            .texOffs(120, 41).addBox(left ? 1.25F : -2.25F, 5.4F, -5.85F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F))
                            .texOffs(120, 45).addBox(-0.5F, 5.4F, -5.85F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F))
                            .texOffs(120, 63).addBox(left ? -2.25F : 1.25F, 5.4F, -5.85F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F)),
                    PartPose.offset(4.9F * out, 17.0F, 7.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WombatEntity wombat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.2F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        joey.visible = wombat.isCarrying() && !young;
        if (wombat.getAction() == WombatEntity.Action.ASLEEP) {
            float breath = Mth.sin(ageInTicks * 0.06F) * 0.02F;
            body.y += 4.4F;
            body.yScale = 1.0F + breath;
            head.y += 5.2F;
            head.xRot = 0.12F;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg}) {
                leg.y += 4.6F;
                leg.xRot = -1.4F;
            }
            for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg}) {
                leg.y += 4.6F;
                leg.xRot = 1.4F;
            }
            return;
        }
        body.yScale = 1.0F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        float amount = Math.min(1.0F, limbSwingAmount * 1.4F);
        float stride = limbSwing * 1.3F;
        rightHindLeg.xRot = Mth.cos(stride) * 0.8F * amount;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * 0.8F * amount;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 0.8F * amount;
        leftFrontLeg.xRot = Mth.cos(stride) * 0.8F * amount;
        body.zRot = Mth.sin(stride) * 0.06F * amount;

        float graze = wombat.getGraze(ageInTicks - wombat.tickCount);
        head.xRot += graze * (0.5F + Mth.sin(ageInTicks * 0.5F) * 0.05F);
        head.y += graze * 2.6F;
        if (wombat.getAction() == WombatEntity.Action.DIGGING) {
            // Shoulders down, and earth flying from its front paws.
            float dig = Mth.sin(ageInTicks * 1.1F);
            body.xRot = 0.16F;
            head.y += 2.4F;
            head.xRot += 0.35F;
            rightFrontLeg.xRot = -0.6F + dig * 0.8F;
            leftFrontLeg.xRot = -0.6F - dig * 0.8F;
        }
    }
}
