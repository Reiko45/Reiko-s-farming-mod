package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.pantry.PantryShelfBlock;
import io.github.reiko45.reikosfarming.pantry.PantryShelfBlockEntity;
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
 * Draws what's kept on a Pantry Shelf: three things on each board, standing up and facing out behind the rail. A stack that's
 * a quarter full shows a second one behind the first, and one that's three quarters full a third, so a full shelf of jam
 * looks like rows of jars. Cheese wheels and other blocks stand on the board as little blocks.
 */
public class PantryShelfRenderer implements BlockEntityRenderer<PantryShelfBlockEntity> {
    /** The size of a flat item (a jar, a bottle) on the shelf, and of a block (a cheese wheel). */
    private static final float ITEM_SCALE = 0.4F;
    private static final float BLOCK_SCALE = 0.6F;
    /** How far apart the three spots on a board are, sideways. */
    private static final float SPACING = 0.29F;
    /** The boards' tops: the upper one 9 sixteenths up, the lower one 2. */
    private static final float[] BOARD = {9.0F / 16.0F, 2.0F / 16.0F};
    /** How far out from the middle the front picture and the front block stand: a little way behind the rail. */
    private static final float FRONT_ITEM = 0.28F;
    private static final float FRONT_BLOCK = 0.19F;
    /** How far it is from there to the shelf's back. */
    private static final float ROOM_BEHIND = 0.68F;

    private final ItemRenderer itemRenderer;

    public PantryShelfRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    /** How many of a stack to draw: one, then a second at a quarter full and a third at three quarters. */
    public static int copies(ItemStack stack) {
        int max = Math.max(1, stack.getMaxStackSize());
        if (max == 1) {
            return 1;
        }
        int count = stack.getCount();
        return 1 + (count * 4 >= max ? 1 : 0) + (count * 4 >= max * 3 ? 1 : 0);
    }

    @Override
    public void render(PantryShelfBlockEntity shelf, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (shelf.getLevel() == null) {
            return;
        }
        Direction facing = shelf.getBlockState().getValue(PantryShelfBlock.FACING);
        Direction left = facing.getClockWise();
        int seed = (int) shelf.getBlockPos().asLong();
        for (int slot = 0; slot < PantryShelfBlockEntity.SLOTS; slot++) {
            ItemStack stack = shelf.items().get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int column = slot % PantryShelfBlockEntity.PER_BOARD;
            float side = (1 - column) * SPACING;
            BakedModel model = itemRenderer.getModel(stack, shelf.getLevel(), null, seed + slot);
            boolean block = ShownItems.isBlock(model);
            ShownItems.Room room = ShownItems.room(model);
            float scale = block ? BLOCK_SCALE : ITEM_SCALE;
            // A block's model is half a block tall at scale 1, and is drawn round its middle.
            float y = BOARD[slot / PantryShelfBlockEntity.PER_BOARD] + (block ? scale * 0.25F : 0.0F);
            // One stands behind the other with a little room between, as many as fit before the shelf's back.
            float behind = block ? 0.3F : Math.max(0.15F, room.depth() * scale + 0.03F);
            int copies = Math.min(copies(stack), block ? 2 : 1 + (int) ((ROOM_BEHIND - room.depth() * scale) / behind));
            for (int copy = copies - 1; copy >= 0; copy--) {
                // The back ones first: further in, and a little to one side. The front one stands just behind the rail, so
                // it can be seen from above on a shelf at your feet.
                float out = (block ? FRONT_BLOCK : FRONT_ITEM) - copy * behind;
                float shift = copy == 0 ? 0.0F : copy == 1 ? 0.03F : -0.03F;
                pose.pushPose();
                pose.translate(0.5F + left.getStepX() * (side + shift) + facing.getStepX() * out,
                        y,
                        0.5F + left.getStepZ() * (side + shift) + facing.getStepZ() * out);
                pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + (copy == 0 ? 0.0F : copy == 1 ? 8.0F : -8.0F)));
                if (block) {
                    pose.scale(scale, scale, scale);
                } else {
                    ShownItems.stand(pose, model, scale);
                }
                itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                        shelf.getLevel(), seed + slot * 3 + copy);
                pose.popPose();
            }
        }
    }
}
