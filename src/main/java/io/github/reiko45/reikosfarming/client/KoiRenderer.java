package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.koi.KoiEntity;
import io.github.reiko45.reikosfarming.koi.KoiVariety;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Draws a koi in the colours of its variety; a fry is half size, already showing them. */
public class KoiRenderer extends FarmFishRenderer {
    private static final Map<KoiVariety, ResourceLocation> TEXTURES = new EnumMap<>(KoiVariety.class);

    static {
        for (KoiVariety variety : KoiVariety.values()) {
            TEXTURES.put(variety, ReikosFarming.id("textures/entity/fish/koi/" + variety.getSerializedName() + ".png"));
        }
    }

    public KoiRenderer(EntityRendererProvider.Context context) {
        super(context, FarmFishModel.KOI_LAYER, "koi/kohaku");
    }

    @Override
    public ResourceLocation getTextureLocation(FarmFishEntity fish) {
        return fish instanceof KoiEntity koi ? TEXTURES.get(koi.getVariety()) : super.getTextureLocation(fish);
    }
}
