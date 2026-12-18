package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.yak.YakEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a yak in its coat (black, brown, pied or white), or a yak of a breed in its breed's, and a calf half its size in the same
 * shaggy coat, with no horns yet. A Jiulong is drawn a size bigger.
 */
public class YakRenderer extends MobRenderer<YakEntity, YakModel> {
    private static final Map<YakEntity.Variant, ResourceLocation> COATS = new EnumMap<>(YakEntity.Variant.class);
    private static final float CALF_SCALE = 0.5F;
    /** How much bigger a Jiulong is drawn. */
    private static final float JIULONG_SCALE = 1.1F;

    static {
        for (YakEntity.Variant variant : YakEntity.Variant.values()) {
            COATS.put(variant, ReikosFarming.id("textures/entity/yak/" + variant.getSerializedName() + ".png"));
        }
    }

    public YakRenderer(EntityRendererProvider.Context context) {
        super(context, new YakModel(context.bakeLayer(YakModel.LAYER)), 0.75F);
    }

    @Override
    public ResourceLocation getTextureLocation(YakEntity yak) {
        ResourceLocation breed = BreedTextures.skin(yak);
        return breed != null ? breed : COATS.get(yak.getVariant());
    }

    @Override
    protected void scale(YakEntity yak, PoseStack pose, float partialTick) {
        float scale = (yak.isBaby() ? CALF_SCALE : 1.0F) * (Breeds.is(yak, AnimalBreed.JIULONG) ? JIULONG_SCALE : 1.0F);
        if (scale != 1.0F) {
            pose.scale(scale, scale, scale);
        }
    }

    @Override
    public void render(YakEntity yak, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = (yak.isBaby() ? 0.4F : 0.75F) * (Breeds.is(yak, AnimalBreed.JIULONG) ? JIULONG_SCALE : 1.0F);
        super.render(yak, entityYaw, partialTick, pose, buffers, light);
    }
}
