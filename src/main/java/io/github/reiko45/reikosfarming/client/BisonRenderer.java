package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bison.BisonEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a bison in its coat (brown, or white), a little bigger than its model, and a calf half its size, with no horns yet. */
public class BisonRenderer extends MobRenderer<BisonEntity, BisonModel> {
    private static final Map<BisonEntity.Variant, ResourceLocation> COATS = new EnumMap<>(BisonEntity.Variant.class);
    private static final float SCALE = 1.1F;
    private static final float CALF_SCALE = 0.55F;

    static {
        for (BisonEntity.Variant variant : BisonEntity.Variant.values()) {
            COATS.put(variant, ReikosFarming.id("textures/entity/bison/" + variant.getSerializedName() + ".png"));
        }
    }

    public BisonRenderer(EntityRendererProvider.Context context) {
        super(context, new BisonModel(context.bakeLayer(BisonModel.LAYER)), 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(BisonEntity bison) {
        return COATS.get(bison.getVariant());
    }

    @Override
    protected void scale(BisonEntity bison, PoseStack pose, float partialTick) {
        float scale = bison.isBaby() ? CALF_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(BisonEntity bison, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = bison.isBaby() ? 0.45F : 0.9F;
        super.render(bison, entityYaw, partialTick, pose, buffers, light);
    }
}
