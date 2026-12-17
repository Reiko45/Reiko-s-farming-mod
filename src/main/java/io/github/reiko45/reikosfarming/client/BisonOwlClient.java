package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.owl.BarnOwls;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.DyeColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Bison and barn owls on the client: their models and renderers, and Bison Wool in its colour. */
public final class BisonOwlClient {
    private BisonOwlClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(BisonModel.LAYER, BisonModel::createBodyLayer);
            event.registerLayerDefinition(BarnOwlModel.LAYER, BarnOwlModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Bison.ENTITY.get(), BisonRenderer::new);
            event.registerEntityRenderer(BarnOwls.ENTITY.get(), BarnOwlRenderer::new);
        });
        // Bison Wool is natural dark brown, or the colour it was dyed (white, from a white bison).
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, tintIndex) -> {
            if (tintIndex != 0) {
                return -1;
            }
            DyeColor color = Dyeing.colorOf(stack);
            return FastColor.ARGB32.opaque(color != null ? color.getTextureDiffuseColor() : Bison.NATURAL_WOOL_COLOR);
        }, Bison.BISON_WOOL.get()));
    }
}
