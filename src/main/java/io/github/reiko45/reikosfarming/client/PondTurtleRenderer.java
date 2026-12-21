package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtleEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a painted turtle, a red-eared slider or a snapping turtle (half as big again), a hatchling tiny. */
public class PondTurtleRenderer extends MobRenderer<PondTurtleEntity, PondTurtleModel> {
    private static final Map<PondTurtleEntity.Variant, ResourceLocation> TEXTURES = new EnumMap<>(PondTurtleEntity.Variant.class);
    private static final float SCALE = 0.75F;
    private static final float HATCHLING_SCALE = 0.4F;

    static {
        for (PondTurtleEntity.Variant variant : PondTurtleEntity.Variant.values()) {
            TEXTURES.put(variant, ReikosFarming.id("textures/entity/pond_turtle/" + variant.getSerializedName() + ".png"));
        }
    }

    public PondTurtleRenderer(EntityRendererProvider.Context context) {
        super(context, new PondTurtleModel(context.bakeLayer(PondTurtleModel.LAYER)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(PondTurtleEntity turtle) {
        return TEXTURES.get(turtle.getVariant());
    }

    @Override
    protected void scale(PondTurtleEntity turtle, PoseStack pose, float partialTick) {
        float scale = size(turtle);
        pose.scale(scale, scale, scale);
    }

    private static float size(PondTurtleEntity turtle) {
        float scale = turtle.isSnapper() ? SCALE * PondTurtleEntity.SNAPPER_SCALE : SCALE;
        return turtle.isBaby() ? scale * HATCHLING_SCALE : scale;
    }

    @Override
    public void render(PondTurtleEntity turtle, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = 0.4F * size(turtle);
        super.render(turtle, entityYaw, partialTick, pose, buffers, light);
    }
}
