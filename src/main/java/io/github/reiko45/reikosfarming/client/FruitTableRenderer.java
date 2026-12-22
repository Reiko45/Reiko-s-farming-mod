package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlock;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import java.util.List;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Draws the fruit laid out on a Fruit Table: a heap in each corner and one in the middle, higher the more there is of it. */
public class FruitTableRenderer implements BlockEntityRenderer<FruitTableBlockEntity> {
    /** Where the heaps are, in blocks from the table's corner. The first is in the middle. */
    private static final float[][] PLACES = {{0.5F, 0.5F}, {0.25F, 0.26F}, {0.75F, 0.25F}, {0.26F, 0.75F}, {0.74F, 0.75F}};
    /** The most pieces a heap is drawn with. */
    private static final int PIECES = 5;
    private static final float SIZE = 0.34F;

    private final ItemRenderer itemRenderer;

    public FruitTableRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(FruitTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = table.getLevel();
        if (level == null) {
            return;
        }
        int above = LevelRenderer.getLightColor(level, table.getBlockPos().above());
        List<ItemStack> heaps = table.heaps();
        for (int heap = 0; heap < heaps.size() && heap < PLACES.length; heap++) {
            ItemStack stack = heaps.get(heap);
            int pieces = stack.isEmpty() ? 0 : Math.min(PIECES, 1 + (stack.getCount() - 1) * PIECES / FruitTableBlockEntity.HEAP_SIZE);
            for (int piece = 0; piece < pieces; piece++) {
                // Three round the bottom, one across them, and one on top.
                float angle = heap * 40.0F + piece * 120.0F;
                float out = piece < 3 ? 0.075F : 0.0F;
                pose.pushPose();
                pose.translate(PLACES[heap][0], FruitTableBlock.TOP + 0.03F + (piece < 3 ? piece * 0.012F : 0.05F + (piece - 3) * 0.03F), PLACES[heap][1]);
                pose.mulPose(Axis.YP.rotationDegrees(angle));
                pose.translate(out, 0.0F, 0.0F);
                pose.mulPose(Axis.XP.rotationDegrees(piece < 3 ? 72.0F : 86.0F));
                pose.scale(SIZE, SIZE, SIZE);
                itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, above, OverlayTexture.NO_OVERLAY, pose, buffers, level,
                        (int) table.getBlockPos().asLong() + heap);
                pose.popPose();
            }
        }
    }
}
