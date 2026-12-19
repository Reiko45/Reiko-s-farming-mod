package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ox.OxEntity;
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
 * An ox: a deep, long barrel of a body with a rise at the withers, a heavy dewlap hanging under the throat, sturdy legs, and a
 * long tail with a switch at the end. A broad head with a square muzzle, ears out to the sides, and long horns that sweep out
 * from the poll, curve up and turn their tips forward (a calf has none yet). It always wears a rope halter over its head and
 * round its muzzle; while it pulls, a wooden yoke sits across the top of its neck, its bow round under the throat.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z.
 */
public class OxModel extends HierarchicalModel<OxEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("ox"), "main");

    /** How far below level it carries its head, in radians, before it looks anywhere. */
    private static final float HEAD_DROOP = 0.12F;
    /** How much lower it carries its head while it leans into the yoke. */
    private static final float WORK_DROOP = 0.2F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart yoke;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public OxModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        this.yoke = root.getChild("yoke");
        this.tail = root.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The long, deep barrel, the rise over the withers, and the dewlap under the throat.
                        .texOffs(0, 0).addBox(-7.0F, 2.0F, -10.0F, 14.0F, 11.0F, 20.0F)
                        .texOffs(68, 0).addBox(-5.0F, 0.0F, -10.0F, 10.0F, 2.0F, 8.0F)
                        .texOffs(104, 0).addBox(-2.0F, 10.0F, -12.0F, 4.0F, 6.0F, 3.0F),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The broad head and its square muzzle.
                        .texOffs(16, 32).addBox(-4.0F, -4.0F, -7.0F, 8.0F, 9.0F, 7.0F)
                        .texOffs(46, 32).addBox(-3.0F, 0.0F, -9.0F, 6.0F, 5.0F, 2.0F)
                        // The ears, out to the sides under the horns.
                        .texOffs(62, 32).addBox(-7.0F, -2.0F, -4.0F, 3.0F, 2.0F, 1.0F)
                        .texOffs(62, 32).mirror().addBox(4.0F, -2.0F, -4.0F, 3.0F, 2.0F, 1.0F)
                        // The rope halter: a crown piece behind the horns and down the cheeks, and a noseband round the muzzle.
                        .texOffs(98, 32).addBox(-4.0F, -4.0F, -7.0F, 8.0F, 9.0F, 7.0F, new CubeDeformation(0.2F))
                        .texOffs(62, 40).addBox(-3.0F, 0.0F, -9.0F, 6.0F, 5.0F, 2.0F, new CubeDeformation(0.2F)),
                PartPose.offset(0.0F, 4.0F, -10.0F));
        // Each horn sweeps out from the poll, curves up, and turns its tip forward: a lyre.
        PartDefinition rightHorn = head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(70, 32).addBox(-4.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F),
                PartPose.offset(-3.5F, -3.0F, -5.0F));
        rightHorn.addOrReplaceChild("mid", CubeListBuilder.create()
                        .texOffs(82, 32).addBox(-3.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.75F))
                .addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(92, 32).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-2.7F, 0.0F, 0.0F, 0.0F, -0.5F, 0.55F));
        PartDefinition leftHorn = head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(70, 32).mirror().addBox(0.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F),
                PartPose.offset(3.5F, -3.0F, -5.0F));
        leftHorn.addOrReplaceChild("mid", CubeListBuilder.create()
                        .texOffs(82, 32).mirror().addBox(0.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(3.6F, 0.0F, 0.0F, 0.0F, 0.0F, -0.75F))
                .addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(92, 32).mirror().addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(2.7F, 0.0F, 0.0F, 0.0F, 0.5F, -0.55F));
        // The yoke: a beam across the top of the neck, in front of the withers, and its bow round under the throat.
        root.addOrReplaceChild("yoke", CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-9.0F, -1.0F, -12.0F, 18.0F, 2.0F, 2.0F)
                        .texOffs(40, 48).addBox(-6.0F, 1.0F, -11.5F, 1.0F, 8.0F, 1.0F)
                        .texOffs(40, 48).mirror().addBox(5.0F, 1.0F, -11.5F, 1.0F, 8.0F, 1.0F)
                        .texOffs(44, 48).addBox(-6.0F, 9.0F, -11.5F, 12.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        // The long tail, with a switch of hair at its end.
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(118, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 10.0F, 0.15F, 0.0F, 0.0F))
                .addOrReplaceChild("switch", CubeListBuilder.create()
                        .texOffs(104, 10).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 11.0F, 4.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 32).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 11.0F, 4.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-4.5F, 13.0F, 7.5F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(4.5F, 13.0F, 7.5F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-4.5F, 13.0F, -7.0F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(4.5F, 13.0F, -7.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(OxEntity ox, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        boolean working = ox.isWorking() && !young;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * (working ? 0.4F : 1.0F);
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F + HEAD_DROOP + (working ? WORK_DROOP : 0.0F);
        // A slow, heavy stride.
        float stride = limbSwing * 0.55F;
        float swing = 1.1F * limbSwingAmount;
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        // The tail swishes at the flies now and then.
        tail.xRot = 0.15F + Mth.cos(stride) * 0.1F * limbSwingAmount;
        tail.zRot = Mth.sin(ageInTicks * 0.07F) * 0.15F + Mth.sin(ageInTicks * 0.31F) * 0.05F;
        rightHorn.visible = !young;
        leftHorn.visible = !young;
        yoke.visible = working;
    }
}
