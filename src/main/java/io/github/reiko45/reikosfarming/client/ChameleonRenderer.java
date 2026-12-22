package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigreptile.ChameleonEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a chameleon: its skin, which is painted nearly white, in whatever colour it is just now, and over it its markings, its horns and
 * its eyes, which keep their own.
 */
public class ChameleonRenderer extends CoatRenderer<ChameleonEntity, ChameleonModel> {
    private static final int UNTINTED = -1;

    public ChameleonRenderer(EntityRendererProvider.Context context) {
        super(context, new ChameleonModel(context.bakeLayer(ChameleonModel.LAYER)), 0.2F, chameleon -> "chameleon/" + chameleon.coatName(),
                chameleon -> chameleon.isBaby() ? ChameleonModel.SCALE * 0.5F : ChameleonModel.SCALE);
        addLayer(new Markings(this));
    }

    @Override
    public void render(ChameleonEntity chameleon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        getModel().setColor(chameleon.getShownSkin());
        super.render(chameleon, yaw, partialTick, pose, buffers, light);
        getModel().setColor(UNTINTED);
    }

    private static class Markings extends RenderLayer<ChameleonEntity, ChameleonModel> {
        private final Map<String, ResourceLocation> textures = new HashMap<>();

        Markings(RenderLayerParent<ChameleonEntity, ChameleonModel> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ChameleonEntity chameleon, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (chameleon.isInvisible()) {
                return;
            }
            ResourceLocation texture = textures.computeIfAbsent(chameleon.coatName(),
                    coat -> ReikosFarming.id("textures/entity/chameleon/" + coat + "_markings.png"));
            ChameleonModel model = getParentModel();
            model.setColor(UNTINTED);
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(texture)), light,
                    LivingEntityRenderer.getOverlayCoords(chameleon, 0.0F), UNTINTED);
        }
    }
}
