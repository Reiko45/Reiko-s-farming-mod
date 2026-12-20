package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pigeon.PigeonEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a pigeon in its colour, at 0.65 size; a squab is smaller, with a squab's sparse yellow down. */
public class PigeonRenderer extends MobRenderer<PigeonEntity, PigeonModel> {
    private static final Map<PigeonEntity.Variant, ResourceLocation> PLUMAGES = new EnumMap<>(PigeonEntity.Variant.class);
    private static final ResourceLocation SQUAB = ReikosFarming.id("textures/entity/pigeon/squab.png");
    public static final float SCALE = 0.65F;

    static {
        for (PigeonEntity.Variant variant : PigeonEntity.Variant.values()) {
            PLUMAGES.put(variant, ReikosFarming.id("textures/entity/pigeon/" + variant.getSerializedName() + ".png"));
        }
    }

    public PigeonRenderer(EntityRendererProvider.Context context) {
        super(context, new PigeonModel(context.bakeLayer(PigeonModel.LAYER)), 0.25F);
    }

    /** The skin of a pigeon of {@code variant}, or of a squab. */
    public static ResourceLocation texture(PigeonEntity.Variant variant, boolean squab) {
        return squab ? SQUAB : PLUMAGES.get(variant);
    }

    @Override
    public ResourceLocation getTextureLocation(PigeonEntity pigeon) {
        return texture(pigeon.getVariant(), pigeon.isBaby());
    }

    @Override
    protected void scale(PigeonEntity pigeon, PoseStack pose, float partialTick) {
        float scale = pigeon.isBaby() ? SCALE * 0.6F : SCALE;
        pose.scale(scale, scale, scale);
    }
}
