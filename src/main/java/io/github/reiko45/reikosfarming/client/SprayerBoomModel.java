package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A sprayer boom: a white tank in a red cradle on the tow ball, with a sight gauge down each side showing how full it is
 * (in the colour of what's in it), and behind it a long boom of nozzles on a mast, three blocks wide in the middle with an
 * arm of three more blocks each side, so it reaches nine rows. Raised, the arms fold up beside the mast. With a Wing Kit,
 * each arm has a tip two blocks longer, which folds back down along it. See {@link AttachmentModel} for how it's placed
 * and raised.
 */
public class SprayerBoomModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sprayer_boom"), "main");
    /** How long each arm, and each tip, is, in pixels. */
    private static final float ARM_LENGTH = 48.0F;
    private static final float TIP_LENGTH = 32.0F;
    /** How far the arms fold up when raised, and the tips back down along them. */
    private static final float ARM_FOLD = 92.0F * Mth.DEG_TO_RAD;
    private static final float TIP_FOLD = 178.0F * Mth.DEG_TO_RAD;
    /** How tall the liquid in a full gauge stands, in pixels. */
    private static final float GAUGE_HEIGHT = 10.0F;

    private final ModelPart frame;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftTip;
    private final ModelPart rightTip;
    private final ModelPart leftLiquid;
    private final ModelPart rightLiquid;

    public SprayerBoomModel(ModelPart root) {
        super(root);
        this.frame = frame();
        this.leftArm = frame.getChild("left_arm");
        this.rightArm = frame.getChild("right_arm");
        this.leftTip = leftArm.getChild("tip");
        this.rightTip = rightArm.getChild("tip");
        this.leftLiquid = frame.getChild("left_liquid");
        this.rightLiquid = frame.getChild("right_liquid");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Boxes below are given relative to the hitch: subtract (0, HITCH_Y, HITCH_Z) from a position on the sprayer.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                // The coupler on the ball, the tongue back from it, and the post down to the cradle.
                .texOffs(26, 41).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(26, 30).addBox(-1.0F, -1.0F, -11.0F, 2.0F, 2.0F, 9.0F)
                .texOffs(120, 13).addBox(-1.0F, -1.0F, -13.0F, 2.0F, 9.0F, 2.0F)
                // The cradle: two rails and two cross members, a few pixels off the ground.
                .texOffs(62, 0).addBox(7.0F, 6.0F, -32.0F, 2.0F, 2.0F, 21.0F)
                .texOffs(62, 0).addBox(-9.0F, 6.0F, -32.0F, 2.0F, 2.0F, 21.0F)
                .texOffs(0, 52).addBox(-8.75F, 6.25F, -13.25F, 17.5F, 1.5F, 2.0F)
                .texOffs(0, 52).addBox(-8.75F, 6.25F, -31.75F, 17.5F, 1.5F, 2.0F)
                // The tank, and the lid of its filler on top.
                .texOffs(0, 0).addBox(-7.0F, -7.0F, -30.0F, 14.0F, 13.0F, 17.0F)
                .texOffs(76, 39).addBox(-3.0F, -9.0F, -24.0F, 6.0F, 2.0F, 6.0F)
                // The mast at the back that carries the boom.
                .texOffs(108, 0).addBox(3.0F, -9.0F, -32.0F, 2.0F, 15.0F, 2.0F)
                .texOffs(108, 0).addBox(-5.0F, -9.0F, -32.0F, 2.0F, 15.0F, 2.0F)
                // The swell of the tank's top and front, the pump with its filter, and the hose up to the boom.
                .texOffs(62, 23).addBox(-6.0F, -8.0F, -29.0F, 12.0F, 1.0F, 15.0F)
                .texOffs(0, 30).addBox(-6.0F, -6.0F, -13.0F, 12.0F, 11.0F, 1.0F)
                .texOffs(100, 39).addBox(2.0F, 3.0F, -12.75F, 5.0F, 4.0F, 4.0F)
                .texOffs(118, 24).addBox(-5.0F, 2.5F, -12.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(116, 0).addBox(-0.5F, -9.0F, -31.0F, 1.0F, 15.0F, 1.0F)
                .texOffs(48, 39).addBox(-3.5F, -9.5F, -24.5F, 7.0F, 1.0F, 7.0F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The middle of the boom, across the top of the mast: a bar with nozzles under it and a rail over it.
        boom(frame.addOrReplaceChild("boom", CubeListBuilder.create(), PartPose.offset(0.0F, -10.0F, -32.0F)), -24.0F, 48.0F, 0.0F);
        // The arms, hinged at the ends of the middle, and their tips, hinged at the arms' ends, a little behind them.
        for (int side = 1; side >= -1; side -= 2) {
            PartDefinition arm = frame.addOrReplaceChild(side > 0 ? "left_arm" : "right_arm", CubeListBuilder.create(),
                    PartPose.offset(side * 24.0F, -10.0F, -32.0F));
            boom(arm, Math.min(0.0F, side * ARM_LENGTH), ARM_LENGTH, 0.0F);
            PartDefinition tip = arm.addOrReplaceChild("tip", CubeListBuilder.create(), PartPose.offset(side * ARM_LENGTH, 0.0F, 0.0F));
            boom(tip, Math.min(0.0F, side * TIP_LENGTH), TIP_LENGTH, -2.0F);
            // The wings every attachment model has: the boom's are its tips, so these stay empty.
            frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", CubeListBuilder.create(), PartPose.ZERO);
        }
        // The liquid in the sight gauges either side of the tank, standing up from the gauges' feet: drawn tinted, and only
        // as tall as the tank is full.
        frame.addOrReplaceChild("left_liquid", CubeListBuilder.create()
                .texOffs(120, 0).addBox(0.0F, -GAUGE_HEIGHT, -1.5F, 0.5F, GAUGE_HEIGHT, 3.0F),
                PartPose.offset(7.0F, 5.0F, -22.0F));
        frame.addOrReplaceChild("right_liquid", CubeListBuilder.create()
                .texOffs(120, 0).addBox(-0.5F, -GAUGE_HEIGHT, -1.5F, 0.5F, GAUGE_HEIGHT, 3.0F),
                PartPose.offset(-7.0F, 5.0F, -22.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * Fills {@code part} with a length of boom from {@code x} across {@code width} pixels, {@code z} pixels back: the bar,
     * the rail over it on struts, and a nozzle under it every half block.
     */
    private static void boom(PartDefinition part, float x, float width, float z) {
        boolean tip = width < ARM_LENGTH;
        CubeListBuilder cubes = CubeListBuilder.create()
                .texOffs(0, 48).addBox(x, -1.0F, z - 1.0F, width, 2.0F, 2.0F)
                .texOffs(0, 56).addBox(x, -5.0F, z - 0.5F, width, 1.0F, 1.0F);
        for (float strut = x; strut <= x + width - 1.0F + 1.0E-3F; strut += width / 3.0F - 1.0F / 3.0F) {
            cubes.texOffs(118, 30).addBox(strut, -4.0F, z - 0.5F, 1.0F, 3.0F, 1.0F);
        }
        for (float nozzle = x + 3.5F; nozzle < x + width; nozzle += 8.0F) {
            cubes.texOffs(122, 30).addBox(nozzle, 1.0F, z - 0.5F, 1.0F, 2.0F, 1.0F);
        }
        part.addOrReplaceChild("bar", cubes, PartPose.ZERO);
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        // The arms swing up over their hinges (-y is up), and the tips fold back down along them.
        leftArm.zRot = -ARM_FOLD * lift;
        rightArm.zRot = ARM_FOLD * lift;
        leftTip.visible = wings;
        rightTip.visible = wings;
        leftTip.zRot = TIP_FOLD * lift;
        rightTip.zRot = -TIP_FOLD * lift;
    }

    /** Shows {@code fill} (0 to 1) of the gauges' height: drawn by {@link #renderLiquid}, not with the rest. */
    public void showLevel(float fill) {
        leftLiquid.visible = false;
        rightLiquid.visible = false;
        leftLiquid.yScale = Math.max(1.0E-3F, fill);
        rightLiquid.yScale = Math.max(1.0E-3F, fill);
    }

    /** Draws the liquid in the gauges, tinted {@code color} (ARGB), where the frame is. Call after {@link #render}. */
    public void renderLiquid(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        poseStack.pushPose();
        frame.translateAndRotate(poseStack);
        leftLiquid.visible = true;
        rightLiquid.visible = true;
        leftLiquid.render(poseStack, buffer, packedLight, packedOverlay, color);
        rightLiquid.render(poseStack, buffer, packedLight, packedOverlay, color);
        leftLiquid.visible = false;
        rightLiquid.visible = false;
        poseStack.popPose();
    }
}
