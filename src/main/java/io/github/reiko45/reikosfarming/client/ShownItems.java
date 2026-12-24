package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import org.joml.Vector3f;

/**
 * Puts items on the mod's shelves, counters, hooks and heaps. The mod's own items are 3D and as thick, wide and tall as the thing
 * they are, while other mods' may be flat pictures, so where one stands or hangs is worked out from its model.
 */
public final class ShownItems {
    /**
     * An item lying down: drawn in place of {@link ItemDisplayContext#FIXED} once the pose is tipped back a quarter turn, face up.
     * What stands on a foot of its own (a jar, a bowl, a sack) stands up here instead; its model has a {@code reikosfarming:lying}
     * display for that. Anything without one lies as it hangs in a frame.
     */
    public static final ItemDisplayContext LYING = ItemDisplayContext.valueOf("REIKOSFARMING_LYING");
    private static final float HALF_PICTURE = 0.5F / 16.0F;
    private static final Room PICTURE = new Room(-0.5F, 0.5F, -HALF_PICTURE, HALF_PICTURE);
    private static final Map<BakedModel, Room> ROOMS = new WeakHashMap<>();

    /**
     * The room an item takes up as {@link ItemDisplayContext#FIXED} draws it at size 1, in blocks from the middle of its place: from
     * its foot up to its top, and from its front (toward -z) back.
     */
    public record Room(float foot, float top, float front, float back) {
        public float depth() {
            return back - front;
        }

        float middle() {
            return (front + back) / 2.0F;
        }
    }

    private ShownItems() {
    }

    /** Whether it's a block's model (half a block big when it's drawn FIXED), and not an item's, whether flat or 3D. */
    public static boolean isBlock(BakedModel model) {
        return model.isGui3d() && model.usesBlockLight();
    }

    public static Room room(BakedModel model) {
        return ROOMS.computeIfAbsent(model, ShownItems::measure);
    }

    /** Stands an item on the pose's spot at {@code scale}, looking toward +z, its front where a flat picture's would be. */
    public static void stand(PoseStack pose, BakedModel model, float scale) {
        Room room = room(model);
        place(pose, -room.foot(), -HALF_PICTURE - room.front(), scale);
    }

    /** Stands an item on the pose's spot at {@code scale}, looking toward +z, its middle over the spot. */
    public static void standInMiddle(PoseStack pose, BakedModel model, float scale) {
        Room room = room(model);
        place(pose, -room.foot(), -room.middle(), scale);
    }

    /** Hangs an item by its top from the pose's spot at {@code scale}, looking toward +z. */
    public static void hang(PoseStack pose, BakedModel model, float scale) {
        Room room = room(model);
        place(pose, -room.top(), -room.middle(), scale);
    }

    /** Hangs an item head down, its foot at the pose's spot, at {@code scale}, looking toward +z. */
    public static void hangUpsideDown(PoseStack pose, BakedModel model, float scale) {
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        standInMiddle(pose, model, scale);
    }

    private static void place(PoseStack pose, float up, float back, float scale) {
        pose.mulPose(Axis.YP.rotationDegrees(180.0F)); // FIXED shows the front toward -z
        pose.scale(scale, scale, scale);
        pose.translate(0.0F, up, back);
    }

    private static Room measure(BakedModel model) {
        if (model.isCustomRenderer()) {
            return PICTURE;
        }
        PoseStack pose = new PoseStack();
        model.getTransforms().getTransform(ItemDisplayContext.FIXED).apply(false, pose);
        pose.translate(-0.5F, -0.5F, -0.5F);
        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, random));
        for (Direction side : Direction.values()) {
            quads.addAll(model.getQuads(null, side, random));
        }
        Vector3f low = new Vector3f(Float.MAX_VALUE);
        Vector3f high = new Vector3f(-Float.MAX_VALUE);
        Vector3f corner = new Vector3f();
        for (BakedQuad quad : quads) {
            int[] vertices = quad.getVertices();
            for (int i = 0; i < vertices.length; i += IQuadTransformer.STRIDE) {
                int at = i + IQuadTransformer.POSITION;
                pose.last().pose().transformPosition(Float.intBitsToFloat(vertices[at]), Float.intBitsToFloat(vertices[at + 1]),
                        Float.intBitsToFloat(vertices[at + 2]), corner);
                low.min(corner);
                high.max(corner);
            }
        }
        return quads.isEmpty() ? PICTURE : new Room(low.y, high.y, low.z, high.z);
    }
}
