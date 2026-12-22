package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.plains.HyenaEntity;
import io.github.reiko45.reikosfarming.plains.Plains;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The rest of the savanna's animals ({@link Plains}) on the client: their models and renderers. */
public final class PlainsClient {
    private PlainsClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(HippoModel.LAYER, PlainsLayers::hippo);
            event.registerLayerDefinition(CrocodileModel.LAYER, PlainsLayers::crocodile);
            event.registerLayerDefinition(WarthogModel.LAYER, PlainsLayers::warthog);
            event.registerLayerDefinition(WildebeestModel.LAYER, PlainsLayers::wildebeest);
            event.registerLayerDefinition(GazelleModel.LAYER, PlainsLayers::gazelle);
            event.registerLayerDefinition(BigCatModel.HYENA, PlainsLayers::hyena);
            event.registerLayerDefinition(CheetahModel.LAYER, PlainsLayers::cheetah);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Plains.HIPPO.get(), context -> new SafariRenderer<>(context,
                    new HippoModel(context.bakeLayer(HippoModel.LAYER)), "hippo", HippoModel.SCALE, 1.1F));
            event.registerEntityRenderer(Plains.CROCODILE.get(), context -> new SafariRenderer<>(context,
                    new CrocodileModel(context.bakeLayer(CrocodileModel.LAYER)), "crocodile", CrocodileModel.SCALE, 0.8F));
            event.registerEntityRenderer(Plains.WARTHOG.get(), context -> new SafariRenderer<>(context,
                    new WarthogModel(context.bakeLayer(WarthogModel.LAYER)), "warthog", WarthogModel.SCALE, 0.5F));
            event.registerEntityRenderer(Plains.WILDEBEEST.get(), context -> new SafariRenderer<>(context,
                    new WildebeestModel(context.bakeLayer(WildebeestModel.LAYER)), "wildebeest", WildebeestModel.SCALE, 0.7F));
            event.registerEntityRenderer(Plains.GAZELLE.get(), context -> new SafariRenderer<>(context,
                    new GazelleModel(context.bakeLayer(GazelleModel.LAYER)), "gazelle", GazelleModel.SCALE, 0.4F));
            // Hyena cubs are born dark, and all alike.
            event.registerEntityRenderer(Plains.HYENA.get(), context -> new SafariRenderer<HyenaEntity, BigCatModel<HyenaEntity>>(context,
                    new BigCatModel<>(context.bakeLayer(BigCatModel.HYENA), BigCatModel.Rest.HYENA), "hyena", BigCatModel.HYENA_SCALE, 0.5F) {
                @Override
                protected String picture(HyenaEntity hyena) {
                    return !hyena.isBaby() ? super.picture(hyena) : hyena.isAsleep() ? "cub_asleep" : "cub";
                }
            });
            event.registerEntityRenderer(Plains.CHEETAH.get(), context -> new SafariRenderer<>(context,
                    new CheetahModel(context.bakeLayer(CheetahModel.LAYER)), "cheetah", CheetahModel.SCALE, 0.45F));
        });
    }
}
