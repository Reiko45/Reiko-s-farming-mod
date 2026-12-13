package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compost.TurningBinBlock;
import io.github.reiko45.reikosfarming.compost.TurningBinBlockEntity;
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
 * Draws a Turning Bin's drum and crank (the model {@code reikosfarming:block/turning_bin_drum}) turned about the axle:
 * round once each time it's turned by hand or redstone, and on and on while a windmill turns it.
 */
public class TurningBinRenderer implements BlockEntityRenderer<TurningBinBlockEntity> {
    public static final ModelResourceLocation DRUM = ModelResourceLocation.standalone(ReikosFarming.id("block/turning_bin_drum"));
    /** Where the axle runs, in the model: across the block, nine pixels up, through the middle. */
    private static final float AXLE_Y = 9.0F / 16.0F;
    private static final float AXLE_Z = 8.0F / 16.0F;

    public TurningBinRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TurningBinBlockEntity bin, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        BlockState state = bin.getBlockState();
        Direction facing = state.hasProperty(TurningBinBlock.FACING) ? state.getValue(TurningBinBlock.FACING) : Direction.NORTH;
        BakedModel drum = Minecraft.getInstance().getModelManager().getModel(DRUM);
        pose.pushPose();
        // Turned like the block model: drawn facing north, turned clockwise to face the way the block does.
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-BlockModelRotation.yRotation(facing)));
        pose.translate(-0.5F, 0.0F, -0.5F);
        pose.translate(0.0F, AXLE_Y, AXLE_Z);
        pose.mulPose(Axis.XP.rotationDegrees(bin.getAngle(partialTick)));
        pose.translate(0.0F, -AXLE_Y, -AXLE_Z);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, drum, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        pose.popPose();
    }
}
