package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bison.BisonEntity;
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
 * A bison: a massive front, its shoulders rising in a tall hump, and lean, lower hindquarters; a big head carried low with a
 * shaggy crown, a broad muzzle and a beard; short black horns curving up from the sides of its head; a short tail with a
 * tuft at the end. Its winter coat is a thick cape of long hair over the head, hump, shoulders and forelegs ("chaps" on the
 * legs), which a shorn (or moulted) bison has lost.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Calves are this model drawn half size, without horns.
 */
public class BisonModel extends HierarchicalModel<BisonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("bison"), "main");

    /** How far the head hangs below level, in radians, before it looks anywhere. */
    private static final float HEAD_DROOP = 0.45F;
    /** How much lower it carries its head when it charges. */
    private static final float CHARGE_DROOP = 0.35F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart cape;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightChaps;
    private final ModelPart leftChaps;

    public BisonModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        this.cape = root.getChild("cape");
        this.tail = root.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightChaps = rightFrontLeg.getChild("chaps");
        this.leftChaps = leftFrontLeg.getChild("chaps");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The deep front, the hump over the shoulders, and the narrower, lower hindquarters.
                        .texOffs(0, 0).addBox(-6.0F, 3.0F, -11.0F, 12.0F, 12.0F, 12.0F)
                        .texOffs(50, 0).addBox(-4.5F, -1.0F, -10.0F, 9.0F, 4.0F, 8.0F)
                        .texOffs(56, 25).addBox(-5.0F, 5.0F, 1.0F, 10.0F, 10.0F, 11.0F),
                PartPose.ZERO);
        // The winter cape: long hair over the hump, shoulders and chest, hanging below the belly line.
        root.addOrReplaceChild("cape", CubeListBuilder.create()
                        .texOffs(0, 25).addBox(-7.0F, 1.0F, -12.0F, 14.0F, 15.0F, 13.0F),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The head, the broad muzzle, the beard hanging under the chin and the shaggy crown on top.
                        .texOffs(86, 0).addBox(-4.0F, -3.0F, -7.0F, 8.0F, 9.0F, 7.0F)
                        .texOffs(100, 47).addBox(-3.0F, 2.0F, -9.0F, 6.0F, 5.0F, 2.0F)
                        .texOffs(84, 47).addBox(-2.0F, 6.0F, -6.5F, 4.0F, 6.0F, 3.0F)
                        .texOffs(50, 13).addBox(-4.5F, -4.0F, -6.5F, 9.0F, 4.0F, 5.0F)
                        // The ears, small, under the horns.
                        .texOffs(116, 37).addBox(-6.0F, 0.0F, -3.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(116, 37).mirror().addBox(4.0F, 0.0F, -3.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 7.0F, -12.0F));
        // Each horn juts out from the side of the head and curves up to a sharp tip.
        PartDefinition rightHorn = head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(100, 37).addBox(-2.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(-4.0F, -1.5F, -4.0F));
        rightHorn.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(108, 37).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3F));
        PartDefinition leftHorn = head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(100, 37).mirror().addBox(0.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(4.0F, -1.5F, -4.0F));
        leftHorn.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(108, 37).mirror().addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.3F));
        // A short tail with a tuft at the end.
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(116, 16).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 6.0F, 12.0F, 0.2F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(120, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 5.5F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(100, 25).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(100, 25).mirror()
                .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F);
        // The long hair on the forelegs, down to the knee.
        CubeListBuilder chaps = CubeListBuilder.create().texOffs(112, 25).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F);
        CubeListBuilder mirroredChaps = CubeListBuilder.create().texOffs(112, 25).mirror()
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-3.0F, 15.0F, 9.0F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(3.0F, 15.0F, 9.0F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-3.5F, 15.0F, -7.0F))
                .addOrReplaceChild("chaps", chaps, PartPose.ZERO);
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(3.5F, 15.0F, -7.0F))
                .addOrReplaceChild("chaps", mirroredChaps, PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BisonEntity bison, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        boolean charging = bison.isAggressive();
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * (charging ? 0.3F : 1.0F);
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F + HEAD_DROOP + (charging ? CHARGE_DROOP : 0.0F);
        float stride = limbSwing * 0.6662F;
        float swing = 1.2F * limbSwingAmount;
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        // The tail flicks now and then, and stands up stiff when it charges.
        tail.xRot = charging ? 1.2F : 0.2F + Mth.cos(stride) * 0.2F * limbSwingAmount;
        tail.zRot = charging ? 0.0F : Mth.sin(ageInTicks * 0.09F) * 0.2F;
        rightHorn.visible = !young;
        leftHorn.visible = !young;
        boolean shorn = bison.isShorn() && !young;
        cape.visible = !shorn;
        rightChaps.visible = !shorn;
        leftChaps.visible = !shorn;
    }
}
