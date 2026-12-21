package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mole.MoleChaserBlock;
import io.github.reiko45.reikosfarming.mole.MoleChaserBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws a Mole Chaser's sails (the model {@code reikosfarming:block/mole_chaser_sails}) turning in front of the box on top of
 * its stake: steadily on a still day, faster in the rain, and fast in a storm.
 */
public class MoleChaserRenderer implements BlockEntityRenderer<MoleChaserBlockEntity> {
    public static final ModelResourceLocation SAILS = ModelResourceLocation.standalone(ReikosFarming.id("block/mole_chaser_sails"));
    /** Where the sails turn, in the model. */
    private static final float HUB_X = 8.0F / 16.0F;
    private static final float HUB_Y = 13.5F / 16.0F;

    public MoleChaserRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** How far the sails have turned, in degrees. */
    private static float turn(MoleChaserBlockEntity chaser, float partialTick) {
        Level level = chaser.getLevel();
        if (level == null) {
            return 0.0F;
        }
        float speed = level.isThundering() ? 24.0F : level.isRaining() ? 14.0F : 6.0F;
        long phase = chaser.getBlockPos().asLong() * 31L;
        return ((level.getGameTime() + phase) % 3600L + partialTick) * speed % 360.0F;
    }

    @Override
    public void render(MoleChaserBlockEntity chaser, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        BlockState state = chaser.getBlockState();
        Direction facing = state.hasProperty(MoleChaserBlock.FACING) ? state.getValue(MoleChaserBlock.FACING) : Direction.NORTH;
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(SAILS);
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-BlockModelRotation.yRotation(facing)));
        pose.translate(-0.5F, 0.0F, -0.5F);
        pose.translate(HUB_X, HUB_Y, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(turn(chaser, partialTick)));
        pose.translate(-HUB_X, -HUB_Y, 0.0F);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        pose.popPose();
    }
}
