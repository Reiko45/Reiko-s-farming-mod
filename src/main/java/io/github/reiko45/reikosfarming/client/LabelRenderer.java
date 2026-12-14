package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.paper.LabelBlock;
import io.github.reiko45.reikosfarming.paper.LabelBlockEntity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws a Label: the paper (its block model), set right onto the face of the block it's stuck on even when that face is set
 * back from the edge of the block's space, like a chest's; the item it shows, pressed flat; and its writing under the item
 * (or on its own, on a label with no item), in two lines at most, smaller to fit.
 *
 * <p>The item and writing are laid out in pixels from the middle of the paper, x to the right and y up as you read it; the
 * paper is {@link LabelBlock#WIDTH} wide and {@link LabelBlock#HEIGHT} tall.
 */
public class LabelRenderer implements BlockEntityRenderer<LabelBlockEntity> {
    private static final float PIXEL = 1.0F / 16.0F;
    /** A font unit in pixels, before shrinking to fit. */
    private static final float TEXT_SCALE = 1.0F / 7.0F;
    private static final float MIN_SHRINK = 0.55F;
    /** How far the drawing and writing sit out from the paper, in pixels, so they don't flicker into it. */
    private static final float LIFT = 0.06F;
    /** How thick the paper is, in pixels: the model's plate. */
    private static final float PAPER = 0.5F;
    private static final int INK = 0xFF2B2118;
    private static final float TEXT_WIDTH = LabelBlock.WIDTH - 1.5F;

    private final ItemRenderer itemRenderer;
    private final Font font;
    private final BlockRenderDispatcher blocks;

    public LabelRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
        this.font = context.getFont();
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(LabelBlockEntity label, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = label.getBlockState();
        if (!(state.getBlock() instanceof LabelBlock) || label.getLevel() == null) {
            return;
        }
        Direction out = LabelBlock.out(state);
        Direction in = out.getOpposite();
        float gap = (float) LabelBlock.gap(label.getLevel(), label.getBlockPos(), state);

        pose.pushPose();
        pose.translate(in.getStepX() * gap, in.getStepY() * gap, in.getStepZ() * gap);
        // The paper.
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                state, blocks.getBlockModel(state), 1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, RenderType.cutout());

        // Turn so +z points out of the paper and +y up the paper as it's read, with the origin in the middle of its face.
        pose.translate(0.5F, 0.5F, 0.5F);
        AttachFace face = state.getValue(LabelBlock.FACE);
        Direction facing = state.getValue(LabelBlock.FACING);
        switch (face) {
            case WALL -> pose.mulPose(Axis.YP.rotationDegrees(-out.toYRot()));
            case FLOOR -> {
                pose.mulPose(Axis.YP.rotationDegrees(-facing.getOpposite().toYRot()));
                pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            }
            case CEILING -> {
                // Looked up at from below, the near edge is the top.
                pose.mulPose(Axis.YP.rotationDegrees(-facing.getOpposite().toYRot()));
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
        }
        pose.translate(0.0F, 0.0F, -0.5F + (PAPER + LIFT) * PIXEL);
        pose.scale(PIXEL, PIXEL, PIXEL);
        drawFace(label, pose, buffers, light);
        pose.popPose();
    }

    private void drawFace(LabelBlockEntity label, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack icon = label.getIcon();
        Component writing = label.writing();
        DyeColor dye = label.getInk();
        int ink = dye == null ? INK : 0xFF000000 | dye.getTextColor();
        if (!icon.isEmpty()) {
            float size = writing == null ? 6.0F : 4.5F;
            float y = writing == null ? 0.0F : 1.4F;
            pose.pushPose();
            pose.translate(0.0F, y, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.scale(size, size, size * 0.05F);
            itemRenderer.renderStatic(icon, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, null, 0);
            pose.popPose();
        }
        if (writing != null) {
            drawWriting(pose, buffers, light, writing, icon.isEmpty() ? 0.0F : -2.4F, icon.isEmpty() ? 2 : 1, ink);
        }
    }

    /**
     * Writes {@code text} centred, with the middle of its lines at {@code y}: on up to {@code maxLines} lines, written smaller
     * to fit the paper's width, down to {@link #MIN_SHRINK}, then cut short with an ellipsis.
     */
    private void drawWriting(PoseStack pose, MultiBufferSource buffers, int light, Component text, float y, int maxLines, int color) {
        float room = TEXT_WIDTH / TEXT_SCALE;
        int width = font.width(text);
        float shrink = 1.0F;
        List<FormattedCharSequence> lines;
        if (width <= room || maxLines == 1) {
            shrink = Mth.clamp(room / Math.max(1, width), MIN_SHRINK, 1.0F);
            lines = font.split(text, (int) (room / shrink));
            if (lines.size() > 1) {
                lines = List.of(ellipsis(text, (int) (room / shrink)));
            }
        } else {
            // Two lines: shrink until it fits on two, or as small as it goes and cut the second short.
            shrink = Mth.clamp(room * 2.0F / width * 0.95F, MIN_SHRINK, 1.0F);
            lines = font.split(text, (int) (room / shrink));
            if (lines.size() > maxLines) {
                lines = List.of(lines.get(0), ellipsis(text, (int) (room / shrink), lines.get(0)));
            }
        }
        float scale = TEXT_SCALE * shrink;
        float lineHeight = 9.0F * scale;
        float top = y + lineHeight * lines.size() / 2.0F;
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            pose.pushPose();
            pose.translate(0.0F, top - i * lineHeight - 1.0F * scale, 0.02F);
            pose.scale(scale, -scale, scale);
            font.drawInBatch(line, -font.width(line) / 2.0F, 0.0F, color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET,
                    0, light);
            pose.popPose();
        }
    }

    /** {@code text} cut to fit {@code width} font units, with an ellipsis. */
    private FormattedCharSequence ellipsis(Component text, int width) {
        String plain = text.getString();
        if (font.width(plain) <= width) {
            return Component.literal(plain).withStyle(text.getStyle()).getVisualOrderText();
        }
        String cut = font.plainSubstrByWidth(plain, width - font.width("…")) + "…";
        return Component.literal(cut).withStyle(text.getStyle()).getVisualOrderText();
    }

    /** What's left of {@code text} after its first line, cut to fit {@code width} font units, with an ellipsis. */
    private FormattedCharSequence ellipsis(Component text, int width, FormattedCharSequence first) {
        StringBuilder firstText = new StringBuilder();
        first.accept((index, style, codePoint) -> {
            firstText.appendCodePoint(codePoint);
            return true;
        });
        String rest = text.getString().substring(Math.min(text.getString().length(), firstText.length())).stripLeading();
        return ellipsis(Component.literal(rest).withStyle(text.getStyle()), width);
    }
}
