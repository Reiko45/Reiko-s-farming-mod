package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.otter.OtterEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a river otter in its coat, a fish in its jaws when it has one; a pup small. */
public class OtterRenderer extends MobRenderer<OtterEntity, OtterModel> {
    private static final Map<OtterEntity.Coat, ResourceLocation> COATS = new EnumMap<>(OtterEntity.Coat.class);
    private static final float SCALE = 0.8F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.3F;

    static {
        for (OtterEntity.Coat coat : OtterEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/otter/" + coat.getSerializedName() + ".png"));
        }
    }

    public OtterRenderer(EntityRendererProvider.Context context) {
        super(context, new OtterModel(context.bakeLayer(OtterModel.LAYER)), SHADOW);
        addLayer(new MouthItemLayer<>(this, context.getItemInHandRenderer(), OtterEntity::getCarried, 0.75F));
    }

    @Override
    public ResourceLocation getTextureLocation(OtterEntity animal) {
        return COATS.get(animal.getCoat());
    }

    @Override
    protected void scale(OtterEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(OtterEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
