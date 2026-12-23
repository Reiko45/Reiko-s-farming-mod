package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.capybara.CapybaraEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a capybara in its coat, with its eyes half shut while it rests; a pup small. */
public class CapybaraRenderer extends MobRenderer<CapybaraEntity, CapybaraModel> {
    private static final Map<CapybaraEntity.Coat, ResourceLocation> COATS = new EnumMap<>(CapybaraEntity.Coat.class);
    private static final Map<CapybaraEntity.Coat, ResourceLocation> RESTING = new EnumMap<>(CapybaraEntity.Coat.class);
    private static final float PUP_SCALE = 0.5F;

    static {
        for (CapybaraEntity.Coat coat : CapybaraEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/capybara/" + coat.getSerializedName() + ".png"));
            RESTING.put(coat, ReikosFarming.id("textures/entity/capybara/" + coat.getSerializedName() + "_resting.png"));
        }
    }

    public CapybaraRenderer(EntityRendererProvider.Context context) {
        super(context, new CapybaraModel(context.bakeLayer(CapybaraModel.LAYER)), 0.6F);
    }

    @Override
    public ResourceLocation getTextureLocation(CapybaraEntity capybara) {
        return (capybara.isResting() ? RESTING : COATS).get(capybara.getCoat());
    }

    @Override
    protected void scale(CapybaraEntity capybara, PoseStack pose, float partialTick) {
        float scale = capybara.isBaby() ? CapybaraModel.SCALE * PUP_SCALE : CapybaraModel.SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(CapybaraEntity capybara, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = capybara.isBaby() ? 0.3F : 0.6F;
        super.render(capybara, entityYaw, partialTick, pose, buffers, light);
    }
}
