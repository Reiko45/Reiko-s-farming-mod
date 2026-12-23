package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The comb, beak, hackle, wings, tail and legs of a chicken of a breed, or a chick of one ({@link ChickenFeaturesModel}), over its skin. */
public class ChickenFeaturesLayer extends RenderLayer<Chicken, ChickenModel<Chicken>> {
    private static final Map<AnimalBreed, ResourceLocation> TEXTURES = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> CHICK_TEXTURES = new EnumMap<>(AnimalBreed.class);

    static {
        for (AnimalBreed breed : new AnimalBreed[] {AnimalBreed.LEGHORN, AnimalBreed.ARAUCANA, AnimalBreed.MARANS, AnimalBreed.ORPINGTON}) {
            TEXTURES.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_features.png"));
            CHICK_TEXTURES.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_chick_features.png"));
        }
    }

    private final ChickenFeaturesModel model;

    public ChickenFeaturesLayer(RenderLayerParent<Chicken, ChickenModel<Chicken>> parent, EntityModelSet models) {
        super(parent);
        this.model = new ChickenFeaturesModel(models.bakeLayer(ChickenFeaturesModel.LAYER));
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(ChickenFeaturesModel.LAYER, ChickenFeaturesModel::createLayer));
        modEventBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            LivingEntityRenderer<Chicken, ChickenModel<Chicken>> renderer = event.getRenderer(EntityType.CHICKEN);
            if (renderer != null) {
                renderer.addLayer(new ChickenFeaturesLayer(renderer, event.getEntityModels()));
            }
        });
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Chicken chicken, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ResourceLocation texture = (chicken.isBaby() ? CHICK_TEXTURES : TEXTURES).get(Breeds.breed(chicken));
        if (texture == null || chicken.isInvisible()) {
            return;
        }
        getParentModel().copyPropertiesTo(model);
        model.prepareMobModel(chicken, limbSwing, limbSwingAmount, partialTick);
        model.setupAnim(chicken, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        // In the model's own render type, which draws a feather's two faces each its own way round (a layer's usual one doesn't)
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(texture)), light, LivingEntityRenderer.getOverlayCoords(chicken, 0.0F));
    }
}
