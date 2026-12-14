package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a mouse in its coat. */
public class MouseRenderer extends MobRenderer<MouseEntity, MouseModel> {
    private static final Map<MouseEntity.Variant, ResourceLocation> COATS = new EnumMap<>(MouseEntity.Variant.class);

    static {
        for (MouseEntity.Variant variant : MouseEntity.Variant.values()) {
            COATS.put(variant, ReikosFarming.id("textures/entity/mouse/" + variant.getSerializedName() + ".png"));
        }
    }

    public MouseRenderer(EntityRendererProvider.Context context) {
        super(context, new MouseModel(context.bakeLayer(MouseModel.LAYER)), 0.15F);
    }

    @Override
    public ResourceLocation getTextureLocation(MouseEntity mouse) {
        return COATS.get(mouse.getVariant());
    }
}
