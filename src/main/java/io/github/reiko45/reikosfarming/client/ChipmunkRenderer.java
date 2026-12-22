package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.chipmunk.ChipmunkEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a chipmunk in its coat; a pup small. */
public class ChipmunkRenderer extends MobRenderer<ChipmunkEntity, ChipmunkModel> {
    private static final Map<ChipmunkEntity.Coat, ResourceLocation> TEXTURES = new EnumMap<>(ChipmunkEntity.Coat.class);
    private static final float SCALE = 0.5F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.15F;

    static {
        for (ChipmunkEntity.Coat coat : ChipmunkEntity.Coat.values()) {
            TEXTURES.put(coat, ReikosFarming.id("textures/entity/chipmunk/" + coat.getSerializedName() + ".png"));
        }
    }

    public ChipmunkRenderer(EntityRendererProvider.Context context) {
        super(context, new ChipmunkModel(context.bakeLayer(ChipmunkModel.LAYER)), SHADOW);
    }

    @Override
    public ResourceLocation getTextureLocation(ChipmunkEntity animal) {
        return TEXTURES.get(animal.getCoat());
    }

    @Override
    protected void scale(ChipmunkEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(ChipmunkEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
