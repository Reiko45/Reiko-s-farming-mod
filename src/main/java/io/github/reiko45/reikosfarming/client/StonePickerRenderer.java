package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.StonePickerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws a Stone Picker like any attachment, its reel rolling while it's down, with its bin as full of stones as it is. */
public class StonePickerRenderer extends AttachmentRenderer<StonePickerEntity> {
    private final StonePickerModel model;

    public StonePickerRenderer(EntityRendererProvider.Context context) {
        this(context, new StonePickerModel(context.bakeLayer(StonePickerModel.LAYER)));
    }

    private StonePickerRenderer(EntityRendererProvider.Context context, StonePickerModel model) {
        super(context, model, ReikosFarming.id("textures/entity/stone_picker.png"));
        this.model = model;
        this.shadowRadius = 1.0F;
    }

    @Override
    public void render(StonePickerEntity picker, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight) {
        model.fillBin(picker.fill());
        super.render(picker, entityYaw, partialTick, poseStack, buffers, packedLight);
    }
}
