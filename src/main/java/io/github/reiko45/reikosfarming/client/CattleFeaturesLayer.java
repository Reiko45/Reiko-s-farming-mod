package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;

/** The ears, nose, horns, udder, haunches and tail of a cow of a breed ({@link CattleFeaturesModel}), over its skin. */
public class CattleFeaturesLayer extends RenderLayer<Cow, CowModel<Cow>> {
    private static final Map<AnimalBreed, ResourceLocation> TEXTURES = new EnumMap<>(AnimalBreed.class);

    static {
        for (AnimalBreed breed : new AnimalBreed[] {AnimalBreed.HOLSTEIN, AnimalBreed.JERSEY, AnimalBreed.ANGUS, AnimalBreed.HEREFORD}) {
            TEXTURES.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_features.png"));
        }
    }

    private final CattleFeaturesModel model;

    public CattleFeaturesLayer(RenderLayerParent<Cow, CowModel<Cow>> parent, EntityModelSet models) {
        super(parent);
        this.model = new CattleFeaturesModel(models.bakeLayer(CattleFeaturesModel.LAYER));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Cow cow, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ResourceLocation texture = TEXTURES.get(Breeds.breed(cow));
        if (texture != null && cow.getType() == EntityType.COW) {
            coloredCutoutModelCopyLayerRender(getParentModel(), model, texture, pose, buffers, light, cow, limbSwing, limbSwingAmount,
                    ageInTicks, netHeadYaw, headPitch, partialTick, -1);
        }
    }
}
