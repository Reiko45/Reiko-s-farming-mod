package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a water buffalo, slate grey and mud-caked (or in its breed's hide), or a calf half its size in its reddish-brown coat. A
 * Jafarabadi, the heaviest buffalo, is drawn a size bigger.
 */
public class WaterBuffaloRenderer extends MobRenderer<WaterBuffaloEntity, WaterBuffaloModel> {
    private static final ResourceLocation ADULT = ReikosFarming.id("textures/entity/water_buffalo/water_buffalo.png");
    private static final ResourceLocation CALF = ReikosFarming.id("textures/entity/water_buffalo/calf.png");
    /** How much bigger a Jafarabadi is drawn. */
    private static final float JAFARABADI_SCALE = 1.1F;

    public WaterBuffaloRenderer(EntityRendererProvider.Context context) {
        super(context, new WaterBuffaloModel(context.bakeLayer(WaterBuffaloModel.LAYER)), 0.8F);
    }

    @Override
    public ResourceLocation getTextureLocation(WaterBuffaloEntity buffalo) {
        if (buffalo.isBaby()) {
            return CALF;
        }
        ResourceLocation breed = BreedTextures.skin(buffalo);
        return breed != null ? breed : ADULT;
    }

    @Override
    protected void scale(WaterBuffaloEntity buffalo, PoseStack pose, float partialTick) {
        float scale = buffalo.isBaby() ? 0.5F : Breeds.is(buffalo, AnimalBreed.JAFARABADI) ? JAFARABADI_SCALE : 1.0F;
        if (scale != 1.0F) {
            pose.scale(scale, scale, scale);
        }
    }

    @Override
    public void render(WaterBuffaloEntity buffalo, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        shadowRadius = buffalo.isBaby() ? 0.4F : Breeds.is(buffalo, AnimalBreed.JAFARABADI) ? 0.8F * JAFARABADI_SCALE : 0.8F;
        super.render(buffalo, entityYaw, partialTick, pose, buffers, light);
    }
}
