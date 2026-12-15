package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a water buffalo, slate grey and mud-caked, or a calf half its size in its reddish-brown coat. */
public class WaterBuffaloRenderer extends MobRenderer<WaterBuffaloEntity, WaterBuffaloModel> {
    private static final ResourceLocation ADULT = ReikosFarming.id("textures/entity/water_buffalo/water_buffalo.png");
    private static final ResourceLocation CALF = ReikosFarming.id("textures/entity/water_buffalo/calf.png");

    public WaterBuffaloRenderer(EntityRendererProvider.Context context) {
        super(context, new WaterBuffaloModel(context.bakeLayer(WaterBuffaloModel.LAYER)), 0.8F);
    }

    @Override
    public ResourceLocation getTextureLocation(WaterBuffaloEntity buffalo) {
        return buffalo.isBaby() ? CALF : ADULT;
    }

    @Override
    protected void scale(WaterBuffaloEntity buffalo, PoseStack pose, float partialTick) {
        if (buffalo.isBaby()) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
    }

    @Override
    public void render(WaterBuffaloEntity buffalo, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        shadowRadius = buffalo.isBaby() ? 0.4F : 0.8F;
        super.render(buffalo, entityYaw, partialTick, pose, buffers, light);
    }
}
