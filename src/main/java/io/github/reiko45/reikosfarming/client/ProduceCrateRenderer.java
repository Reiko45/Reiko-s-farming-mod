package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlock;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Draws what a Produce Crate holds on its front: the item in the dark panel and the count on
 * the paper label below it. The crate itself is a normal block model.
 */
public class ProduceCrateRenderer implements BlockEntityRenderer<ProduceCrateBlockEntity> {
    /** Width of the item on the front, in blocks. */
    private static final int GOLD_STAR = 0xD89A00;
    private static final int SILVER_STAR = 0x8C949E;
    private static final int BRONZE_STAR = 0xA8642C;
    private static final float ITEM_SCALE = 0.45F;
    /** How far the item and the text sit in front of the face, so they do not flicker into it. */
    private static final float GAP = 0.01F;
    /** Matches the panel (rows 2 to 10) and label (rows 11 to 14) in produce_crate_front.png. */
    private static final float ITEM_Y = 0.125F;
    private static final float LABEL_Y = -0.28F;
    private static final float TEXT_SCALE = 0.0125F;
    private static final int TEXT_COLOR = 0x3B2A1A;

    private final ItemRenderer itemRenderer;
    private final Font font;

    public ProduceCrateRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
        this.font = context.getFont();
    }

    @Override
    public void render(ProduceCrateBlockEntity crate, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        BulkContents contents = crate.contents();
        Level level = crate.getLevel();
        if (contents.isEmpty() || level == null) {
            return;
        }
        Direction facing = crate.getBlockState().getValue(ProduceCrateBlock.FACING);
        // Light the label like the open space in front of the crate, not the inside of the block.
        int light = LevelRenderer.getLightColor(level, crate.getBlockPos().relative(facing));

        // The item, the same way an item frame draws it, but pressed flat against the crate.
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot())); // local -Z now points out of the front
        pose.translate(0.0F, ITEM_Y, -0.5F - GAP);
        pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE * 0.05F);
        ItemStack stack = contents.stack(1);
        itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, level,
                (int) crate.getBlockPos().asLong());
        pose.popPose();

        // The count, written on the label like the text on a sign.
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot())); // local +Z now points out of the front
        pose.translate(0.0F, LABEL_Y + font.lineHeight * TEXT_SCALE / 2.0F, 0.5F + GAP);
        pose.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
        // Quality produce gets a bronze, silver or gold star before the count.
        Quality quality = CropQuality.get(stack);
        MutableComponent text = Component.empty();
        if (quality != null) {
            text.append(Component.literal("\u2605 ").withColor(switch (quality) {
                case GOLD -> GOLD_STAR;
                case SILVER -> SILVER_STAR;
                case BRONZE -> BRONZE_STAR;
            }));
        }
        text.append(Integer.toString(contents.count()));
        font.drawInBatch(text, -font.width(text) / 2.0F, 0.0F, TEXT_COLOR, false, pose.last().pose(), buffers,
                Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }
}
