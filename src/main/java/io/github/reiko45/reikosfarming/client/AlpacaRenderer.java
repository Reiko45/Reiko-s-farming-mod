package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.AlpacaEntity;
import io.github.reiko45.reikosfarming.alpaca.AlpacaShade;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws an alpaca in its natural shade (a shorn one shows the short coat underneath), and a cria half its size. A Suri's fleece
 * is streaked into long locks in its shade, and a Paco-Vicuña wears its vicuña coat whatever its shade.
 */
public class AlpacaRenderer extends MobRenderer<AlpacaEntity, AlpacaModel> {
    private static final Map<AlpacaShade, ResourceLocation> SHADES = new EnumMap<>(AlpacaShade.class);
    private static final Map<AlpacaShade, ResourceLocation> SURI_SHADES = new EnumMap<>(AlpacaShade.class);
    private static final float SCALE = 0.9F;
    private static final float CRIA_SCALE = 0.5F;

    static {
        for (AlpacaShade shade : AlpacaShade.values()) {
            SHADES.put(shade, ReikosFarming.id("textures/entity/alpaca/" + shade.getSerializedName() + ".png"));
            SURI_SHADES.put(shade, ReikosFarming.id("textures/entity/alpaca/suri/" + shade.getSerializedName() + ".png"));
        }
    }

    public AlpacaRenderer(EntityRendererProvider.Context context) {
        super(context, new AlpacaModel(context.bakeLayer(AlpacaModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(AlpacaEntity alpaca) {
        ResourceLocation breed = BreedTextures.skin(alpaca);
        if (breed != null) {
            return breed;
        }
        return (Breeds.is(alpaca, AnimalBreed.SURI) ? SURI_SHADES : SHADES).get(alpaca.getShade());
    }

    @Override
    protected void scale(AlpacaEntity alpaca, PoseStack pose, float partialTick) {
        float scale = alpaca.isBaby() ? SCALE * CRIA_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }
}
