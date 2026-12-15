package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.TedderEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws a Tedder like any attachment, with its rotors spinning while it's down and its windrow board down while it rakes. */
public class TedderRenderer extends AttachmentRenderer<TedderEntity> {
    private final TedderModel model;

    public TedderRenderer(EntityRendererProvider.Context context) {
        this(context, new TedderModel(context.bakeLayer(TedderModel.LAYER)));
    }

    private TedderRenderer(EntityRendererProvider.Context context, TedderModel model) {
        super(context, model, ReikosFarming.id("textures/entity/tedder.png"));
        this.model = model;
        this.shadowRadius = 1.2F;
    }

    @Override
    public void render(TedderEntity tedder, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight) {
        model.turnRotors(tedder.rotors(partialTick));
        model.lowerBoard(tedder.board(partialTick));
        super.render(tedder, entityYaw, partialTick, poseStack, buffers, packedLight);
    }
}
