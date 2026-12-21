package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.hedgehog.HedgehogEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a hedgehog in its coat, a little under life size; a hoglet small. */
public class HedgehogRenderer extends MobRenderer<HedgehogEntity, HedgehogModel> {
    private static final Map<HedgehogEntity.Coat, ResourceLocation> COATS = new EnumMap<>(HedgehogEntity.Coat.class);
    private static final float SCALE = 0.85F;
    private static final float HOGLET_SCALE = 0.5F;

    static {
        for (HedgehogEntity.Coat coat : HedgehogEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/hedgehog/" + coat.getSerializedName() + ".png"));
        }
    }

    public HedgehogRenderer(EntityRendererProvider.Context context) {
        super(context, new HedgehogModel(context.bakeLayer(HedgehogModel.LAYER)), 0.25F);
    }

    @Override
    public ResourceLocation getTextureLocation(HedgehogEntity hedgehog) {
        return COATS.get(hedgehog.getCoat());
    }

    @Override
    protected void scale(HedgehogEntity hedgehog, PoseStack pose, float partialTick) {
        float scale = hedgehog.isBaby() ? SCALE * HOGLET_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(HedgehogEntity hedgehog, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = hedgehog.isBaby() ? 0.13F : 0.25F;
        super.render(hedgehog, entityYaw, partialTick, pose, buffers, light);
    }
}
