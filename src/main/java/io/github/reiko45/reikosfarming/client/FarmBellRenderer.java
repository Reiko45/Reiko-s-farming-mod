package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bell.FarmBellBlock;
import io.github.reiko45.reikosfarming.bell.FarmBellBlockEntity;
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
 * Draws a Farm Bell's bell, clapper and pull rope (the model {@code reikosfarming:block/farm_bell_bell}) hanging from
 * the yoke, swinging to and fro for a couple of seconds after it's rung.
 */
public class FarmBellRenderer implements BlockEntityRenderer<FarmBellBlockEntity> {
    public static final ModelResourceLocation BELL = ModelResourceLocation.standalone(ReikosFarming.id("block/farm_bell_bell"));
    /** Where the bell hangs from the yoke, in the model. */
    private static final float PIVOT_Y = 14.0F / 16.0F;
    private static final float PIVOT_Z = 8.0F / 16.0F;

    public FarmBellRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FarmBellBlockEntity bell, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        BlockState state = bell.getBlockState();
        Direction facing = state.hasProperty(FarmBellBlock.FACING) ? state.getValue(FarmBellBlock.FACING) : Direction.NORTH;
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(BELL);
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-BlockModelRotation.yRotation(facing)));
        pose.translate(-0.5F, 0.0F, -0.5F);
        pose.translate(0.0F, PIVOT_Y, PIVOT_Z);
        pose.mulPose(Axis.XP.rotation(bell.getSwing(partialTick)));
        pose.translate(0.0F, -PIVOT_Y, -PIVOT_Z);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        pose.popPose();
    }
}
