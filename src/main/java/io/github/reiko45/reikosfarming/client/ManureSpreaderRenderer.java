package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.ManureSpreaderEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws a Manure Spreader like any attachment, with its beaters spinning and its box heaped as high as it's full. */
public class ManureSpreaderRenderer extends AttachmentRenderer<ManureSpreaderEntity> {
    private final ManureSpreaderModel model;

    public ManureSpreaderRenderer(EntityRendererProvider.Context context) {
        this(context, new ManureSpreaderModel(context.bakeLayer(ManureSpreaderModel.LAYER)));
    }

    private ManureSpreaderRenderer(EntityRendererProvider.Context context, ManureSpreaderModel model) {
        super(context, model, ReikosFarming.id("textures/entity/manure_spreader.png"));
        this.model = model;
        this.shadowRadius = 1.1F;
    }

    @Override
    public void render(ManureSpreaderEntity spreader, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight) {
        model.turnBeaters(spreader.beaters(partialTick));
        model.showLoad(Math.min(1.0F, spreader.load() / (float) ManureSpreaderEntity.BOX_SHOWS_FULL));
        super.render(spreader, entityYaw, partialTick, poseStack, buffers, packedLight);
    }
}
