package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bear.BearEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a black or grizzly bear in its coat ({@code textures/entity/bear/<coat>.png}), with the fish it has caught crosswise in
 * its jaws. A sow is a little smaller than a boar, and a cub not half her size.
 */
public class BearRenderer extends MobRenderer<BearEntity, BearModel> {
    private static final float SOW_SCALE = 0.9F;
    private static final float CUB_SCALE = 0.42F;
    private static final Map<BearEntity.Coat, ResourceLocation> COATS = new EnumMap<>(BearEntity.Coat.class);

    static {
        for (BearEntity.Coat coat : BearEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/bear/" + coat.getSerializedName() + ".png"));
        }
    }

    private final float size;
    private final float shadow;

    private BearRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, float size, float shadow) {
        super(context, new BearModel(context.bakeLayer(layer)), shadow);
        this.size = size;
        this.shadow = shadow;
        addLayer(new MouthItemLayer<>(this, context.getItemInHandRenderer(), BearEntity::getCatch, 1.5F));
    }

    public static BearRenderer blackBear(EntityRendererProvider.Context context) {
        return new BearRenderer(context, BearModel.BLACK_LAYER, 1.0F, 0.7F);
    }

    public static BearRenderer grizzly(EntityRendererProvider.Context context) {
        return new BearRenderer(context, BearModel.GRIZZLY_LAYER, 1.25F, 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(BearEntity bear) {
        return COATS.get(bear.getCoat());
    }

    private float sizeOf(BearEntity bear) {
        return size * (bear.isBaby() ? CUB_SCALE : bear.isMale() ? 1.0F : SOW_SCALE);
    }

    @Override
    protected void scale(BearEntity bear, PoseStack pose, float partialTick) {
        float scale = sizeOf(bear);
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(BearEntity bear, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = shadow * sizeOf(bear) / size;
        super.render(bear, entityYaw, partialTick, pose, buffers, light);
    }
}
