package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deer.FallowDeerEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a fallow deer in its coat, and a fawn small and spotted, whatever coat it'll grow into. */
public class FallowDeerRenderer extends MobRenderer<FallowDeerEntity, FallowDeerModel> {
    private static final Map<FallowDeerEntity.Variant, ResourceLocation> COATS = new EnumMap<>(FallowDeerEntity.Variant.class);
    private static final ResourceLocation FAWN = ReikosFarming.id("textures/entity/fallow_deer/fawn.png");
    private static final float FAWN_SCALE = 0.55F;

    static {
        for (FallowDeerEntity.Variant variant : FallowDeerEntity.Variant.values()) {
            COATS.put(variant, ReikosFarming.id("textures/entity/fallow_deer/" + variant.getSerializedName() + ".png"));
        }
    }

    public FallowDeerRenderer(EntityRendererProvider.Context context) {
        super(context, new FallowDeerModel(context.bakeLayer(FallowDeerModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(FallowDeerEntity deer) {
        return deer.isBaby() ? FAWN : COATS.get(deer.getVariant());
    }

    @Override
    protected void scale(FallowDeerEntity deer, PoseStack pose, float partialTick) {
        float scale = deer.isBaby() ? FAWN_SCALE * FallowDeerModel.SCALE : FallowDeerModel.SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(FallowDeerEntity deer, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = deer.isBaby() ? 0.3F : 0.5F;
        super.render(deer, entityYaw, partialTick, pose, buffers, light);
    }
}
