package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.harvestdecor.CarvedPumpkinBlock;
import io.github.reiko45.reikosfarming.harvestdecor.CarvedPumpkinBlockEntity;
import io.github.reiko45.reikosfarming.harvestdecor.CarvedPumpkinItem;
import io.github.reiko45.reikosfarming.harvestdecor.Carving;
import io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor;
import io.github.reiko45.reikosfarming.harvestdecor.PumpkinLight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws the face carved in a Carved Pumpkin over its front: each cut a square of the pumpkin's dark inside, or, lit, of its glow
 * (bright where the light shines straight out, warmer at the cut edges, the way the game's own jack o'lantern looks). Its item is
 * drawn the same way ({@link Item}).
 */
public class CarvedPumpkinRenderer implements BlockEntityRenderer<CarvedPumpkinBlockEntity> {
    /** The colours of a cut, a row of 16 pixels each: dark inside, its shadowed edge, then a flame's and a soul flame's glow. */
    public static final ResourceLocation TEXTURE = ReikosFarming.id("textures/block/pumpkin_carving.png");
    /** Rows of the texture: the inside, unlit, and its left edge; a flame's centre, edge and left edge; the same for a soul flame. */
    private static final int DARK = 0;
    private static final int DARK_EDGE = 1;
    private static final int FLAME = 2;
    private static final int FLAME_EDGE = 3;
    private static final int FLAME_LEFT = 4;
    private static final int SOUL = 5;
    private static final int SOUL_EDGE = 6;
    private static final int SOUL_LEFT = 7;
    private static final float ROWS = 8.0F;
    /** Just in front of the pumpkin's face. */
    private static final float OUT = -0.0015F;

    public CarvedPumpkinRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CarvedPumpkinBlockEntity pumpkin, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        BlockState state = pumpkin.getBlockState();
        if (!state.hasProperty(CarvedPumpkinBlock.FACING) || pumpkin.carving().isEmpty()) {
            return;
        }
        Direction facing = state.getValue(CarvedPumpkinBlock.FACING);
        // The pumpkin is solid, so the light to draw its face in is the light in front of it.
        int light = pumpkin.getLevel() == null ? packedLight
                : LevelRenderer.getLightColor(pumpkin.getLevel(), pumpkin.getBlockPos().relative(facing));
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        pose.translate(-0.5F, -0.5F, -0.5F);
        drawFace(pumpkin.carving(), state.getValue(CarvedPumpkinBlock.LIGHT), pose, buffers, light, packedOverlay);
        pose.popPose();
    }

    /** Draws {@code carving} on the north face of a block at the pose's origin, lit by {@code light} unless it glows. */
    public static void drawFace(Carving carving, PumpkinLight glow, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose last = pose.last();
        int cellLight = glow.isLit() ? LightTexture.FULL_BRIGHT : light;
        for (int y = 0; y < Carving.SIZE; y++) {
            for (int x = 0; x < Carving.SIZE; x++) {
                if (!carving.isCut(x, y)) {
                    continue;
                }
                int row = row(carving, x, y, glow);
                int px = x + 1;
                int py = y + 1;
                float u0 = px / 16.0F;
                float u1 = (px + 1) / 16.0F;
                float v0 = (row * 16 + py) / (16.0F * ROWS);
                float v1 = (row * 16 + py + 1) / (16.0F * ROWS);
                // Facing north, the viewer's left is east: the face's columns run from x = 1 down to x = 0.
                float left = 1.0F - px / 16.0F;
                float right = 1.0F - (px + 1) / 16.0F;
                float top = 1.0F - py / 16.0F;
                float bottom = 1.0F - (py + 1) / 16.0F;
                vertex(buffer, last, left, bottom, u0, v1, cellLight, overlay);
                vertex(buffer, last, right, bottom, u1, v1, cellLight, overlay);
                vertex(buffer, last, right, top, u1, v0, cellLight, overlay);
                vertex(buffer, last, left, top, u0, v0, cellLight, overlay);
            }
        }
    }

    /** Which colour a cut is: its left edge shaded, its other edges warmer than its centre when lit. */
    private static int row(Carving carving, int x, int y, PumpkinLight glow) {
        boolean leftEdge = !carving.isCut(x - 1, y);
        if (!glow.isLit()) {
            return leftEdge ? DARK_EDGE : DARK;
        }
        boolean edge = !carving.isCut(x + 1, y) || !carving.isCut(x, y - 1) || !carving.isCut(x, y + 1);
        boolean soul = glow == PumpkinLight.SOUL;
        if (leftEdge) {
            return soul ? SOUL_LEFT : FLAME_LEFT;
        }
        if (edge) {
            return soul ? SOUL_EDGE : FLAME_EDGE;
        }
        return soul ? SOUL : FLAME;
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v, int light, int overlay) {
        buffer.addVertex(pose, x, y, OUT).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 0.0F, -1.0F);
    }

    /** A Carved Pumpkin item: the pumpkin, lit or not, with its face. */
    public static class Item extends BlockEntityWithoutLevelRenderer {
        public Item() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light,
                int overlay) {
            PumpkinLight glow = CarvedPumpkinItem.light(stack);
            BlockState state = HarvestDecor.CARVED_PUMPKIN.get().defaultBlockState().setValue(CarvedPumpkinBlock.LIGHT, glow);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, overlay, ModelData.EMPTY, null);
            drawFace(stack.getOrDefault(HarvestDecor.CARVING.get(), Carving.EMPTY), glow, pose, buffers, light, overlay);
        }
    }
}
