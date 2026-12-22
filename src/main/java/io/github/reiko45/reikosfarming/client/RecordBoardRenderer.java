package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.gamefish.ClientFishRecords;
import io.github.reiko45.reikosfarming.gamefish.FishRecords;
import io.github.reiko45.reikosfarming.gamefish.FishRecordsPayload;
import io.github.reiko45.reikosfarming.gamefish.FishSize;
import io.github.reiko45.reikosfarming.gamefish.RecordBoardBlock;
import io.github.reiko45.reikosfarming.gamefish.RecordBoardBlockEntity;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** What's chalked on a Fishing Record Board: a line for each fish, with what the biggest weighed and who caught it. */
public class RecordBoardRenderer implements BlockEntityRenderer<RecordBoardBlockEntity> {
    /** A line of writing for every pixel this many blocks: a letter is seven of them high. */
    private static final float PIXEL = 1.0F / 78.0F;
    /** The slate, from its top left corner, in those pixels: 24 of the board's own by 19 of them, under its carved top. */
    private static final float LEFT = -58.0F;
    private static final float RIGHT = 58.0F;
    private static final float TOP = -42.0F;
    private static final float BOTTOM = 61.0F;
    private static final float FACE = 1.56F / 16.0F;
    private static final int CHALK = 0xFFF1EFE2;
    private static final int GOLD = 0xFFFFD66B;
    private static final int FAINT = 0xFF8F9A90;

    private final Font font;
    private final ItemRenderer items;

    public RecordBoardRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
        items = context.getItemRenderer();
    }

    @Override
    public void render(RecordBoardBlockEntity board, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction facing = board.getBlockState().getValue(RecordBoardBlock.FACING);
        List<Item> kinds = FishRecords.kinds();
        if (kinds.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        // The middle of all four blocks, on the face of the slate, with y going down like on a page.
        pose.translate(0.5F, 0.5F, -0.5F + FACE);
        pose.scale(PIXEL, -PIXEL, PIXEL);
        float step = Math.min(11.0F, (BOTTOM - TOP) / kinds.size());
        float size = step / 11.0F;
        for (int row = 0; row < kinds.size(); row++) {
            Item fish = kinds.get(row);
            float y = TOP + step * (row + 0.5F);
            icon(pose, buffers, fish, LEFT + 5.0F, y, step * 1.05F, board, light);
            FishRecordsPayload.Row record = ClientFishRecords.of(fish);
            if (record == null) {
                write(pose, buffers, Component.translatable("block.reikosfarming.fishing_record_board.none"), LEFT + 14.0F, y, size * 0.85F, 90.0F, false, FAINT, light);
                continue;
            }
            FishSize kind = FishSize.of(fish);
            boolean trophy = kind != null && kind.isTrophy(record.record().weight());
            write(pose, buffers, FishSize.shown(record.record().weight()), LEFT + 14.0F, y, size, 42.0F, false, trophy ? GOLD : CHALK, light);
            write(pose, buffers, Component.literal(record.record().angler()), RIGHT, y, size, 56.0F, true, CHALK, light);
        }
        pose.popPose();
    }

    /** {@code text} from {@code x} on, or up to it, squeezed into {@code room} if it has to be. */
    private void write(PoseStack pose, MultiBufferSource buffers, Component text, float x, float y, float size, float room, boolean upTo, int colour, int light) {
        int width = Math.max(1, font.width(text));
        float fits = Math.min(size, room / width);
        pose.pushPose();
        pose.translate(upTo ? x - width * fits : x, y - 3.5F * fits, 0.0F);
        pose.scale(fits, fits, fits);
        font.drawInBatch(text, 0.0F, 0.0F, colour, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }

    private void icon(PoseStack pose, MultiBufferSource buffers, Item fish, float x, float y, float size, RecordBoardBlockEntity board, int light) {
        pose.pushPose();
        pose.translate(x, y, 0.35F);
        // Flat on the board, and lit as it is.
        pose.scale(size, -size, 0.6F);
        items.renderStatic(new ItemStack(fish), ItemDisplayContext.GUI, light, OverlayTexture.NO_OVERLAY, pose, buffers, board.getLevel(), 0);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(RecordBoardBlockEntity board) {
        return AABB.encapsulatingFullBlocks(board.getBlockPos(), RecordBoardBlock.quarterAt(board.getBlockState(), board.getBlockPos(), RecordBoardBlock.Quarter.UPPER_RIGHT));
    }

    @Override
    public int getViewDistance() {
        return 40;
    }
}
