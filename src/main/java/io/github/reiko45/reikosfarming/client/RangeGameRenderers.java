package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ranch.MuleDeerEntity;
import io.github.reiko45.reikosfarming.ranch.PronghornEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The renderers for mule deer and pronghorn: each in its coat, a fawn small and spotted. */
public final class RangeGameRenderers {
    private static final float FAWN_SCALE = 0.55F;

    private RangeGameRenderers() {
    }

    /** A mule deer in its winter grey or summer tawny, a fawn spotted. */
    public static class MuleDeer extends MobRenderer<MuleDeerEntity, MuleDeerModel> {
        private static final ResourceLocation[] COATS = new ResourceLocation[MuleDeerEntity.COATS.length];
        private static final ResourceLocation FAWN = ReikosFarming.id("textures/entity/mule_deer/fawn.png");

        static {
            for (int i = 0; i < COATS.length; i++) {
                COATS[i] = ReikosFarming.id("textures/entity/mule_deer/" + MuleDeerEntity.COATS[i] + ".png");
            }
        }

        public MuleDeer(EntityRendererProvider.Context context) {
            super(context, new MuleDeerModel(context.bakeLayer(MuleDeerModel.LAYER)), 0.55F);
        }

        @Override
        public ResourceLocation getTextureLocation(MuleDeerEntity deer) {
            return deer.isBaby() ? FAWN : COATS[Math.floorMod(deer.getCoat(), COATS.length)];
        }

        @Override
        protected void scale(MuleDeerEntity deer, PoseStack pose, float partialTick) {
            float scale = deer.isBaby() ? FAWN_SCALE * MuleDeerModel.SCALE : MuleDeerModel.SCALE;
            pose.scale(scale, scale, scale);
        }

        @Override
        public void render(MuleDeerEntity deer, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            shadowRadius = deer.isBaby() ? 0.3F : 0.55F;
            super.render(deer, entityYaw, partialTick, pose, buffers, light);
        }
    }

    /** A pronghorn in its tan and white, a fawn greyer. */
    public static class Pronghorn extends MobRenderer<PronghornEntity, PronghornModel> {
        private static final ResourceLocation COAT = ReikosFarming.id("textures/entity/pronghorn/tan.png");
        private static final ResourceLocation FAWN = ReikosFarming.id("textures/entity/pronghorn/fawn.png");

        public Pronghorn(EntityRendererProvider.Context context) {
            super(context, new PronghornModel(context.bakeLayer(PronghornModel.LAYER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(PronghornEntity pronghorn) {
            return pronghorn.isBaby() ? FAWN : COAT;
        }

        @Override
        protected void scale(PronghornEntity pronghorn, PoseStack pose, float partialTick) {
            float scale = pronghorn.isBaby() ? FAWN_SCALE * PronghornModel.SCALE : PronghornModel.SCALE;
            pose.scale(scale, scale, scale);
        }

        @Override
        public void render(PronghornEntity pronghorn, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            shadowRadius = pronghorn.isBaby() ? 0.3F : 0.5F;
            super.render(pronghorn, entityYaw, partialTick, pose, buffers, light);
        }
    }
}
