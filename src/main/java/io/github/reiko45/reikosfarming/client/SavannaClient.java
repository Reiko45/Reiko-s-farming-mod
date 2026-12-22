package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The savanna's herds and the big cats on the client: their models and renderers. */
public final class SavannaClient {
    private SavannaClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(ElephantModel.LAYER, SavannaLayers::elephant);
            event.registerLayerDefinition(GiraffeModel.LAYER, SavannaLayers::giraffe);
            event.registerLayerDefinition(ZebraModel.LAYER, SavannaLayers::zebra);
            event.registerLayerDefinition(RhinoModel.LAYER, SavannaLayers::rhino);
            event.registerLayerDefinition(BigCatModel.LION, BigCatLayers::lion);
            event.registerLayerDefinition(BigCatModel.LIONESS, BigCatLayers::lioness);
            event.registerLayerDefinition(BigCatModel.TIGER, BigCatLayers::tiger);
            event.registerLayerDefinition(BigCatModel.LEOPARD, BigCatLayers::leopard);
            event.registerLayerDefinition(BigCatModel.COUGAR, BigCatLayers::cougar);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Savanna.ELEPHANT.get(), context -> new SafariRenderer<>(context,
                    new ElephantModel(context.bakeLayer(ElephantModel.LAYER)), "elephant", 1.0F, 1.4F));
            event.registerEntityRenderer(Savanna.GIRAFFE.get(), context -> new SafariRenderer<>(context,
                    new GiraffeModel(context.bakeLayer(GiraffeModel.LAYER)), "giraffe", GiraffeModel.SCALE, 0.9F));
            event.registerEntityRenderer(Savanna.ZEBRA.get(), context -> new SafariRenderer<>(context,
                    new ZebraModel(context.bakeLayer(ZebraModel.LAYER)), "zebra", ZebraModel.SCALE, 0.65F));
            event.registerEntityRenderer(Savanna.RHINO.get(), context -> new SafariRenderer<>(context,
                    new RhinoModel(context.bakeLayer(RhinoModel.LAYER)), "rhino", RhinoModel.SCALE, 1.1F));
            event.registerEntityRenderer(BigCats.LION.get(), SafariRenderer.Lion::new);
            event.registerEntityRenderer(BigCats.TIGER.get(), context -> cat(context, BigCatModel.TIGER, "tiger", BigCatModel.TIGER_SCALE, 0.7F));
            event.registerEntityRenderer(BigCats.LEOPARD.get(),
                    context -> cat(context, BigCatModel.LEOPARD, "leopard", BigCatModel.LEOPARD_SCALE, 0.45F));
            event.registerEntityRenderer(BigCats.COUGAR.get(),
                    context -> cat(context, BigCatModel.COUGAR, "cougar", BigCatModel.COUGAR_SCALE, 0.45F));
        });
    }

    private static <T extends BigCatEntity> SafariRenderer<T, BigCatModel<T>> cat(EntityRendererProvider.Context context,
            ModelLayerLocation layer, String kind, float scale, float shadow) {
        return new SafariRenderer<>(context, new BigCatModel<>(context.bakeLayer(layer)), kind, scale, shadow);
    }
}
