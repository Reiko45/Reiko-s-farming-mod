package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.golem.FarmGolemEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws a Farm Golem, and the produce heaped in the basket on its back: more of it the fuller its basket is. */
public class FarmGolemRenderer extends MobRenderer<FarmGolemEntity, FarmGolemModel> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/farm_golem.png");

    public FarmGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new FarmGolemModel(context.bakeLayer(FarmGolemModel.LAYER)), 0.5F);
        addLayer(new BasketLayer(this, context.getItemRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(FarmGolemEntity golem) {
        return TEXTURE;
    }

    /** The produce poking out of the basket's rim, in the model's space (pixels, -y up). */
    private static final class BasketLayer extends RenderLayer<FarmGolemEntity, FarmGolemModel> {
        private static final float PIXEL = 1.0F / 16.0F;
        /** Where each item sits over the basket, across (x) and back (z) from its middle, in pixels, in the order they fill. */
        private static final float[][] SPOTS = {{-1.8F, 0.6F}, {1.8F, -0.4F}, {0.0F, -0.9F}, {0.2F, 1.0F}};

        private final ItemRenderer itemRenderer;

        BasketLayer(RenderLayerParent<FarmGolemEntity, FarmGolemModel> parent, ItemRenderer itemRenderer) {
            super(parent);
            this.itemRenderer = itemRenderer;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, FarmGolemEntity golem, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ItemStack shown = golem.basketItem();
            int count = Math.min(golem.basketCount(), SPOTS.length);
            if (shown.isEmpty() || count <= 0) {
                return;
            }
            for (int i = 0; i < count; i++) {
                pose.pushPose();
                pose.translate(SPOTS[i][0] * PIXEL, (FarmGolemModel.BASKET_RIM_Y + 0.5F) * PIXEL,
                        (FarmGolemModel.BASKET_Z + SPOTS[i][1]) * PIXEL);
                pose.mulPose(Axis.ZP.rotationDegrees(180.0F)); // back to +y up, so the produce stands the right way up
                pose.mulPose(Axis.YP.rotationDegrees(90.0F + i * 37.0F));
                pose.mulPose(Axis.ZP.rotationDegrees((i % 2 == 0 ? 1 : -1) * 12.0F));
                pose.translate(0.0F, 2.5F * PIXEL, 0.0F);
                pose.scale(0.42F, 0.42F, 0.42F);
                itemRenderer.renderStatic(shown, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                        golem.level(), golem.getId() * 31 + i);
                pose.popPose();
            }
        }
    }
}
