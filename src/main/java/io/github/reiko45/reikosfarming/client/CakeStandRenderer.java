package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.cake.CakeDecor;
import io.github.reiko45.reikosfarming.cake.CakeItem;
import io.github.reiko45.reikosfarming.cake.CakeStandBlock;
import io.github.reiko45.reikosfarming.cake.CakeStandBlockEntity;
import io.github.reiko45.reikosfarming.cake.LayerCakeBlock;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws the cake on a Cake Stand: its own block model, a little smaller, sitting on the plate under the dome, with the slices cut
 * from it gone. A layer cake is drawn in its frosting, sponge and piping colours.
 */
public class CakeStandRenderer implements BlockEntityRenderer<CakeStandBlockEntity> {
    /** How big the cake is drawn on the plate, as a share of a cake set down. */
    private static final float SCALE = 0.7F;
    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private final BlockRenderDispatcher blocks;

    public CakeStandRenderer(BlockEntityRendererProvider.Context context) {
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(CakeStandBlockEntity stand, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack cake = stand.cake();
        if (cake.isEmpty() || !(cake.getItem() instanceof BlockItem item)) {
            return;
        }
        CakeDecor decor = item instanceof CakeItem cakeItem && cakeItem.decorated() ? CakeItem.decorOf(cake) : null;
        BlockState state = state(item, stand.bites(), decor);
        pose.pushPose();
        pose.translate(0.5, CakeStandBlock.PLATE_TOP / 16.0, 0.5);
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-0.5, 0.0, -0.5);
        BakedModel model = blocks.getBlockModel(state);
        VertexConsumer consumer = buffers.getBuffer(RenderType.cutout());
        RandomSource random = RandomSource.create(42L);
        for (Direction side : SIDES) {
            random.setSeed(42L);
            for (BakedQuad quad : model.getQuads(state, side, random, ModelData.EMPTY, null)) {
                int color = quad.isTinted() && decor != null ? CakeClient.cakeTint(decor, quad.getTintIndex()) : 0xFFFFFF;
                consumer.putBulkData(pose.last(), quad, ((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F,
                        (color & 0xFF) / 255.0F, 1.0F, light, overlay);
            }
        }
        pose.popPose();
    }

    /** The cake's block, with {@code bites} slices gone and, for a layer cake, its piping and sprinkles showing. */
    private static BlockState state(BlockItem item, int bites, @Nullable CakeDecor decor) {
        BlockState state = item.getBlock().defaultBlockState();
        if (state.hasProperty(CakeBlock.BITES)) {
            state = state.setValue(CakeBlock.BITES, Math.max(0, Math.min(bites, CakeBlock.MAX_BITES)));
        }
        if (decor != null && state.hasProperty(LayerCakeBlock.SPRINKLES)) {
            state = state.setValue(LayerCakeBlock.SPRINKLES, decor.sprinkles()).setValue(LayerCakeBlock.TRIM, decor.trim().isPresent());
        }
        return state;
    }
}
