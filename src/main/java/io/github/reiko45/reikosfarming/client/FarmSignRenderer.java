package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.sign.CropReading;
import io.github.reiko45.reikosfarming.sign.FarmSignBlock;
import io.github.reiko45.reikosfarming.sign.FarmSignBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Writes a Farm Sign's reading on both faces of its board: the crop's produce and name (or the sign's own name, from an
 * anvil) along the top, how many are ripe under that, then how many are sick or how grown they are, and a bar along the
 * bottom that fills and turns from straw to green as the row ripens. The board itself is a block model.
 *
 * <p>Everything's drawn in pixels from the middle of the board's face, x to the right and y up as you look at it; the
 * board is 16 wide and 12 tall, with a frame a pixel wide.
 */
public class FarmSignRenderer implements BlockEntityRenderer<FarmSignBlockEntity> {
    private static final float PIXEL = 1.0F / 16.0F;
    /** A font unit in pixels: about as big as the writing on a vanilla sign. */
    private static final float TEXT_SCALE = 1.0F / 6.0F;
    /** How small writing may shrink to fit its line before it's cut short. */
    private static final float MIN_SHRINK = 0.7F;
    /** How far the writing sits out from the board's face, in blocks, so it doesn't flicker into it. */
    private static final float GAP = 0.004F;

    private static final int INK = 0xFF3B2A1A;
    private static final int FADED_INK = 0xFF5E4A36;
    private static final int RIPE_INK = 0xFF2E6B2F;
    private static final int SICK_INK = 0xFFB3261E;
    private static final int BAR_BACK = 0xFF4A3A28;
    private static final int BAR_UNRIPE = 0xFFD4A62A;
    private static final int BAR_RIPE = 0xFF4CAF50;

    // The layout, in pixels from the middle of the face.
    private static final float LEFT = -7.0F;
    private static final float RIGHT = 7.0F;
    private static final float ICON_X = -5.0F;
    private static final float TITLE_Y = 3.0F;
    private static final float ICON_SIZE = 4.0F;
    private static final float NAME_X = -2.5F;
    private static final float STATUS_Y = -0.4F;
    private static final float DETAIL_Y = -2.5F;
    private static final float BAR_BOTTOM = -4.6F;
    private static final float BAR_TOP = -3.8F;

    private final ItemRenderer itemRenderer;
    private final Font font;

