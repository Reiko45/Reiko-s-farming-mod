package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wildbee.BumblebeeEntity;
import io.github.reiko45.reikosfarming.wildbee.WildBee;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a bumblebee (a queen half as big again) or a mason bee, small: the models are drawn at about half size. */
public class WildBeeRenderer<T extends WildBee> extends MobRenderer<T, WildBeeModel<T>> {
    private final ResourceLocation texture;
    private final float scale;

    public WildBeeRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String texture, float scale) {
        super(context, new WildBeeModel<>(context.bakeLayer(layer)), 0.1F);
        this.texture = ReikosFarming.id("textures/entity/" + texture + ".png");
        this.scale = scale;
    }

    public static WildBeeRenderer<BumblebeeEntity> bumblebee(EntityRendererProvider.Context context) {
        return new WildBeeRenderer<>(context, WildBeeModel.BUMBLEBEE, "bumblebee", 0.5F);
    }

    public static WildBeeRenderer<io.github.reiko45.reikosfarming.wildbee.MasonBeeEntity> masonBee(EntityRendererProvider.Context context) {
        return new WildBeeRenderer<>(context, WildBeeModel.MASON_BEE, "mason_bee", 0.45F);
    }

    @Override
    protected void scale(T bee, PoseStack poseStack, float partialTick) {
        float size = bee instanceof BumblebeeEntity bumblebee && bumblebee.isQueen() ? scale * BumblebeeEntity.QUEEN_SCALE : scale;
        poseStack.scale(size, size, size);
    }

    @Override
    public ResourceLocation getTextureLocation(T bee) {
        return texture;
    }
}
