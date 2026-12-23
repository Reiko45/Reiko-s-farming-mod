package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.golem.FarmGolemEntity;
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
 * A Farm Golem: a hay-bale body on two wooden peg legs, wooden arms, a burlap-sack head with button eyes and a carrot
 * nose, a straw hat, and a wicker basket on its back for the harvest. It stands 25 pixels tall to the top of its hat.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z.
 */
public class FarmGolemModel extends HierarchicalModel<FarmGolemEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("farm_golem"), "main");
    /** The rim of the basket on its back, in pixels: how high (y) and how far back (z) its middle is. */
    public static final float BASKET_RIM_Y = 11.0F;
    public static final float BASKET_Z = 5.5F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public FarmGolemModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The sack, the carrot nose, the hat's brim and its crown.
                        .texOffs(34, 0).addBox(-4.0F, -7.0F, -3.5F, 8.0F, 7.0F, 7.0F)
                        .texOffs(20, 71).addBox(-0.5F, -3.5F, -5.5F, 1.0F, 1.0F, 2.0F)
                        .texOffs(0, 28).addBox(-6.0F, -8.0F, -6.0F, 12.0F, 1.0F, 12.0F)
                        .texOffs(34, 41).addBox(-3.0F, -11.0F, -3.0F, 6.0F, 3.0F, 6.0F)
                        // The dent in the top of the crown, and the straw of its hair sticking out from under the hat.
                        .texOffs(0, 71).addBox(-2.5F, -11.75F, -2.5F, 5.0F, 1.0F, 5.0F)
                        .texOffs(0, 53).addBox(-4.5F, -7.0F, -4.0F, 9.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The hay bale, and the basket on its back.
                        .texOffs(0, 0).addBox(-5.0F, 10.0F, -3.5F, 10.0F, 9.0F, 7.0F)
                        .texOffs(34, 50).addBox(-4.0F, BASKET_RIM_Y, 3.5F, 8.0F, 5.0F, 4.0F)
                        // The basket's rim, the straps that carry it, and the straw ruff round the neck.
                        .texOffs(32, 67).addBox(-4.5F, BASKET_RIM_Y - 0.25F, 3.25F, 9.0F, 1.0F, 4.75F)
                        .texOffs(34, 14).addBox(-4.25F, 9.75F, -3.75F, 1.5F, 6.5F, 7.5F)
                        .texOffs(34, 14).addBox(2.75F, 9.75F, -3.75F, 1.5F, 6.5F, 7.5F)
                        .texOffs(0, 41).addBox(-4.25F, 9.0F, -4.25F, 8.5F, 3.0F, 8.5F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(52, 14).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                        .texOffs(0, 64).addBox(-2.0F, 6.5F, -2.0F, 4.0F, 3.0F, 4.0F)  // straw at the wrist
                        .texOffs(16, 64).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F),  // the patched sleeve at the shoulder
                PartPose.offset(-6.5F, 11.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .mirror().texOffs(52, 14).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                        .texOffs(0, 64).addBox(-2.0F, 6.5F, -2.0F, 4.0F, 3.0F, 4.0F)  // straw at the wrist
                        .texOffs(16, 64).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F),  // the patched sleeve at the shoulder
                PartPose.offset(6.5F, 11.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(34, 59).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F)
                        .texOffs(46, 59).addBox(-2.0F, 3.5F, -2.75F, 4.0F, 1.5F, 4.75F),  // the boot
                PartPose.offset(-2.5F, 19.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .mirror().texOffs(34, 59).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F)
                        .texOffs(46, 59).addBox(-2.0F, 3.5F, -2.75F, 4.0F, 1.5F, 4.75F),  // the boot
                PartPose.offset(2.5F, 19.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(FarmGolemEntity golem, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float stride = Mth.cos(limbSwing * 0.6662F) * limbSwingAmount;
        rightLeg.xRot = 1.2F * stride;
        leftLeg.xRot = -1.2F * stride;
        // A slow sway at rest, so it doesn't stand stock still.
        float sway = Mth.sin(ageInTicks * 0.06F) * 0.05F;
        rightArm.zRot = 0.08F + sway;
        leftArm.zRot = -0.08F - sway;
    }

    /** Swings the arms as it walks, or reaches both down in front of it as it picks a crop. */
    @Override
    public void prepareMobModel(FarmGolemEntity golem, float limbSwing, float limbSwingAmount, float partialTick) {
        int work = golem.getWorkAnimation();
        if (work > 0) {
            float progress = 1.0F - (work - partialTick) / FarmGolemEntity.WORK_ANIMATION;
            float reach = -1.3F * Mth.sin(Mth.clamp(progress, 0.0F, 1.0F) * Mth.PI);
            rightArm.xRot = reach;
            leftArm.xRot = reach;
        } else {
            float stride = Mth.cos(limbSwing * 0.6662F) * limbSwingAmount;
            rightArm.xRot = -0.9F * stride;
            leftArm.xRot = 0.9F * stride;
        }
    }
}
