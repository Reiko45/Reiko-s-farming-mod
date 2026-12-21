package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ratite.RheaEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a rhea: a greater rhea grey-brown with a black base to its neck, a white one white, and the smaller Darwin's rhea brown
 * spotted with white. Cocks and hens look alike. Chicks are drawn small, in their striped down.
 */
public class RheaRenderer extends MobRenderer<RheaEntity, RatiteModel<RheaEntity>> {
    private static final Map<RheaEntity.Variant, ResourceLocation> TEXTURES = new EnumMap<>(RheaEntity.Variant.class);
    private static final ResourceLocation CHICK = ReikosFarming.id("textures/entity/rhea/chick.png");
    private static final float SHADOW = 0.5F;
    private static final float CHICK_SCALE = 0.45F;

    static {
        for (RheaEntity.Variant variant : RheaEntity.Variant.values()) {
            TEXTURES.put(variant, ReikosFarming.id("textures/entity/rhea/" + variant.getSerializedName() + ".png"));
        }
    }

    public RheaRenderer(EntityRendererProvider.Context context) {
        super(context, new RatiteModel<>(context.bakeLayer(RatiteModel.RHEA_LAYER)), SHADOW);
    }

    @Override
    public ResourceLocation getTextureLocation(RheaEntity rhea) {
        return rhea.isBaby() ? CHICK : TEXTURES.get(rhea.getVariant());
    }

    @Override
    protected void scale(RheaEntity rhea, PoseStack pose, float partialTick) {
        float scale = scaleOf(rhea);
        if (scale != 1.0F) {
            pose.scale(scale, scale, scale);
        }
    }

    private static float scaleOf(RheaEntity rhea) {
        float scale = rhea.getVariant() == RheaEntity.Variant.DARWINS ? RheaEntity.DARWINS_SCALE : 1.0F;
        return rhea.isBaby() ? scale * CHICK_SCALE : scale;
    }

    @Override
    public void render(RheaEntity rhea, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = SHADOW * scaleOf(rhea);
        super.render(rhea, entityYaw, partialTick, pose, buffers, light);
    }
}
