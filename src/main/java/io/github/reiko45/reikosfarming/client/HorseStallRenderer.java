package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.stable.HorseStallBlock;
import io.github.reiko45.reikosfarming.stable.HorseStallBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Writes the name of the horse that lives at a Horse Stall on the stall's name plate. The stall itself is a block model.
 *
 * <p>The plate is 6.5 pixels wide and 3 tall, on the front of the manger, its middle 0.75 pixels left of the stall's
 * middle (as you face it) and 1.5 above, 4.5 out from it.
 */
public class HorseStallRenderer implements BlockEntityRenderer<HorseStallBlockEntity> {
    private static final float PIXEL = 1.0F / 16.0F;
    /** A font unit in pixels. */
    private static final float TEXT_SCALE = 1.0F / 8.0F;
    /** How small a long name may shrink to fit the plate before it's cut short. */
    private static final float MIN_SHRINK = 0.6F;
    /** How far the writing sits out from the plate, in blocks, so it doesn't flicker into it. */
    private static final float GAP = 0.004F;
    private static final float PLATE_X = 0.75F;
    private static final float PLATE_Y = 1.5F;
    private static final float PLATE_OUT = 4.5F;
    private static final float PLATE_WIDTH = 6.0F;
    private static final int INK = 0xFF3B2A1A;

    private final Font font;

    public HorseStallRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public void render(HorseStallBlockEntity stall, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = stall.getBlockState();
        String name = stall.horseName();
        if (name.isEmpty() || !(state.getBlock() instanceof HorseStallBlock)) {
            return;
        }
        Direction facing = state.getValue(HorseStallBlock.FACING);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot())); // local +z now points out of the manger's front
        pose.translate(PLATE_X * PIXEL, PLATE_Y * PIXEL, PLATE_OUT * PIXEL + GAP);
        pose.scale(PIXEL, PIXEL, PIXEL);

        float room = PLATE_WIDTH / TEXT_SCALE;
        float shrink = Mth.clamp(room / Math.max(1, font.width(name)), MIN_SHRINK, 1.0F);
        int max = (int) (room / shrink);
        if (font.width(name) > max) {
            name = font.plainSubstrByWidth(name, max - font.width("…")) + "…";
        }
        float scale = TEXT_SCALE * shrink;
        pose.translate(0.0F, 3.5F * scale, 0.0F); // capitals are 7 units tall: put their middle on the plate's
        pose.scale(scale, -scale, scale);
        font.drawInBatch(name, -font.width(name) / 2.0F, 0.0F, INK, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0,
                packedLight);
        pose.popPose();
    }
}
