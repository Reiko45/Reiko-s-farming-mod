package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.muskox.MuskOxEntity;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Draws a musk ox, a calf about half its size, and its qiviut over the top until the qiviut is combed out. */
public class MuskOxRenderer extends MobRenderer<MuskOxEntity, MuskOxModel> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/musk_ox/musk_ox.png");
    private static final ResourceLocation QIVIUT = ReikosFarming.id("textures/entity/musk_ox/qiviut.png");
    private static final float CALF_SCALE = 0.5F;

    public MuskOxRenderer(EntityRendererProvider.Context context) {
        super(context, new MuskOxModel(context.bakeLayer(MuskOxModel.LAYER)), 0.8F);
        addLayer(new QiviutLayer(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(MuskOxEntity muskOx) {
        return TEXTURE;
    }

    @Override
    protected void scale(MuskOxEntity muskOx, PoseStack pose, float partialTick) {
        float scale = muskOx.isBaby() ? MuskOxModel.SCALE * CALF_SCALE : MuskOxModel.SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(MuskOxEntity muskOx, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = muskOx.isBaby() ? 0.45F : 0.8F;
        super.render(muskOx, entityYaw, partialTick, pose, buffers, light);
    }

    /** The qiviut over the body and hump, which moves as the body does. */
    private static class QiviutLayer extends RenderLayer<MuskOxEntity, MuskOxModel> {
        private final ModelPart qiviut;

        QiviutLayer(RenderLayerParent<MuskOxEntity, MuskOxModel> parent, EntityModelSet models) {
            super(parent);
            this.qiviut = models.bakeLayer(MuskOxModel.QIVIUT_LAYER);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, MuskOxEntity muskOx, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (muskOx.isCombed() || muskOx.isInvisible()) {
                return;
            }
            qiviut.getChild("body").copyFrom(getParentModel().body);
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(QIVIUT));
            qiviut.render(pose, buffer, light, LivingEntityRenderer.getOverlayCoords(muskOx, 0.0F));
        }
    }
}
