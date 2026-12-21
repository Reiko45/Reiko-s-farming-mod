package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.boar.WildBoarEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a wild boar in its coat, a little under full size; a piglet small, in its striped humbug coat whatever it grows into. */
public class WildBoarRenderer extends MobRenderer<WildBoarEntity, WildBoarModel> {
    private static final Map<WildBoarEntity.Coat, ResourceLocation> COATS = new EnumMap<>(WildBoarEntity.Coat.class);
    private static final ResourceLocation PIGLET = ReikosFarming.id("textures/entity/wild_boar/piglet.png");
    private static final float SCALE = 0.85F;
    private static final float PIGLET_SCALE = 0.45F;

    static {
        for (WildBoarEntity.Coat coat : WildBoarEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/wild_boar/" + coat.getSerializedName() + ".png"));
        }
    }

    public WildBoarRenderer(EntityRendererProvider.Context context) {
        super(context, new WildBoarModel(context.bakeLayer(WildBoarModel.LAYER)), 0.55F);
    }

    @Override
    public ResourceLocation getTextureLocation(WildBoarEntity boar) {
        return boar.isBaby() ? PIGLET : COATS.get(boar.getCoat());
    }

    @Override
    protected void scale(WildBoarEntity boar, PoseStack pose, float partialTick) {
        float scale = boar.isBaby() ? SCALE * PIGLET_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(WildBoarEntity boar, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = boar.isBaby() ? 0.25F : 0.55F;
        super.render(boar, entityYaw, partialTick, pose, buffers, light);
    }
}
