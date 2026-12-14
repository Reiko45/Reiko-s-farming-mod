package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlock;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlockEntity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws a Spinning Wheel's moving parts: the wheel (the model {@code reikosfarming:block/spinning_wheel_wheel}) turning about
 * its axle once for each turn it's given, the yarn wound on the bobbin, thicker as it fills, and the fiber on the distaff, both
 * in the yarn's colour.
 */
public class SpinningWheelRenderer implements BlockEntityRenderer<SpinningWheelBlockEntity> {
    public static final ModelResourceLocation WHEEL = ModelResourceLocation.standalone(ReikosFarming.id("block/spinning_wheel_wheel"));
    public static final List<ModelResourceLocation> YARN = List.of(
            ModelResourceLocation.standalone(ReikosFarming.id("block/spinning_wheel_yarn_1")),
            ModelResourceLocation.standalone(ReikosFarming.id("block/spinning_wheel_yarn_2")),
            ModelResourceLocation.standalone(ReikosFarming.id("block/spinning_wheel_yarn_3")));
    public static final ModelResourceLocation FIBER = ModelResourceLocation.standalone(ReikosFarming.id("block/spinning_wheel_fiber"));
    /** Where the axle runs, in the model: along z, six pixels in and ten and a half up. */
    private static final float AXLE_X = 6.0F / 16.0F;
    private static final float AXLE_Y = 10.5F / 16.0F;

    public SpinningWheelRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SpinningWheelBlockEntity wheel, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        BlockState state = wheel.getBlockState();
        Direction facing = state.hasProperty(SpinningWheelBlock.FACING) ? state.getValue(SpinningWheelBlock.FACING) : Direction.NORTH;
        pose.pushPose();
        // Turned like the block model: drawn facing north, turned clockwise to face the way the block does.
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-BlockModelRotation.yRotation(facing)));
        pose.translate(-0.5F, 0.0F, -0.5F);

        Integer fiber = wheel.fiberColor();
        if (fiber != null) {
            draw(pose, buffers, FIBER, fiber, packedLight, packedOverlay);
        }
        int fill = wheel.bobbinFill();
        Integer yarn = wheel.bobbinColor();
        if (fill > 0 && yarn != null) {
            draw(pose, buffers, YARN.get(fill - 1), yarn, packedLight, packedOverlay);
        }

        pose.translate(AXLE_X, AXLE_Y, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(wheel.getAngle(partialTick)));
        pose.translate(-AXLE_X, -AXLE_Y, 0.0F);
        draw(pose, buffers, WHEEL, 0xFFFFFF, packedLight, packedOverlay);
        pose.popPose();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation location, int color, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(location);
        float red = (color >> 16 & 0xFF) / 255.0F;
        float green = (color >> 8 & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, red, green, blue, light, overlay);
    }
}
