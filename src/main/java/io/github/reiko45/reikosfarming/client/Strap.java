package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/**
 * A strap or a line of a sled's harness, drawn as two crossed strips so that it shows from any angle. It's cut from a patch of the sled's
 * texture, {@code u}, {@code v}, {@code across} by {@code high} pixels of one {@code textureWidth} by {@code textureHeight}; and is
 * {@code width} blocks wide.
 */
record Strap(int u, int v, int across, int high, int textureWidth, int textureHeight, float width) {
    /** Draws it from {@code from} to {@code to}: one strip edge-up, and one lying flat. */
    void draw(PoseStack pose, VertexConsumer buffer, int light, Vec3 from, Vec3 to) {
        Vec3 along = to.subtract(from);
        if (along.lengthSqr() < 1.0E-4) {
            return;
        }
        Vec3 up = new Vec3(0.0, width / 2.0, 0.0);
        Vec3 flat = along.cross(new Vec3(0.0, 1.0, 0.0));
        flat = flat.lengthSqr() < 1.0E-6 ? new Vec3(width / 2.0, 0.0, 0.0) : flat.normalize().scale(width / 2.0);
        strip(pose, buffer, light, from, to, up, flat.normalize());
        strip(pose, buffer, light, from, to, flat, new Vec3(0.0, 1.0, 0.0));
    }

    private void strip(PoseStack pose, VertexConsumer buffer, int light, Vec3 from, Vec3 to, Vec3 half, Vec3 normal) {
        float u0 = (float) u / textureWidth;
        float u1 = (float) (u + across) / textureWidth;
        float v0 = (float) v / textureHeight;
        float v1 = (float) (v + high) / textureHeight;
        PoseStack.Pose last = pose.last();
        vertex(buffer, last, from.add(half), u0, v0, light, normal);
        vertex(buffer, last, from.subtract(half), u0, v1, light, normal);
        vertex(buffer, last, to.subtract(half), u1, v1, light, normal);
        vertex(buffer, last, to.add(half), u1, v0, light, normal);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 at, float u, float v, int light, Vec3 normal) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
