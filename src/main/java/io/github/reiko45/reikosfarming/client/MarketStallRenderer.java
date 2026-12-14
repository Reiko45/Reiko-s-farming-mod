package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.market.MarketPrices;
import io.github.reiko45.reikosfarming.market.MarketStallBlock;
import io.github.reiko45.reikosfarming.market.MarketStallBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Draws what's on a Market Stall's counter: the goods on its three stepped rows, leaning back so they face the front, with a
 * paper price tag in front of each, written with what villagers pay (as cash with Reiko's Economy). The back row (the screen's
 * top row) is on the highest step. A stack a quarter full shows a second one behind the first, and one three quarters full a
 * third. Tags are only drawn for players within a few blocks, where they can be read.
 */
public class MarketStallRenderer implements BlockEntityRenderer<MarketStallBlockEntity> {
    /** Each step's front edge and top, from the front row back, in sixteenths. */
    private static final float[] STEP_FRONT = {1.0F, 6.0F, 11.0F};
    private static final float[] STEP_TOP = {11.0F, 12.5F, 14.0F};
    /** How far behind its step's front edge the goods stand, in sixteenths. */
    private static final float GOODS_BACK = 2.6F;
    /** How far apart the three spots in a row are, in blocks. */
    private static final float SPACING = 4.6F / 16.0F;
    private static final float ITEM_SCALE = 0.28F;
    private static final float BLOCK_SCALE = 0.5F;
    private static final float LEAN = 25.0F;
    /** Tags are drawn this far away and nearer, in blocks. */
    private static final double TAG_DISTANCE = 8.0;
    private static final float TAG_SCALE = 0.0075F;
    private static final float TAG_LEAN = 30.0F;
    private static final int TAG_PAPER = 0xFFF1E6C8;
    private static final int TAG_INK = 0xFF2A2018;
    /** How far in front of the paper the ink is drawn, in font units. */
    private static final float TAG_INK_LIFT = 1.0F;

    private final ItemRenderer itemRenderer;
    private final Font font;
    private final BlockEntityRenderDispatcher dispatcher;

    public MarketStallRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
        this.font = context.getFont();
        this.dispatcher = context.getBlockEntityRenderDispatcher();
    }

    @Override
    public void render(MarketStallBlockEntity stall, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (stall.getLevel() == null || !stall.getBlockState().hasProperty(MarketStallBlock.FACING)) {
            return;
        }
        Direction facing = stall.getBlockState().getValue(MarketStallBlock.FACING);
        Vec3 centre = Vec3.atCenterOf(stall.getBlockPos());
        boolean tags = dispatcher.camera != null && dispatcher.camera.getPosition().closerThan(centre, TAG_DISTANCE);
        int seed = (int) stall.getBlockPos().asLong();
        pose.pushPose();
        // From here on +Z points out of the front, and +X is to the right of someone looking at it.
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        for (int slot = 0; slot < MarketStallBlockEntity.GOODS; slot++) {
            ItemStack stack = stall.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int step = 2 - slot / 3;
            float x = (slot % 3 - 1) * SPACING;
            renderGoods(stall, stack, step, x, seed + slot * 3, pose, buffers, packedLight);
            int price = stall.shownPrice(slot);
            if (tags && price > 0) {
                renderTag(MarketPrices.format(price), step, x, pose, buffers, packedLight);
            }
        }
        pose.popPose();
    }

    private void renderGoods(MarketStallBlockEntity stall, ItemStack stack, int step, float x, int seed, PoseStack pose,
            MultiBufferSource buffers, int packedLight) {
        BakedModel model = itemRenderer.getModel(stack, stall.getLevel(), null, seed);
        boolean block = model.isGui3d();
        int copies = block ? 1 : PantryShelfRenderer.copies(stack);
        float y = STEP_TOP[step] / 16.0F;
        // The back ones first, a little further back each and to one side.
        for (int copy = copies - 1; copy >= 0; copy--) {
            float depth = (STEP_FRONT[step] + GOODS_BACK) / 16.0F + copy * 0.05F;
            float shift = copy == 0 ? 0.0F : copy == 1 ? 0.03F : -0.03F;
            pose.pushPose();
            pose.translate(x + shift, y, 0.5F - depth);
            pose.mulPose(Axis.YP.rotationDegrees(copy == 0 ? 0.0F : copy == 1 ? 7.0F : -7.0F));
            if (block) {
                pose.translate(0.0F, BLOCK_SCALE * 0.25F, -0.02F);
                pose.scale(BLOCK_SCALE, BLOCK_SCALE, BLOCK_SCALE);
            } else {
                pose.mulPose(Axis.XP.rotationDegrees(-LEAN));
                pose.translate(0.0F, ITEM_SCALE * 0.5F, 0.0F);
                pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            }
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    stall.getLevel(), seed + copy);
            pose.popPose();
        }
    }

    /** A paper tag with {@code price} on it, standing at the front of the step, leaning back. */
    private void renderTag(Component price, int step, float x, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        pose.translate(x, (STEP_TOP[step] + 0.9F) / 16.0F, 0.5F - (STEP_FRONT[step] + 0.6F) / 16.0F);
        pose.mulPose(Axis.XP.rotationDegrees(-TAG_LEAN));
        pose.scale(TAG_SCALE, -TAG_SCALE, TAG_SCALE);
        String text = price.getString();
        float left = -font.width(text) / 2.0F;
        // The paper first (a font draws its background in front of its own text, so the text here is lost behind it),
        font.drawInBatch(text, left, -4.0F, TAG_PAPER, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET,
                TAG_PAPER, packedLight);
        // then the ink, a hair in front of the paper.
        pose.translate(0.0F, 0.0F, TAG_INK_LIFT);
        font.drawInBatch(text, left, -4.0F, TAG_INK, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0,
                packedLight);
        pose.popPose();
    }
}
