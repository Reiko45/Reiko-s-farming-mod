package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The herding breeds on the client: the Border Collie's and Corgi's models, drawn in their coats and collars. */
public final class HerdingDogClient {
    private HerdingDogClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(BorderCollieModel.LAYER, BorderCollieModel::createBodyLayer);
            event.registerLayerDefinition(CorgiModel.LAYER, CorgiModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(HerdingDogs.BORDER_COLLIE.get(), context -> new FarmDogRenderer<>(context,
                    new BorderCollieModel(context.bakeLayer(BorderCollieModel.LAYER)), "border_collie", 0.45F,
                    BorderCollieModel.SCALE, BorderCollieModel.SCALE * 0.55F));
            event.registerEntityRenderer(HerdingDogs.CORGI.get(), context -> new FarmDogRenderer<>(context,
                    new CorgiModel(context.bakeLayer(CorgiModel.LAYER)), "corgi", 0.42F, CorgiModel.SCALE, CorgiModel.SCALE * 0.6F));
        });
    }
}
