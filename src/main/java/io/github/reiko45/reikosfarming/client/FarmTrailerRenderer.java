package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.FarmTrailerEntity;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Farm Trailer, and its load heaped in its bed: the kinds of thing it carries most, more of them and higher up
 * the fuller it is. A hitched trailer is placed from where its tractor is drawn this frame, so its coupler stays on the
 * hitch.
 */
public class FarmTrailerRenderer extends EntityRenderer<FarmTrailerEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/farm_trailer.png");
    private static final float PIXEL = 1.0F / 16.0F;
    /** Spots in a layer of the load, three across and four along, in the order they fill. */
    private static final int[] SPOTS = {4, 7, 1, 10, 3, 8, 0, 11, 5, 6, 2, 9};
    /** How high the heap rises over the floor when the bed's full, in pixels: a little short of the sides' tops. */
    private static final float HEAP = 8.0F;

    private final FarmTrailerModel model;
    private final ItemRenderer itemRenderer;

    public FarmTrailerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new FarmTrailerModel(context.bakeLayer(FarmTrailerModel.LAYER));
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 1.0F;
    }

    @Override
    public void render(FarmTrailerEntity trailer, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, trailer.yRotO, trailer.getYRot());
        CarEntity tractor = trailer.tractor();
        if (tractor != null) {
            Vec3 at = FarmTrailerEntity.middleFor(FarmTrailerEntity.hitchPoint(tractor, partialTick), yaw);
            Vec3 drawnAt = trailer.getPosition(partialTick);
            pose.translate(at.x - drawnAt.x, at.y - drawnAt.y, at.z - drawnAt.z);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        renderLoad(trailer, pose, buffers, packedLight);
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up
        model.setupAnim(trailer.spin(partialTick), trailer.isHitched());
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(trailer, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /**
     * Lays what it carries in its bed: a spot for every 24th of the bed that's full, in two layers, the upper one
     * between the lower one's spots, and the heap rising as it fills.
     */
    private void renderLoad(FarmTrailerEntity trailer, PoseStack pose, MultiBufferSource buffers, int light) {
        float fill = trailer.fill();
        List<ItemStack> shown = trailer.shown();
        if (fill <= 0.0F || shown.isEmpty()) {
            return;
        }
        int spots = Mth.clamp(Math.round(fill * SPOTS.length * 2), 1, SPOTS.length * 2);
        float height = FarmTrailerModel.FLOOR + 1.0F + fill * HEAP;
        for (int i = 0; i < spots; i++) {
            int layer = i / SPOTS.length;
            int spot = SPOTS[i % SPOTS.length];
            ItemStack stack = shown.get((i + layer) % shown.size());
            boolean block = ShownItems.isBlock(itemRenderer.getModel(stack, trailer.level(), null, 0));
            float x = -8.5F + 8.5F * (spot % 3) + layer * (spot % 3 == 2 ? -4.25F : 4.25F);
            float z = -14.25F + 9.5F * (spot / 3) + layer * (spot / 3 == 3 ? -4.75F : 4.75F);
            float rise = ((spot * 5) % 3 - 1) * 0.4F + layer * 1.5F - (1 - layer) * fill * 2.0F;
            pose.pushPose();
            pose.translate(x * PIXEL, (height + rise) * PIXEL, z * PIXEL);
            pose.mulPose(Axis.YP.rotationDegrees(spot * 47.0F + layer * 90.0F));
            if (block) {
                pose.translate(0.0F, 3.0F * PIXEL, 0.0F); // a crate sits on the heap, not in it
            } else {
                pose.mulPose(Axis.XP.rotationDegrees(90.0F + ((spot * 7 + layer) % 5 - 2) * 6.0F)); // lying down, tipped a little
                pose.scale(0.6F, 0.6F, 0.6F);
            }
            itemRenderer.renderStatic(stack, block ? ItemDisplayContext.FIXED : ShownItems.LYING, light, OverlayTexture.NO_OVERLAY, pose, buffers, trailer.level(),
                    trailer.getId() * 31 + i);
            pose.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(FarmTrailerEntity trailer) {
        return TEXTURE;
    }
}
