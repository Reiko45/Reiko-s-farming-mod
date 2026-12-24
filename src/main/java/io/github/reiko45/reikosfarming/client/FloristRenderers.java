package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.florist.FloristBenchBlockEntity;
import io.github.reiko45.reikosfarming.florist.FlowerFrameBlockEntity;
import io.github.reiko45.reikosfarming.florist.FlowerVaseBlockEntity;
import io.github.reiko45.reikosfarming.florist.PressedFlowerItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** What's drawn on top of the florist's blocks: flowers laid on the bench, a bouquet in a vase, and pressed flowers in a frame. */
public final class FloristRenderers {
    private FloristRenderers() {
    }

    /** Turns the pose so its +z points the way {@code facing} does, about the middle of the block. */
    private static void face(PoseStack pose, Direction facing) {
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
    }

    /**
     * The flowers laid on a Florist's Bench, in a fan on its top: their stems together at the front, where they'll be tied, and
     * their heads spread out towards the back.
     */
    public static class Bench implements BlockEntityRenderer<FloristBenchBlockEntity> {
        private static final float SCALE = 0.6F;
        private static final float TOP = 14.0F / 16.0F;
        /** How far the heads lean up off the table, resting on the stack of paper behind them. */
        private static final float LEAN_DEGREES = 28.0F;
        private static final float FAN_DEGREES = 16.0F;

        private final ItemRenderer itemRenderer;

        public Bench(BlockEntityRendererProvider.Context context) {
            this.itemRenderer = context.getItemRenderer();
        }

        @Override
        public void render(FloristBenchBlockEntity bench, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            int count = bench.count();
            if (count == 0 || bench.getLevel() == null) {
                return;
            }
            pose.pushPose();
            face(pose, bench.getBlockState().getValue(HorizontalDirectionalBlock.FACING));
            // Where the stems meet: a little in front of the middle of the top.
            pose.translate(0.0F, TOP - 0.5F, 0.22F);
            for (int i = 0; i < count; i++) {
                ItemStack flower = bench.flowers().get(i);
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees((i - (count - 1) / 2.0F) * FAN_DEGREES));
                pose.translate(0.0F, 0.004F + 0.003F * i, -0.18F);
                // Lying face up, head towards the back, leaning up a little so they can be seen across the room.
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                pose.mulPose(Axis.XP.rotationDegrees(90.0F - LEAN_DEGREES));
                pose.scale(SCALE, SCALE, SCALE);
                itemRenderer.renderStatic(flower, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                        bench.getLevel(), (int) bench.getBlockPos().asLong() + i);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    /** A bouquet, or a single flower, standing in a Flower Vase: a flat picture is drawn twice, crossed, so it looks full from every side. */
    public static class Vase implements BlockEntityRenderer<FlowerVaseBlockEntity> {
        private static final float SCALE = 0.8F;
        private static final float FOOT = 0.58F;

        private final ItemRenderer itemRenderer;

        public Vase(BlockEntityRendererProvider.Context context) {
            this.itemRenderer = context.getItemRenderer();
        }

        @Override
        public void render(FlowerVaseBlockEntity vase, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            ItemStack flowers = vase.getFlowers();
            if (flowers.isEmpty() || vase.getLevel() == null) {
                return;
            }
            BakedModel model = itemRenderer.getModel(flowers, vase.getLevel(), null, 0);
            for (int i = 0; i < (model.isGui3d() ? 1 : 2); i++) {
                pose.pushPose();
                pose.translate(0.5F, FOOT, 0.5F);
                pose.mulPose(Axis.YP.rotationDegrees(45.0F + 90.0F * i));
                ShownItems.standInMiddle(pose, model, SCALE);
                itemRenderer.renderStatic(flowers, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                        vase.getLevel(), (int) vase.getBlockPos().asLong() + i);
                pose.popPose();
            }
        }
    }

    /** Up to three Pressed Flowers on the paper of a Flower Frame: one in the middle, two side by side, or three in a triangle. */
    public static class Frame implements BlockEntityRenderer<FlowerFrameBlockEntity> {
        /** How far in front of the middle of the block the paper is, towards the wall: the frame hangs on the back. */
        private static final float PAPER = -7.5F / 16.0F;
        private static final float[][][] LAYOUTS = {
                {{0.0F, 0.0F, 0.0F, 0.62F}},
                {{-0.18F, 0.02F, 12.0F, 0.44F}, {0.18F, -0.02F, -10.0F, 0.44F}},
                {{-0.19F, -0.13F, 14.0F, 0.38F}, {0.19F, -0.13F, -12.0F, 0.38F}, {0.0F, 0.15F, 3.0F, 0.38F}}};

        public Frame(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(FlowerFrameBlockEntity frame, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            int count = frame.count();
            if (count == 0 || frame.getLevel() == null) {
                return;
            }
            pose.pushPose();
            face(pose, frame.getBlockState().getValue(HorizontalDirectionalBlock.FACING));
            // The pose's +z points out of the wall; the paper's at the back, the flowers just in front of it.
            float[][] layout = LAYOUTS[count - 1];
            for (int i = 0; i < count; i++) {
                float[] spot = layout[i];
                pose.pushPose();
                pose.translate(spot[0], spot[1], PAPER + 0.005F + 0.002F * i);
                pose.mulPose(Axis.ZP.rotationDegrees(spot[2]));
                pose.scale(spot[3], spot[3], 0.06F);
                PressedFlowerRenderer.renderFlower(new ItemStack(PressedFlowerItem.flowerOf(frame.flowers().get(i))), pose, buffers, light,
                        OverlayTexture.NO_OVERLAY, frame.getLevel());
                pose.popPose();
            }
            pose.popPose();
        }
    }
}
