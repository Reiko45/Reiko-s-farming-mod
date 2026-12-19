package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.ox.Oxen;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.DyeColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Oxen and musk oxen on the client: their models and renderers, and Qiviut in its colour. */
public final class OxMuskOxClient {
    private OxMuskOxClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(OxModel.LAYER, OxModel::createBodyLayer);
            event.registerLayerDefinition(MuskOxModel.LAYER, MuskOxModel::createBodyLayer);
            event.registerLayerDefinition(MuskOxModel.QIVIUT_LAYER, MuskOxModel::createQiviutLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Oxen.ENTITY.get(), OxRenderer::new);
            event.registerEntityRenderer(MuskOxen.ENTITY.get(), MuskOxRenderer::new);
        });
        // Qiviut is a soft greyish brown, or the colour it was dyed.
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, tintIndex) -> {
            if (tintIndex != 0) {
                return -1;
            }
            DyeColor color = Dyeing.colorOf(stack);
            return FastColor.ARGB32.opaque(color != null ? color.getTextureDiffuseColor() : MuskOxen.NATURAL_QIVIUT_COLOR);
        }, MuskOxen.QIVIUT.get()));
    }
}
