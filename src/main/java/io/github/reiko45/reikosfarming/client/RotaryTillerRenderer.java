package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.RotaryTillerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws a Rotary Tiller like any attachment, with its rotor spinning and its hopper heaped as high as it's full of compost. */
public class RotaryTillerRenderer extends AttachmentRenderer<RotaryTillerEntity> {
    private final RotaryTillerModel model;

    public RotaryTillerRenderer(EntityRendererProvider.Context context) {
        this(context, new RotaryTillerModel(context.bakeLayer(RotaryTillerModel.LAYER)));
    }

    private RotaryTillerRenderer(EntityRendererProvider.Context context, RotaryTillerModel model) {
        super(context, model, ReikosFarming.id("textures/entity/rotary_tiller.png"));
        this.model = model;
        this.shadowRadius = 1.2F;
    }

    @Override
    public void render(RotaryTillerEntity tiller, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight) {
        model.turnRotor(tiller.rotor(partialTick));
        model.showCompost(Math.min(1.0F, tiller.compost() / (float) RotaryTillerEntity.HOPPER_SHOWS_FULL));
        super.render(tiller, entityYaw, partialTick, poseStack, buffers, packedLight);
    }
}
