package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.cocktail.BarCounterBlock;
import io.github.reiko45.reikosfarming.cocktail.BarCounterBlockEntity;
import java.util.List;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Draws what's on a Bar Counter: the ingredients standing in a row across the middle, the garnish in the bartender's right
 * corner, ice in the bucket in the left corner, and the cocktail mixed last as a row of glasses on the customers' side.
 */
public class BarCounterRenderer implements BlockEntityRenderer<BarCounterBlockEntity> {
    private static final float INGREDIENT_SCALE = 0.34F;
    private static final float GLASS_SCALE = 0.4F;
    private static final float GARNISH_SCALE = 0.26F;
    private static final float ICE_SCALE = 0.16F;
    /** The counter top, and the bottom of the ice bucket. */
    private static final float TOP = 1.0F;
    private static final float BUCKET_FLOOR = TOP + 0.5F / 16.0F;
    /** The four spots on the board, across (positive toward the bartender's left). */
    private static final float[] BOARD = {0.3F, 0.1F, -0.1F, -0.3F};
    /** The spots for up to three glasses on the customers' side. */
    private static final float[] GLASSES = {0.24F, 0.0F, -0.24F};

    private final ItemRenderer itemRenderer;

    public BarCounterRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(BarCounterBlockEntity counter, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        Level level = counter.getLevel();
        if (level == null) {
            return;
        }
        // The counter is a solid block, so it's dark inside: light what's on it as the air above it is lit.
        packedLight = LevelRenderer.getLightColor(level, counter.getBlockPos().above());
        Direction facing = counter.getBlockState().getValue(BarCounterBlock.FACING);
        int seed = (int) counter.getBlockPos().asLong();
        List<ItemStack> on = counter.ingredients();
        for (int i = 0; i < on.size(); i++) {
            standing(on.get(i), facing, BOARD[i], 0.08F, INGREDIENT_SCALE, i * 7.0F - 10.0F, level, pose, buffers, packedLight, seed + i);
        }
        if (!counter.getGarnish().isEmpty()) {
            standing(counter.getGarnish(), facing, -0.3F, 0.3F, GARNISH_SCALE, 25.0F, level, pose, buffers, packedLight, seed + 5);
        }
        ItemStack mixed = counter.getMixed();
        int glasses = Math.min(GLASSES.length, mixed.getCount());
        for (int i = 0; i < glasses; i++) {
            standing(mixed, facing, GLASSES[i], -0.24F, GLASS_SCALE, 180.0F, level, pose, buffers, packedLight, seed + 10 + i);
        }
        if (counter.getIce() > 0) {
            // A few cubes in the bucket: block items are drawn as small cubes.
            Direction left = facing.getClockWise();
            float[][] cubes = {{0.31F, 0.31F}, {0.36F, 0.36F}, {0.3F, 0.38F}};
            int shown = counter.getIce() >= 8 ? 3 : counter.getIce() >= 3 ? 2 : 1;
            for (int i = 0; i < shown; i++) {
                pose.pushPose();
                pose.translate(0.5F + left.getStepX() * cubes[i][0] + facing.getStepX() * cubes[i][1], BUCKET_FLOOR + ICE_SCALE * 0.25F
                        + i * 0.02F, 0.5F + left.getStepZ() * cubes[i][0] + facing.getStepZ() * cubes[i][1]);
                pose.mulPose(Axis.YP.rotationDegrees(i * 33.0F));
                pose.scale(ICE_SCALE, ICE_SCALE, ICE_SCALE);
                itemRenderer.renderStatic(new ItemStack(Items.ICE), ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose,
                        buffers, level, seed + 20 + i);
                pose.popPose();
            }
        }
    }

    /**
     * Draws {@code stack} standing on the counter top, {@code side} across (toward the bartender's left) and {@code out} toward
     * the bartender, facing them, turned {@code turn} degrees.
     */
    private void standing(ItemStack stack, Direction facing, float side, float out, float scale, float turn, Level level, PoseStack pose,
            MultiBufferSource buffers, int light, int seed) {
        Direction left = facing.getClockWise();
        BakedModel model = itemRenderer.getModel(stack, level, null, seed);
        boolean block = ShownItems.isBlock(model);
        float y = TOP + (block ? scale * 0.25F : 0.0F);
        pose.pushPose();
        pose.translate(0.5F + left.getStepX() * side + facing.getStepX() * out, y, 0.5F + left.getStepZ() * side + facing.getStepZ() * out);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + turn));
        if (block) {
            pose.scale(scale, scale, scale);
        } else {
            ShownItems.standInMiddle(pose, model, scale);
        }
        itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, level, seed);
        pose.popPose();
    }
}
