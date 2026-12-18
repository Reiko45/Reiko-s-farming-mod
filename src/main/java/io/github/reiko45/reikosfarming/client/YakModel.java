package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.yak.YakEntity;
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
 * A yak: a deep body with a high hump over the shoulders, a long skirt of shaggy hair hanging from its flanks and belly nearly
 * to its hooves, a fringe of hair down its chest, short sturdy legs, a broad head carried low with a shaggy forelock, horns
 * that sweep out from the sides of its head and curve up, small ears, an udder, and a long bushy tail like a horse's.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. A shorn yak has lost its skirt and chest fringe until they
 * grow back. Calves are this model drawn half size, without horns, and a Datong yak has none either.
 */
public class YakModel extends HierarchicalModel<YakEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("yak"), "main");

    /** How far the head hangs below level, in radians, before it looks anywhere. */
    private static final float HEAD_DROOP = 0.3F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart skirt;
    private final ModelPart fringe;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart udder;

    public YakModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        this.skirt = root.getChild("skirt");
        this.fringe = root.getChild("fringe");
        this.tail = root.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.udder = root.getChild("udder");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The barrel, and the hump over the shoulders.
                        .texOffs(0, 0).addBox(-6.0F, 4.0F, -10.0F, 12.0F, 10.0F, 21.0F)
                        .texOffs(66, 0).addBox(-4.5F, 1.0F, -10.0F, 9.0F, 3.0F, 9.0F),
                PartPose.ZERO);
        // The long hair hanging from the flanks and belly: a box a little wider than the body, open underneath, ragged at the hem.
        root.addOrReplaceChild("skirt", CubeListBuilder.create()
                        .texOffs(0, 31).addBox(-6.5F, 9.0F, -9.5F, 13.0F, 9.0F, 20.0F),
                PartPose.ZERO);
        // The fringe of hair down the chest, between the front legs.
        root.addOrReplaceChild("fringe", CubeListBuilder.create()
                        .texOffs(66, 12).addBox(-3.0F, 8.0F, -11.5F, 6.0F, 9.0F, 2.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("udder", CubeListBuilder.create()
                        .texOffs(90, 26).addBox(-2.0F, 14.0F, 3.0F, 4.0F, 2.0F, 3.0F),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The head, the broad muzzle in front of it, and the shaggy forelock on top.
                        .texOffs(82, 12).addBox(-3.5F, -3.0F, -7.0F, 7.0F, 7.0F, 7.0F)
                        .texOffs(110, 12).addBox(-2.5F, 0.0F, -10.0F, 5.0F, 4.0F, 3.0F)
                        .texOffs(102, 0).addBox(-3.0F, -4.0F, -7.5F, 6.0F, 3.0F, 3.0F)
                        // The ears, small, below the horns.
                        .texOffs(118, 23).addBox(-6.0F, -0.5F, -3.5F, 3.0F, 1.0F, 2.0F)
                        .texOffs(118, 23).mirror().addBox(3.0F, -0.5F, -3.5F, 3.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, 6.0F, -10.0F));
        // Each horn sweeps out from the side of the crown, then curves up and a little forward to its tip.
        PartDefinition rightHorn = head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(110, 19).addBox(-4.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-3.0F, -2.0F, -4.5F, 0.0F, 0.0F, -0.15F));
        rightHorn.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(110, 23).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(-3.5F, 0.0F, 0.0F, -0.35F, 0.0F, 0.35F));
        PartDefinition leftHorn = head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(110, 19).mirror().addBox(0.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(3.0F, -2.0F, -4.5F, 0.0F, 0.0F, 0.15F));
        leftHorn.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(110, 23).mirror().addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(3.5F, 0.0F, 0.0F, -0.35F, 0.0F, -0.35F));
        // A long tail ending in a full brush of hair.
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(120, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 5.0F, 11.0F, 0.25F, 0.0F, 0.0F));
        tail.addOrReplaceChild("brush", CubeListBuilder.create()
                        .texOffs(78, 26).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 4.5F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(66, 23).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(66, 23).mirror()
                .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-3.5F, 15.0F, 7.5F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(3.5F, 15.0F, 7.5F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-3.5F, 15.0F, -6.5F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(3.5F, 15.0F, -6.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(YakEntity yak, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD + HEAD_DROOP;
        float stride = limbSwing * 0.6662F;
        float swing = 1.1F * limbSwingAmount;
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        // The tail swishes lazily, and more as it walks; the long hair sways a little with each stride.
        tail.zRot = Mth.sin(ageInTicks * 0.07F) * 0.15F + Mth.cos(stride) * 0.3F * limbSwingAmount;
        skirt.zRot = Mth.sin(stride) * 0.02F * limbSwingAmount;
        boolean horned = !young && !Breeds.isPolled(yak); // a Datong has no horns
        rightHorn.visible = horned;
        leftHorn.visible = horned;
        udder.visible = !young;
        boolean shorn = yak.isShorn() && !young;
        skirt.visible = !shorn;
        fringe.visible = !shorn;
    }
}
