package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.CombineEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws a combine like any attachment, with as many of the filled sacks on its platform as it has room to show. */
public class CombineRenderer extends AttachmentRenderer<CombineEntity> {
    private final CombineModel model;

    public CombineRenderer(EntityRendererProvider.Context context) {
        this(context, new CombineModel(context.bakeLayer(CombineModel.LAYER)));
    }

    private CombineRenderer(EntityRendererProvider.Context context, CombineModel model) {
        super(context, model, ReikosFarming.id("textures/entity/combine.png"));
        this.model = model;
        this.shadowRadius = 1.4F;
    }

    @Override
    public void render(CombineEntity combine, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        model.showSacks(combine.sacks());
        super.render(combine, entityYaw, partialTick, poseStack, buffers, packedLight);
    }
}