    public FarmSignRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
        this.font = context.getFont();
    }

    @Override
    public void render(FarmSignBlockEntity sign, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = sign.getBlockState();
        if (!(state.getBlock() instanceof FarmSignBlock)) {
            return;
        }
        Direction facing = state.getValue(FarmSignBlock.FACING);
        float boardY = state.getValue(FarmSignBlock.HANGING) ? FarmSignBlock.HANGING_BOARD_Y : FarmSignBlock.STANDING_BOARD_Y;
        for (int face = 0; face < 2; face++) {
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + face * 180.0F)); // local +z now points out of this face
            pose.translate(0.0F, boardY * PIXEL, PIXEL + GAP);
            pose.scale(PIXEL, PIXEL, PIXEL);
            drawFace(sign, pose, buffers, packedLight);
            pose.popPose();
        }
    }

    private void drawFace(FarmSignBlockEntity sign, PoseStack pose, MultiBufferSource buffers, int light) {
        CropReading reading = sign.reading();
        Component custom = sign.customName();
        if (reading.isEmpty()) {
            if (custom != null) {
                drawText(pose, buffers, light, custom.getString(), 0.0F, TITLE_Y, INK, true, RIGHT - LEFT);
            }
            drawText(pose, buffers, light, Component.translatable("sign.reikosfarming.empty").getString(), 0.0F, STATUS_Y, FADED_INK, true,
                    RIGHT - LEFT);
            return;
        }

        // The produce, pressed flat against the board, as a Produce Crate shows what it holds.
        pose.pushPose();
        pose.translate(ICON_X, TITLE_Y, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.scale(ICON_SIZE, ICON_SIZE, ICON_SIZE * 0.05F);
        itemRenderer.renderStatic(reading.produce(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, null, 0);
        pose.popPose();

        String name = custom != null ? custom.getString() : reading.produce().getHoverName().getString();
        drawText(pose, buffers, light, name, NAME_X, TITLE_Y, INK, false, RIGHT - NAME_X - 0.5F);

        Component status = reading.allRipe()
                ? Component.translatable("sign.reikosfarming.all_ripe", reading.crops())
                : Component.translatable("sign.reikosfarming.ripe", reading.ripe(), reading.crops());
        drawText(pose, buffers, light, status.getString(), 0.0F, STATUS_Y, reading.allRipe() ? RIPE_INK : INK, true, RIGHT - LEFT);

        if (reading.sick() > 0) {
            drawText(pose, buffers, light, Component.translatable("sign.reikosfarming.sick", reading.sick()).getString(), 0.0F, DETAIL_Y,
                    SICK_INK, true, RIGHT - LEFT);
        } else if (!reading.allRipe()) {
            drawText(pose, buffers, light, Component.translatable("sign.reikosfarming.grown", reading.growth()).getString(), 0.0F, DETAIL_Y,
                    FADED_INK, true, RIGHT - LEFT);
        }

        // The bar: dark wood, filled as far as the row has grown.
        float filled = LEFT + 0.5F + (RIGHT - LEFT - 1.0F) * reading.growth() / 100.0F;
        int color = FastColor.ARGB32.lerp(reading.growth() / 100.0F, BAR_UNRIPE, BAR_RIPE);
        VertexConsumer quads = buffers.getBuffer(RenderType.textBackground());
        Matrix4f matrix = pose.last().pose();
        quad(quads, matrix, LEFT + 0.5F, BAR_BOTTOM, RIGHT - 0.5F, BAR_TOP, 0.01F, BAR_BACK, light);
        if (reading.growth() > 0) {
            quad(quads, matrix, LEFT + 0.5F, BAR_BOTTOM, filled, BAR_TOP, 0.02F, color, light);
        }
    }

    /**
     * Writes {@code text} with the middle of its line at {@code y}: starting at {@code x}, or centred on it. Text wider
     * than {@code maxWidth} pixels is written smaller to fit, down to {@link #MIN_SHRINK}, then cut short with an ellipsis.
     */
    private void drawText(PoseStack pose, MultiBufferSource buffers, int light, String text, float x, float y, int color, boolean centred,
            float maxWidth) {
        float room = maxWidth / TEXT_SCALE;
        float shrink = Mth.clamp(room / Math.max(1, font.width(text)), MIN_SHRINK, 1.0F);
        int max = (int) (room / shrink);
        if (font.width(text) > max) {
            text = font.plainSubstrByWidth(text, max - font.width("…")) + "…";
        }
        float scale = TEXT_SCALE * shrink;
        pose.pushPose();
        pose.translate(x, y + 3.5F * scale, 0.03F); // capitals are 7 units tall: put their middle on y
        pose.scale(scale, -scale, scale);
        float start = centred ? -font.width(text) / 2.0F : 0.0F;
        font.drawInBatch(text, start, 0.0F, color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }

    /** A flat rectangle facing out of the board, at depth {@code z} pixels. */
    private static void quad(VertexConsumer buffer, Matrix4f matrix, float x0, float y0, float x1, float y1, float z, int color, int light) {
        buffer.addVertex(matrix, x0, y0, z).setColor(color).setLight(light);
        buffer.addVertex(matrix, x1, y0, z).setColor(color).setLight(light);
        buffer.addVertex(matrix, x1, y1, z).setColor(color).setLight(light);
        buffer.addVertex(matrix, x0, y1, z).setColor(color).setLight(light);
    }
}
