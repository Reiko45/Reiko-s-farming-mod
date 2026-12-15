package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.HedgeCutterEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws a Hedge Cutter like any attachment, its arm out to the side it works and its flails spinning while it's down. */
public class HedgeCutterRenderer extends AttachmentRenderer<HedgeCutterEntity> {
    private final HedgeCutterModel model;

    public HedgeCutterRenderer(EntityRendererProvider.Context context) {
        this(context, new HedgeCutterModel(context.bakeLayer(HedgeCutterModel.LAYER)));
    }

    private HedgeCutterRenderer(EntityRendererProvider.Context context, HedgeCutterModel model) {
        super(context, model, ReikosFarming.id("textures/entity/hedge_cutter.png"));
        this.model = model;
        this.shadowRadius = 0.8F;
    }

    @Override
    public void render(HedgeCutterEntity cutter, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight) {
        model.pose(cutter.side(partialTick), cutter.rotor(partialTick));
        super.render(cutter, entityYaw, partialTick, poseStack, buffers, packedLight);
    }
}
