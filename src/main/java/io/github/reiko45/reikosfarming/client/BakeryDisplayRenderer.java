package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.bakeshop.BakeryCounterBlockEntity;
import io.github.reiko45.reikosfarming.bakeshop.BakeryDisplayBlock;
import io.github.reiko45.reikosfarming.bakeshop.BakeryDisplayBlockEntity;
import io.github.reiko45.reikosfarming.bakeshop.BreadShelfBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what's on a Bread Shelf or in a Bakery Counter: loaves, pies and pastries leaning back in rows, so they face whoever's
 * looking at the front. A stack a quarter full shows a second one behind the first, and (in a counter) one three quarters full
 * a third.
 *
 * <ul>
 *   <li>On a Bread Shelf they lean on its two boards, which slope up toward the back, the upper board's three spots first.</li>
 *   <li>In a Bakery Counter they stand in two rows under the glass: the back row on the raised step, the front row on the
 *       floor of the case.</li>
 * </ul>
 */
public class BakeryDisplayRenderer<T extends BakeryDisplayBlockEntity> implements BlockEntityRenderer<T> {
    /** How steeply a Bread Shelf's boards slope, as the rise for each block of depth: tan 22.5. */
    private static final float SHELF_SLOPE = 0.4142F;

    /**
     * Where a row's things stand, and how big they are: {@code spacing} apart sideways, at most {@code maxCopies} deep, so they
     * stay between the sides (and, on a shelf, under the top).
     */
    private record Row(float baseY, float slope, float depth, float step, float lean, float itemScale, float blockScale,
                       float spacing, int maxCopies) {
        /** The height of the row's floor {@code depth} blocks back from the front. */
        float floorAt(float depth) {
            return baseY + (depth - this.depth) * slope;
        }
    }

    /** A Bread Shelf's boards: the upper one's top 10 sixteenths up where the loaves stand, the lower one's 3. */
    private static final Row[] SHELF_ROWS = {
            new Row(9.9F / 16.0F, SHELF_SLOPE, 0.16F, 0.15F, 45.0F, 0.35F, 0.36F, 0.255F, 2),
            new Row(2.9F / 16.0F, SHELF_SLOPE, 0.16F, 0.15F, 45.0F, 0.35F, 0.36F, 0.255F, 2)};
    /** A Bakery Counter's rows: the back one on the step 10 sixteenths up, the front one on the floor of the case at 8. */
    private static final Row[] COUNTER_ROWS = {
            new Row(10.0F / 16.0F, 0.0F, 0.68F, 0.1F, 20.0F, 0.3F, 0.28F, 0.26F, 3),
            new Row(8.0F / 16.0F, 0.0F, 0.2F, 0.1F, 20.0F, 0.3F, 0.28F, 0.26F, 3)};

    private final ItemRenderer itemRenderer;
    private final Row[] rows;

    private BakeryDisplayRenderer(BlockEntityRendererProvider.Context context, Row[] rows) {
        this.itemRenderer = context.getItemRenderer();
        this.rows = rows;
    }

    public static BakeryDisplayRenderer<BreadShelfBlockEntity> shelf(BlockEntityRendererProvider.Context context) {
        return new BakeryDisplayRenderer<>(context, SHELF_ROWS);
    }

    public static BakeryDisplayRenderer<BakeryCounterBlockEntity> counter(BlockEntityRendererProvider.Context context) {
        return new BakeryDisplayRenderer<>(context, COUNTER_ROWS);
    }

    @Override
    public void render(T display, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (display.getLevel() == null) {
            return;
        }
        Direction facing = display.getBlockState().getValue(BakeryDisplayBlock.FACING);
        Direction left = facing.getClockWise();
        int seed = (int) display.getBlockPos().asLong();
        for (int slot = 0; slot < BakeryDisplayBlockEntity.SLOTS; slot++) {
            ItemStack stack = display.items().get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            Row row = rows[slot / BakeryDisplayBlockEntity.PER_ROW];
            float side = (1 - slot % BakeryDisplayBlockEntity.PER_ROW) * row.spacing();
            BakedModel model = itemRenderer.getModel(stack, display.getLevel(), null, seed + slot);
            boolean block = model.isGui3d();
            int copies = block ? 1 : Math.min(row.maxCopies(), PantryShelfRenderer.copies(stack));
            // The back ones first, a step further back each (and up the slope, on a shelf), and a little to one side.
            for (int copy = copies - 1; copy >= 0; copy--) {
                float depth = row.depth() + copy * row.step();
                float shift = copy == 0 ? 0.0F : copy == 1 ? 0.035F : -0.035F;
                float out = 0.5F - depth;
                pose.pushPose();
                pose.translate(0.5F + left.getStepX() * (side + shift) + facing.getStepX() * out,
                        row.floorAt(depth),
                        0.5F + left.getStepZ() * (side + shift) + facing.getStepZ() * out);
                pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + (copy == 0 ? 0.0F : copy == 1 ? 6.0F : -6.0F)));
                if (block) {
                    // A cake sits on the board, tipped back with it.
                    pose.mulPose(Axis.XP.rotationDegrees(-(float) Math.toDegrees(Math.atan(row.slope()))));
                    pose.translate(0.0F, row.blockScale() * 0.25F, 0.0F);
                    pose.scale(row.blockScale(), row.blockScale(), row.blockScale());
                } else {
                    // A loaf stands on its edge, leaning back.
                    pose.mulPose(Axis.XP.rotationDegrees(-row.lean()));
                    pose.translate(0.0F, row.itemScale() * 0.5F, 0.0F);
                    pose.scale(row.itemScale(), row.itemScale(), row.itemScale());
                }
                itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                        display.getLevel(), seed + slot * 3 + copy);
                pose.popPose();
            }
        }
    }
}
