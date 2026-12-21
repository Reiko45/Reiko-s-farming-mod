package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.AlligatorEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws an alligator, dark olive with a cream belly or, one in fifty, an albino; a bull a little bigger than a cow, and a
 * hatchling small and banded yellow.
 */
public class AlligatorRenderer extends MobRenderer<AlligatorEntity, AlligatorModel> {
    private static final ResourceLocation COMMON = ReikosFarming.id("textures/entity/alligator/alligator.png");
    private static final ResourceLocation ALBINO = ReikosFarming.id("textures/entity/alligator/albino.png");
    private static final ResourceLocation HATCHLING = ReikosFarming.id("textures/entity/alligator/hatchling.png");
    private static final ResourceLocation ALBINO_HATCHLING = ReikosFarming.id("textures/entity/alligator/albino_hatchling.png");
    private static final float SHADOW = 0.8F;
    private static final float HATCHLING_SCALE = 0.4F;

    public AlligatorRenderer(EntityRendererProvider.Context context) {
        super(context, new AlligatorModel(context.bakeLayer(AlligatorModel.LAYER)), SHADOW);
    }

    @Override
    public ResourceLocation getTextureLocation(AlligatorEntity gator) {
        boolean albino = gator.getVariant() == AlligatorEntity.Variant.ALBINO;
        if (gator.isBaby()) {
            return albino ? ALBINO_HATCHLING : HATCHLING;
        }
        return albino ? ALBINO : COMMON;
    }

    private static float scaleOf(AlligatorEntity gator) {
        if (gator.isBaby()) {
            return HATCHLING_SCALE;
        }
        return gator.isMale() ? AlligatorEntity.BULL_SCALE : 1.0F;
    }

    @Override
    protected void scale(AlligatorEntity gator, PoseStack pose, float partialTick) {
        float scale = scaleOf(gator);
        if (scale != 1.0F) {
            pose.scale(scale, scale, scale);
        }
    }

    @Override
    public void render(AlligatorEntity gator, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        shadowRadius = SHADOW * scaleOf(gator);
        super.render(gator, entityYaw, partialTick, pose, buffers, light);
    }
}
