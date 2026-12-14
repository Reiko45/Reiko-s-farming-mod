package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/**
 * Draws whatever's drawn through it faded, the way a flower looks once it's pressed and dried: its colours warmed towards
 * sepia, and a little see-through so the paper under it shows.
 */
public final class FadedBuffers implements MultiBufferSource {
    private static final float RED = 0.93F;
    private static final float GREEN = 0.84F;
    private static final float BLUE = 0.70F;
    private static final float ALPHA = 0.9F;

    private final MultiBufferSource buffers;

    public FadedBuffers(MultiBufferSource buffers) {
        this.buffers = buffers;
    }

    @Override
    public VertexConsumer getBuffer(RenderType renderType) {
        return new Faded(buffers.getBuffer(renderType));
    }

    private static int fade(int color) {
        int alpha = Math.round((color >>> 24) * ALPHA);
        int red = Math.round(((color >> 16) & 0xFF) * RED);
        int green = Math.round(((color >> 8) & 0xFF) * GREEN);
        int blue = Math.round((color & 0xFF) * BLUE);
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    private record Faded(VertexConsumer delegate) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            delegate.setColor(Math.round(red * RED), Math.round(green * GREEN), Math.round(blue * BLUE), Math.round(alpha * ALPHA));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            delegate.setNormal(normalX, normalY, normalZ);
            return this;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int packedOverlay, int packedLight, float normalX,
                float normalY, float normalZ) {
            delegate.addVertex(x, y, z, fade(color), u, v, packedOverlay, packedLight, normalX, normalY, normalZ);
        }
    }
}
