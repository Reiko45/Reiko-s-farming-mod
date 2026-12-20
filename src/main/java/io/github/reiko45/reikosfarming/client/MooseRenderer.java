package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.elk.MooseEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a moose, a bit bigger than its model (they're huge), in its coat; a calf small and ginger, whatever coat it'll grow into. */
public class MooseRenderer extends MobRenderer<MooseEntity, MooseModel> {
    private static final ResourceLocation[] COATS = new ResourceLocation[MooseEntity.COATS.length];
    private static final ResourceLocation CALF = ReikosFarming.id("textures/entity/moose/calf.png");
    private static final float SCALE = 1.15F;
    private static final float CALF_SCALE = 0.55F;

    static {
        for (int i = 0; i < COATS.length; i++) {
            COATS[i] = ReikosFarming.id("textures/entity/moose/" + MooseEntity.COATS[i] + ".png");
        }
    }

    public MooseRenderer(EntityRendererProvider.Context context) {
        super(context, new MooseModel(context.bakeLayer(MooseModel.LAYER)), 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(MooseEntity moose) {
        return moose.isBaby() ? CALF : COATS[Math.floorMod(moose.getCoat(), COATS.length)];
    }

    @Override
    protected void scale(MooseEntity moose, PoseStack pose, float partialTick) {
        float scale = moose.isBaby() ? CALF_SCALE * SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(MooseEntity moose, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = moose.isBaby() ? 0.45F : 0.9F;
        super.render(moose, entityYaw, partialTick, pose, buffers, light);
    }
}
