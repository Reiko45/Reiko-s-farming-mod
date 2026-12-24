package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.FarmTrailerEntity;
import io.github.reiko45.reikosfarming.tractor.GrainCartEntity;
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
 * Draws a Grain Cart with its auger as far round as it's swung, and its load heaped in the bin as a Farm Trailer's is (see
 * {@link FarmTrailerRenderer}): the kinds of grain it carries most, more of them and higher up the fuller it is. A hitched cart is
 * placed from where its tractor is drawn this frame, so its coupler stays on the hitch.
 */
public class GrainCartRenderer extends EntityRenderer<GrainCartEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/grain_cart.png");
    private static final float PIXEL = 1.0F / 16.0F;
    /** Spots in a layer of the load, four across and five along, in the order they fill: from the middle out. */
    private static final int[] SPOTS = {9, 10, 5, 14, 6, 13, 4, 18, 8, 11, 7, 17, 1, 15, 2, 12, 0, 19, 3, 16};
    private static final int ACROSS = 4;
    private static final int ALONG = 5;
    private static final float SPACING_ACROSS = 8.5F;
    private static final float SPACING_ALONG = 8.4F;
    /** How high the heap rises over the floor when the bin's full, in pixels: a little short of the walls' tops. */
    private static final float HEAP = 11.0F;

    private final GrainCartModel model;
    private final ItemRenderer itemRenderer;

    public GrainCartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new GrainCartModel(context.bakeLayer(GrainCartModel.LAYER));
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 1.3F;
    }

    @Override
    public void render(GrainCartEntity cart, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, cart.yRotO, cart.getYRot());
        CarEntity tractor = cart.tractor();
        if (tractor != null) {
            Vec3 at = cart.middleAt(FarmTrailerEntity.hitchPoint(tractor, partialTick), yaw);
            Vec3 drawnAt = cart.getPosition(partialTick);
            pose.translate(at.x - drawnAt.x, at.y - drawnAt.y, at.z - drawnAt.z);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        renderLoad(cart, pose, buffers, packedLight);
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up
        model.setupAnim(cart.spin(partialTick), cart.isHitched(), cart.augerSwing(partialTick));
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(cart, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /**
     * Lays what it carries in its bin: a spot for every 40th of the bin that's full, in two layers, the upper one between the lower
     * one's spots, and the heap rising as it fills.
     */
    private void renderLoad(GrainCartEntity cart, PoseStack pose, MultiBufferSource buffers, int light) {
        float fill = cart.fill();
        List<ItemStack> shown = cart.shown();
        if (fill <= 0.0F || shown.isEmpty()) {
            return;
        }
        int spots = Mth.clamp(Math.round(fill * SPOTS.length * 2), 1, SPOTS.length * 2);
        float height = GrainCartModel.FLOOR + 1.0F + fill * HEAP;
        for (int i = 0; i < spots; i++) {
            int layer = i / SPOTS.length;
            int spot = SPOTS[i % SPOTS.length];
            int across = spot % ACROSS;
            int along = spot / ACROSS;
            ItemStack stack = shown.get((i + layer) % shown.size());
            boolean block = ShownItems.isBlock(itemRenderer.getModel(stack, cart.level(), null, 0));
            float x = (across - (ACROSS - 1) / 2.0F) * SPACING_ACROSS + layer * (across == ACROSS - 1 ? -0.5F : 0.5F) * SPACING_ACROSS;
            float z = (along - (ALONG - 1) / 2.0F) * SPACING_ALONG + layer * (along == ALONG - 1 ? -0.5F : 0.5F) * SPACING_ALONG;
            float rise = ((spot * 5) % 3 - 1) * 0.4F + layer * 1.5F - (1 - layer) * fill * 2.0F;
            pose.pushPose();
            pose.translate(x * PIXEL, (height + rise) * PIXEL, z * PIXEL);
            pose.mulPose(Axis.YP.rotationDegrees(spot * 47.0F + layer * 90.0F));
            if (block) {
                pose.translate(0.0F, 3.0F * PIXEL, 0.0F);
            } else {
                pose.mulPose(Axis.XP.rotationDegrees(90.0F + ((spot * 7 + layer) % 5 - 2) * 6.0F)); // lying down, tipped a little
                pose.scale(0.65F, 0.65F, 0.65F);
            }
            itemRenderer.renderStatic(stack, block ? ItemDisplayContext.FIXED : ShownItems.LYING, light, OverlayTexture.NO_OVERLAY, pose, buffers, cart.level(),
                    cart.getId() * 31 + i);
            pose.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(GrainCartEntity cart) {
        return TEXTURE;
    }
}
