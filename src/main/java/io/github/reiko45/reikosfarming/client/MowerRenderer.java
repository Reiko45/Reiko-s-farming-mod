package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.MowerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws a Mower like any attachment, with its knife discs spinning while it's down and running. */
public class MowerRenderer extends AttachmentRenderer<MowerEntity> {
    private final MowerModel model;

    public MowerRenderer(EntityRendererProvider.Context context) {
        this(context, new MowerModel(context.bakeLayer(MowerModel.LAYER)));
    }

    private MowerRenderer(EntityRendererProvider.Context context, MowerModel model) {
        super(context, model, ReikosFarming.id("textures/entity/mower.png"));
        this.model = model;
        this.shadowRadius = 1.2F;
    }

    @Override
    public void render(MowerEntity mower, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight) {
        model.turnDiscs(mower.discs(partialTick));
        super.render(mower, entityYaw, partialTick, poseStack, buffers, packedLight);
    }
}
