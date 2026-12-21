package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.boar.WildBoarEntity;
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
 * A wild boar: built like a wedge, deep in the shoulders and narrow in the hams, with a bristly mane along its back, a big
 * long head carried low with a flat disc of a snout, small pricked ears, short legs and a thin tufted tail. A grown boar
 * has tusks curving up out of its jaws. It trots stiffly, swishing its tail, and noses at the ground to root, its snout
 * working back and forth. Texture 64x64.
 */
public class WildBoarModel extends HierarchicalModel<WildBoarEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("wild_boar"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tusks;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public WildBoarModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.tusks = head.getChild("tusks");
        this.tail = body.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        // The deep forequarters, then the narrower hams.
                        .texOffs(0, 0).addBox(-4.5F, -5.5F, -8.0F, 9.0F, 10.0F, 8.0F)
                        .texOffs(0, 18).addBox(-4.0F, -4.0F, 0.0F, 8.0F, 8.0F, 8.0F)
                        // The ridge of long bristles along its back, standing up over the shoulders.
                        .texOffs(34, 0).addBox(-1.0F, -7.5F, -8.0F, 2.0F, 2.0F, 12.0F),
                PartPose.offset(0.0F, 13.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(12, 47).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, 8.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-3.5F, -3.5F, -6.0F, 7.0F, 7.0F, 6.0F)
                        // The long snout, ending in its flat, leathery disc.
                        .texOffs(26, 34).addBox(-2.0F, -0.5F, -10.0F, 4.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, -8.0F, 0.35F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(46, 34).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.5F, -3.0F, -1.5F, -0.2F, 0.0F, -0.35F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(46, 34).mirror().addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.5F, -3.0F, -1.5F, -0.2F, 0.0F, 0.35F));
        // A boar's tusks, curving up out of its jaws either side of the snout.
        head.addOrReplaceChild("tusks", CubeListBuilder.create()
                        .texOffs(42, 34).addBox(-3.0F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                        .texOffs(42, 34).mirror().addBox(2.0F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.5F, -8.0F, -0.3F, 0.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 47).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 47).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F);
        parts.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.5F, 17.0F, 6.0F));
        parts.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.5F, 17.0F, 6.0F));
        parts.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.8F, 17.0F, -5.5F));
        parts.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.8F, 17.0F, -5.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WildBoarEntity boar, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        tusks.visible = boar.hasTusks();
        float partialTick = Mth.frac(ageInTicks);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.4F;

        // A stiff, quick trot on short legs, the tail swishing.
        float stride = limbSwing * 0.9F;
        float swing = 1.1F * Math.min(1.0F, limbSwingAmount);
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        tail.zRot = Mth.sin(ageInTicks * 0.3F) * 0.25F + Mth.sin(stride) * 0.3F * Math.min(1.0F, limbSwingAmount);

        float nose = boar.getNose(partialTick);
        if (nose > 0.0F) {
            // Snout down in the earth, shoving and working it from side to side.
            head.xRot += 0.75F * nose;
            head.y += 1.5F * nose;
            head.yRot += Mth.sin(ageInTicks * 1.3F) * 0.2F * nose;
            head.z += Mth.sin(ageInTicks * 2.6F) * 0.4F * nose;
        }

        if (young) {
            // A humbug piglet: a big head on a little striped body.
            head.xScale = 1.3F;
            head.yScale = 1.3F;
            head.zScale = 1.3F;
            head.y -= 1.0F;
            head.z += 1.0F;
        }
    }
}
