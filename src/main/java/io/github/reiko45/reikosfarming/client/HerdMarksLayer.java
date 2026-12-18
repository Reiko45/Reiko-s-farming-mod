package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.herd.HerdBooks;
import io.github.reiko45.reikosfarming.herd.HerdTag;
import io.github.reiko45.reikosfarming.herd.NameCollar;
import io.github.reiko45.reikosfarming.mixin.client.AgeableListModelAccessor;
import io.github.reiko45.reikosfarming.mixin.client.ModelPartAccessor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Sheep;

/**
 * Draws an animal's ear tags (one in each ear, in the tag's colour) and its Name Collar (a band round its neck in the
 * collar's colour, with a little brass bell under it), on any farm animal's model: it finds the model's head part and
 * fits them to the size of its head, so they turn with the head as it looks about and grazes.
 *
 * <p>Animals with a long, upright head and neck (chickens and other birds) wear the collar round the bottom of the neck
 * instead of round the back of the head.
 */
public class HerdMarksLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/herd_marks.png");
    // Where each piece's picture is on the texture (16 x 16), in pixels.
    private static final float[] TAG_UV = {0, 0, 4, 6};
    private static final float[] STRAP_UV = {4, 0, 12, 2};
    private static final float[] BELL_UV = {12, 0, 16, 4};
    private static final float[] STUD_UV = {0, 8, 2, 10};
    private static final int WHITE = 0xFFFFFFFF;
    /** How much bigger than its head a sheep's woolly head is drawn (the wool layer's 0.6 pixels, and a little). */
    private static final float WOOL = 0.65F;

    /** The head this layer's model draws, found the first time it's needed (null inside if the model has none). */
    @Nullable
    private HeadPath head;
    private boolean looked;

    /**
     * The parts to go through to reach the head (each one's pose applied in turn), and its main cube; and for a model whose
     * head sits on a neck part (a horse's), the neck's cube, which the collar goes round, in the pose of the part before last.
     */
    private record HeadPath(List<ModelPart> parts, ModelPart.Cube cube, @Nullable ModelPart.Cube neck, boolean ageable, boolean babyOk) {
    }

    /** A box in the model's pixels: a head cube, made bigger where the marks must sit outside something drawn over it. */
    private record Bounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        static Bounds of(ModelPart.Cube cube, float grow) {
            return new Bounds(cube.minX - grow, cube.minY - grow, cube.minZ, cube.maxX + grow, cube.maxY + grow, cube.maxZ + grow);
        }
    }

    public HerdMarksLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(entity instanceof Animal) || entity.isInvisible()) {
            return;
        }
        HerdTag tag = HerdBooks.tagOf(entity);
        NameCollar collar = HerdBooks.collarOf(entity);
        if (!tag.isTagged() && !collar.worn()) {
            return;
        }
        HeadPath path = head();
        if (path == null || entity.isBaby() && !path.babyOk() || !path.parts().get(path.parts().size() - 1).visible) {
            return;
        }
        pose.pushPose();
        // A mini cow, goat or pig is drawn lower than its parts say, by what its short legs lost
        pose.translate(0.0F, MiniModels.dropOf(getParentModel()) / 16.0F, 0.0F);
        if (path.ageable() && getParentModel().young && getParentModel() instanceof AgeableListModelAccessor ageable) {
            // As the model draws a young one's head: bigger for its body, and lower.
            if (ageable.reikosfarming$scaleHead()) {
                float scale = 1.5F / ageable.reikosfarming$babyHeadScale();
                pose.scale(scale, scale, scale);
            }
            pose.translate(0.0F, ageable.reikosfarming$babyYHeadOffset() / 16.0F, ageable.reikosfarming$babyZHeadOffset() / 16.0F);
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        List<ModelPart> parts = path.parts();
        for (int i = 0; i < parts.size() - 1; i++) {
            parts.get(i).translateAndRotate(pose);
        }
        if (collar.worn() && path.neck() != null) {
            // Round the top of the neck, under the jaw
            pose.pushPose();
            pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
            collar(pose.last(), buffer, Bounds.of(path.neck(), 0.0F), true, 0.3F, FastColor.ARGB32.opaque(collar.color()), light, overlay);
            pose.popPose();
        }
        parts.get(parts.size() - 1).translateAndRotate(pose);
        pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F); // from here on, in the model's pixels
        // A sheep's wool is drawn a little bigger than its head, over it
        Bounds cube = Bounds.of(path.cube(), entity instanceof Sheep sheep && !sheep.isSheared() ? WOOL : 0.0F);
        boolean upright = entity instanceof Chicken || cube.maxY - cube.minY > (cube.maxZ - cube.minZ) * 1.6F;
        if (tag.isTagged()) {
            earTags(pose.last(), buffer, cube, FastColor.ARGB32.opaque(tag.color()), light, overlay);
        }
        if (collar.worn() && path.neck() == null) {
            collar(pose.last(), buffer, cube, upright, 0.8F, FastColor.ARGB32.opaque(collar.color()), light, overlay);
        }
        pose.popPose();
    }

    /** A tag hanging from each side of the head, a little behind its middle (behind the eye), with a metal stud through the top. */
    private static void earTags(PoseStack.Pose pose, VertexConsumer buffer, Bounds head, int color, int light, int overlay) {
        float h = head.maxY - head.minY;
        float d = head.maxZ - head.minZ;
        float height = Mth.clamp(h * 0.3F, 1.2F, 3.0F);
        float width = height * 0.8F;
        float thick = 0.35F;
        float top = head.minY + h * 0.25F;
        float middle = head.minZ + d * 0.6F;
        float z0 = middle - width / 2.0F;
        float z1 = middle + width / 2.0F;
        float stud = Math.max(0.4F, width * 0.3F);
        for (int side = -1; side <= 1; side += 2) {
            float x0 = side > 0 ? head.maxX : head.minX - thick;
            float x1 = side > 0 ? head.maxX + thick : head.minX;
            box(pose, buffer, x0, top, z0, x1, top + height, z1, TAG_UV, color, light, overlay);
            float sx0 = side > 0 ? x1 : x0 - 0.15F;
            box(pose, buffer, sx0, top + 0.15F, middle - stud / 2.0F, sx0 + 0.15F, top + 0.15F + stud, middle + stud / 2.0F, STUD_UV,
                    WHITE, light, overlay);
        }
    }

    /**
     * A band round the back of the head, or round an upright head or neck {@code at} that far down it, with a bell hanging
     * under it at the front.
     */
    private static void collar(PoseStack.Pose pose, VertexConsumer buffer, Bounds head, boolean upright, float at, int color,
            int light, int overlay) {
        float out = 0.45F;
        float bell = 1.2F;
        float x0 = head.minX - out;
        float x1 = head.maxX + out;
        float middleX = (head.minX + head.maxX) / 2.0F;
        if (!upright) {
            float d = head.maxZ - head.minZ;
            float band = Mth.clamp(d * 0.15F, 0.8F, 1.4F);
            float middle = head.maxZ - Math.max(band / 2.0F, d * 0.12F);
            float z0 = middle - band / 2.0F;
            float z1 = middle + band / 2.0F;
            float y0 = head.minY - out;
            float y1 = head.maxY + out;
            box(pose, buffer, x0, y0, z0, x1, head.minY, z1, STRAP_UV, color, light, overlay); // over the top
            box(pose, buffer, x0, head.maxY, z0, x1, y1, z1, STRAP_UV, color, light, overlay); // under the jaw
            box(pose, buffer, x0, head.minY, z0, head.minX, head.maxY, z1, STRAP_UV, color, light, overlay); // down each side
            box(pose, buffer, head.maxX, head.minY, z0, x1, head.maxY, z1, STRAP_UV, color, light, overlay);
            box(pose, buffer, middleX - bell / 2.0F, y1, middle - bell / 2.0F, middleX + bell / 2.0F, y1 + bell, middle + bell / 2.0F,
                    BELL_UV, WHITE, light, overlay);
        } else {
            float h = head.maxY - head.minY;
            float band = Mth.clamp(h * 0.15F, 0.7F, 1.2F);
            float middle = head.minY + h * at;
            float y0 = middle - band / 2.0F;
            float y1 = middle + band / 2.0F;
            float z0 = head.minZ - out;
            float z1 = head.maxZ + out;
            box(pose, buffer, x0, y0, z0, x1, y1, head.minZ, STRAP_UV, color, light, overlay); // in front
            box(pose, buffer, x0, y0, head.maxZ, x1, y1, z1, STRAP_UV, color, light, overlay); // behind
            box(pose, buffer, x0, y0, head.minZ, head.minX, y1, head.maxZ, STRAP_UV, color, light, overlay); // each side
            box(pose, buffer, head.maxX, y0, head.minZ, x1, y1, head.maxZ, STRAP_UV, color, light, overlay);
            float small = bell * 0.8F;
            box(pose, buffer, middleX - small / 2.0F, y1, z0 - small, middleX + small / 2.0F, y1 + small, z0, BELL_UV, WHITE, light, overlay);
        }
    }

    /** A box from ({@code x0}, {@code y0}, {@code z0}) to ({@code x1}, {@code y1}, {@code z1}), every face showing {@code uv}. */
    private static void box(PoseStack.Pose pose, VertexConsumer buffer, float x0, float y0, float z0, float x1, float y1, float z1,
            float[] uv, int color, int light, int overlay) {
        float u0 = uv[0] / 16.0F;
        float v0 = uv[1] / 16.0F;
        float u1 = uv[2] / 16.0F;
        float v1 = uv[3] / 16.0F;
        // -x, +x
        quad(pose, buffer, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, -1, 0, 0, u0, v0, u1, v1, color, light, overlay);
        quad(pose, buffer, x1, y0, z1, x1, y1, z1, x1, y1, z0, x1, y0, z0, 1, 0, 0, u0, v0, u1, v1, color, light, overlay);
        // -y (the top, as y runs down), +y
        quad(pose, buffer, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, u0, v0, u1, v1, color, light, overlay);
        quad(pose, buffer, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, u0, v0, u1, v1, color, light, overlay);
        // -z, +z
        quad(pose, buffer, x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0, 0, 0, -1, u0, v0, u1, v1, color, light, overlay);
        quad(pose, buffer, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, 0, 0, 1, u0, v0, u1, v1, color, light, overlay);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, float ax, float ay, float az, float bx, float by, float bz,
            float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz, float u0, float v0, float u1,
            float v1, int color, int light, int overlay) {
        vertex(pose, buffer, ax, ay, az, u0, v0, nx, ny, nz, color, light, overlay);
        vertex(pose, buffer, bx, by, bz, u0, v1, nx, ny, nz, color, light, overlay);
        vertex(pose, buffer, cx, cy, cz, u1, v1, nx, ny, nz, color, light, overlay);
        vertex(pose, buffer, dx, dy, dz, u1, v0, nx, ny, nz, color, light, overlay);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, float nx, float ny,
            float nz, int color, int light, int overlay) {
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    // ---- finding the head

    @Nullable
    private HeadPath head() {
        if (!looked) {
            looked = true;
            head = find(getParentModel());
        }
        return head;
    }

    /**
     * The way to the head of {@code model}: an ageable model's first head part (or its "head" child: a horse's head is in
     * its "head_parts"), a hierarchical model's part named "head" wherever it is under the root, or else a "head" field.
     */
    @Nullable
    private static HeadPath find(EntityModel<?> model) {
        List<ModelPart> parts = new ArrayList<>();
        ModelPart.Cube neck = null;
        boolean ageable = false;
        boolean babyOk = true;
        if (model instanceof AgeableListModel<?> && model instanceof AgeableListModelAccessor accessor) {
            var iterator = accessor.reikosfarming$headParts().iterator();
            if (!iterator.hasNext()) {
                return null;
            }
            ModelPart first = iterator.next();
            parts.add(first);
            ModelPart child = children(first).get("head");
            if (child != null) {
                parts.add(child);
                neck = biggest(first);
            }
            ageable = true;
        } else if (model instanceof HierarchicalModel<?> hierarchical) {
            ModelPart root = hierarchical.root();
            parts.add(root);
            if (!pathTo(root, "head", parts)) {
                return null;
            }
            // A model that draws its young itself (scaled and moved) would put the marks in the wrong place on them.
            babyOk = drawsItself(model, HierarchicalModel.class);
        } else {
            ModelPart field = headField(model);
            if (field == null) {
                return null;
            }
            parts.add(field);
            babyOk = false;
        }
        ModelPart.Cube cube = biggest(parts.get(parts.size() - 1));
        // A head part holding only ears and the like, with the head itself a part under it (a goat's "nose")
        ModelPart inside = null;
        for (ModelPart child : children(parts.get(parts.size() - 1)).values()) {
            ModelPart.Cube childCube = biggest(child);
            if (childCube != null && volume(childCube) > (cube == null ? 0.0F : volume(cube)) * 2.0F
                    && (inside == null || volume(childCube) > volume(biggest(inside)))) {
                inside = child;
            }
        }
        if (inside != null) {
            parts.add(inside);
            cube = biggest(inside);
            neck = null;
        }
        return cube == null ? null : new HeadPath(List.copyOf(parts), cube, neck, ageable, babyOk);
    }

    private static Map<String, ModelPart> children(ModelPart part) {
        return ((ModelPartAccessor) (Object) part).reikosfarming$getChildren();
    }

    /** Adds the parts from under {@code from} down to the one named {@code name} to {@code path}. Returns whether it found it. */
    private static boolean pathTo(ModelPart from, String name, List<ModelPart> path) {
        for (Map.Entry<String, ModelPart> child : children(from).entrySet()) {
            path.add(child.getValue());
            if (child.getKey().equals(name) || pathTo(child.getValue(), name, path)) {
                return true;
            }
            path.remove(path.size() - 1);
        }
        return false;
    }

    /** The biggest cube of {@code part}: the head itself, not its ears, horns or beak. */
    @Nullable
    private static ModelPart.Cube biggest(ModelPart part) {
        ModelPart.Cube best = null;
        float most = 0.0F;
        for (ModelPart.Cube cube : ((ModelPartAccessor) (Object) part).reikosfarming$getCubes()) {
            if (volume(cube) > most) {
                most = volume(cube);
                best = cube;
            }
        }
        return best;
    }

    private static float volume(ModelPart.Cube cube) {
        return (cube.maxX - cube.minX) * (cube.maxY - cube.minY) * (cube.maxZ - cube.minZ);
    }

    /** Whether {@code model} leaves drawing itself to {@code base} (so its young are drawn like the grown ones). */
    private static boolean drawsItself(EntityModel<?> model, Class<?> base) {
        try {
            return model.getClass().getMethod("renderToBuffer", PoseStack.class, VertexConsumer.class, int.class, int.class, int.class)
                    .getDeclaringClass() == base;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /** A {@code ModelPart} field named "head" in {@code model}'s class or the ones it extends (a llama's), or null. */
    @Nullable
    private static ModelPart headField(EntityModel<?> model) {
        for (Class<?> type = model.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField("head");
                if (field.getType() == ModelPart.class) {
                    field.setAccessible(true);
                    return (ModelPart) field.get(model);
                }
            } catch (NoSuchFieldException ignored) {
                // try the class it extends
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }
}
