package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.BalerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws a Hay Baler like any attachment, with as many of the bales in its chamber on its back as it has room to show. */
public class BalerRenderer extends AttachmentRenderer<BalerEntity> {
    private final BalerModel model;

    public BalerRenderer(EntityRendererProvider.Context context) {
        this(context, new BalerModel(context.bakeLayer(BalerModel.LAYER)));
    }

    private BalerRenderer(EntityRendererProvider.Context context, BalerModel model) {
        super(context, model, ReikosFarming.id("textures/entity/baler.png"));
        this.model = model;
    }

    @Override
    public void render(BalerEntity baler, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        model.showBales(baler.bales());
        super.render(baler, entityYaw, partialTick, poseStack, buffers, packedLight);
    }
}
