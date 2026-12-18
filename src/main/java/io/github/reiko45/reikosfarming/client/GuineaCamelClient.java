package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.camel.Camels;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import net.minecraft.client.model.CamelModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.item.DyeColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Guinea fowl and camels on the client: the guinea fowl's model and renderer, a camel's breed coat (and a Bactrian's humps), its
 * hair and saddlebags, and Camel Hair in its colour.
 */
public final class GuineaCamelClient {
    private GuineaCamelClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(GuineaFowlModel.LAYER, GuineaFowlModel::createBodyLayer);
            event.registerLayerDefinition(CamelBreedLayer.LAYER, CamelBreedLayer::createLayer);
            event.registerLayerDefinition(CamelCoatLayer.LAYER, CamelCoatLayer::createLayer);
            event.registerLayerDefinition(CamelPackLayer.LAYER, CamelPackLayer::createLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(GuineaFowl.ENTITY.get(), GuineaFowlRenderer::new));
        modEventBus.addListener(GuineaCamelClient::addCamelLayers);
        // Camel Hair is natural tawny, or the colour it was dyed.
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, tintIndex) -> {
            if (tintIndex != 0) {
                return -1;
            }
            DyeColor color = Dyeing.colorOf(stack);
            return FastColor.ARGB32.opaque(color != null ? color.getTextureDiffuseColor() : YarnKind.CAMEL.naturalColor());
        }, Camels.CAMEL_HAIR.get()));
    }

    @SuppressWarnings("unchecked")
    private static void addCamelLayers(EntityRenderersEvent.AddLayers event) {
        if (event.getRenderer(EntityType.CAMEL) instanceof LivingEntityRenderer<?, ?> renderer
                && renderer.getModel() instanceof CamelModel<?>) {
            var camel = (LivingEntityRenderer<Camel, CamelModel<Camel>>) renderer;
            camel.addLayer(new CamelBreedLayer(camel, event.getEntityModels()));
            camel.addLayer(new CamelCoatLayer(camel, event.getEntityModels()));
            camel.addLayer(new CamelPackLayer(camel, event.getEntityModels()));
        }
    }
}
