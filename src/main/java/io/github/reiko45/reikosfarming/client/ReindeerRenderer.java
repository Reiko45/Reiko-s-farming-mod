package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reindeer.ReindeerEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a reindeer in its coat (brown, grey or white), and a calf a little over half its size with no antlers yet. */
public class ReindeerRenderer extends MobRenderer<ReindeerEntity, ReindeerModel> {
    private static final Map<ReindeerEntity.Variant, ResourceLocation> COATS = new EnumMap<>(ReindeerEntity.Variant.class);
    private static final float CALF_SCALE = 0.55F;

    static {
        for (ReindeerEntity.Variant variant : ReindeerEntity.Variant.values()) {
            COATS.put(variant, ReikosFarming.id("textures/entity/reindeer/" + variant.getSerializedName() + ".png"));
        }
    }

    public ReindeerRenderer(EntityRendererProvider.Context context) {
        super(context, new ReindeerModel(context.bakeLayer(ReindeerModel.LAYER)), 0.7F);
    }

    @Override
    public ResourceLocation getTextureLocation(ReindeerEntity reindeer) {
        return COATS.get(reindeer.getVariant());
    }

    @Override
    protected void scale(ReindeerEntity reindeer, PoseStack pose, float partialTick) {
        float scale = reindeer.isBaby() ? CALF_SCALE * ReindeerModel.SCALE : ReindeerModel.SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(ReindeerEntity reindeer, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = reindeer.isBaby() ? 0.4F : 0.7F;
        super.render(reindeer, entityYaw, partialTick, pose, buffers, light);
    }
}
