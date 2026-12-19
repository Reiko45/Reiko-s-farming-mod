package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ox.OxEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws an ox in its coat, bigger than a cow, and an ox calf little more than half its size, with no horns yet. */
public class OxRenderer extends MobRenderer<OxEntity, OxModel> {
    private static final Map<OxEntity.Coat, ResourceLocation> COATS = new EnumMap<>(OxEntity.Coat.class);
    private static final float SCALE = 1.15F;
    private static final float CALF_SCALE = 0.6F;

    static {
        for (OxEntity.Coat coat : OxEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/ox/" + coat.getSerializedName() + ".png"));
        }
    }

    public OxRenderer(EntityRendererProvider.Context context) {
        super(context, new OxModel(context.bakeLayer(OxModel.LAYER)), 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(OxEntity ox) {
        return COATS.get(ox.getCoat());
    }

    @Override
    protected void scale(OxEntity ox, PoseStack pose, float partialTick) {
        float scale = ox.isBaby() ? CALF_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(OxEntity ox, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = ox.isBaby() ? 0.5F : 0.9F;
        super.render(ox, entityYaw, partialTick, pose, buffers, light);
    }
}
