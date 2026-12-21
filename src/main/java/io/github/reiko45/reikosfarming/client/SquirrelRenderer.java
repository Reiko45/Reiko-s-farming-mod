package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.squirrel.SquirrelEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a squirrel in its coat, a nut in its mouth when it has one; a kit small. */
public class SquirrelRenderer extends MobRenderer<SquirrelEntity, SquirrelModel> {
    private static final Map<SquirrelEntity.Coat, ResourceLocation> COATS = new EnumMap<>(SquirrelEntity.Coat.class);
    private static final float SCALE = 0.65F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.2F;

    static {
        for (SquirrelEntity.Coat coat : SquirrelEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/squirrel/" + coat.getSerializedName() + ".png"));
        }
    }

    public SquirrelRenderer(EntityRendererProvider.Context context) {
        super(context, new SquirrelModel(context.bakeLayer(SquirrelModel.LAYER)), SHADOW);
        addLayer(new MouthItemLayer<>(this, context.getItemInHandRenderer(), SquirrelEntity::getCarried, 0.5F));
    }

    @Override
    public ResourceLocation getTextureLocation(SquirrelEntity animal) {
        return COATS.get(animal.getCoat());
    }

    @Override
    protected void scale(SquirrelEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(SquirrelEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
