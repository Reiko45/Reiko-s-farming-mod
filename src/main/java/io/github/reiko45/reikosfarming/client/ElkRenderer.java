package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.ElkEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws an elk in its coat (tan or dark), and a calf small and spotted, whatever coat it'll grow into. */
public class ElkRenderer extends MobRenderer<ElkEntity, ElkModel> {
    private static final ResourceLocation[] COATS = new ResourceLocation[ElkEntity.COATS.length];
    private static final ResourceLocation CALF = ReikosFarming.id("textures/entity/elk/calf.png");
    private static final float CALF_SCALE = 0.55F;

    static {
        for (int i = 0; i < COATS.length; i++) {
            COATS[i] = ReikosFarming.id("textures/entity/elk/" + ElkEntity.COATS[i] + ".png");
        }
    }

    public ElkRenderer(EntityRendererProvider.Context context) {
        super(context, new ElkModel(context.bakeLayer(ElkModel.LAYER)), 0.7F);
    }

    @Override
    public ResourceLocation getTextureLocation(ElkEntity elk) {
        return elk.isBaby() ? CALF : COATS[Math.floorMod(elk.getCoat(), COATS.length)];
    }

    @Override
    protected void scale(ElkEntity elk, PoseStack pose, float partialTick) {
        float scale = elk.isBaby() ? CALF_SCALE * ElkModel.SCALE : ElkModel.SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(ElkEntity elk, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = elk.isBaby() ? 0.4F : 0.7F;
        super.render(elk, entityYaw, partialTick, pose, buffers, light);
    }
}
