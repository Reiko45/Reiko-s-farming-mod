package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.muskox.MuskOxEntity;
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
 * A musk ox: a low, broad body in a long skirt of guard hair that hangs almost to the ground, a hump over the shoulders, and
 * short legs. The head is carried low, with a shaggy beard under the chin; its horns meet in a heavy boss across the top of the
 * head, drop down along the cheeks and hook out and up at the tips (a calf has none yet).
 *
 * <p>{@link #QIVIUT_LAYER} is the soft underwool over the body and hump, drawn a little outside them until it is combed out.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z.
 */
public class MuskOxModel extends HierarchicalModel<MuskOxEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("musk_ox"), "main");
    public static final ModelLayerLocation QIVIUT_LAYER = new ModelLayerLocation(ReikosFarming.id("musk_ox"), "qiviut");

    /** How far below level it carries its head, in radians. */
    private static final float HEAD_DROOP = 0.25F;
    /** How much lower it holds its head, horns to the front, while it stands in the ring. */
    private static final float RING_DROOP = 0.3F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public MuskOxModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", body(CubeDeformation.NONE), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The head and its blunt muzzle, the shaggy beard under the chin, and the boss across the top.
                        .texOffs(0, 36).addBox(-3.5F, -3.0F, -6.0F, 7.0F, 7.0F, 6.0F)
                        .texOffs(26, 36).addBox(-2.5F, 0.0F, -8.0F, 5.0F, 4.0F, 2.0F)
                        .texOffs(40, 36).addBox(-3.0F, 4.0F, -6.0F, 6.0F, 4.0F, 5.0F)
                        .texOffs(62, 36).addBox(-4.5F, -4.0F, -5.0F, 9.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 8.0F, -10.0F));
        // Each horn drops from the end of the boss down the cheek, then hooks out, forward and up.
        head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(86, 36).addBox(-2.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offset(-3.5F, -3.0F, -3.5F))
                .addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(94, 36).addBox(-3.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-1.0F, 3.5F, 0.0F, 0.0F, -0.4F, 0.7F));
        head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(86, 36).mirror().addBox(0.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offset(3.5F, -3.0F, -3.5F))
                .addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(94, 36).mirror().addBox(0.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(1.0F, 3.5F, 0.0F, 0.0F, 0.4F, -0.7F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(110, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(110, 0).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-4.5F, 18.0F, 7.0F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(4.5F, 18.0F, 7.0F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-4.5F, 18.0F, -7.0F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(4.5F, 18.0F, -7.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** The qiviut: the same body and hump, puffed out a little, on their own texture. */
    public static LayerDefinition createQiviutLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("body", body(new CubeDeformation(0.6F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** The low body in its long skirt of hair, and the hump over the shoulders. */
    private static CubeListBuilder body(CubeDeformation deformation) {
        return CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, 4.0F, -10.0F, 16.0F, 14.0F, 20.0F, deformation)
                .texOffs(72, 0).addBox(-5.0F, 1.0F, -10.0F, 10.0F, 4.0F, 9.0F, deformation);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MuskOxEntity muskOx, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        boolean ringed = muskOx.isRingedUp() && !young;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.4F + HEAD_DROOP + (ringed ? RING_DROOP : 0.0F);
        // Short, quick steps under the skirt.
        float stride = limbSwing * 0.8F;
        float swing = 0.9F * limbSwingAmount;
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        rightHorn.visible = !young;
        leftHorn.visible = !young;
    }
}
