package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.curing.Curing;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The curing cellar on the client: the hams and sausages hanging on a Curing Rack, as solid pieces of meat, and a line on each
 * ham and sausage saying what to do with it next.
 */
public final class CuringClient {
    /** The hams and sausages that say what comes next: salt it, hang it or slice it. */
    private static final List<DeferredItem<Item>> HINTED = List.of(Curing.FRESH_HAM, Curing.SALTED_HAM, Curing.PROSCIUTTO,
            Curing.RAW_SALAMI, Curing.SALAMI, Curing.RAW_PEPPERONI, Curing.PEPPERONI);

    private CuringClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> CuringRackRenderer.MODELS.values().forEach(event::register));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Curing.CURING_RACK_BLOCK_ENTITY.get(), CuringRackRenderer::new));
        NeoForge.EVENT_BUS.addListener(CuringClient::addHint);
    }

    private static void addHint(ItemTooltipEvent event) {
        for (DeferredItem<Item> item : HINTED) {
            if (event.getItemStack().is(item.get())) {
                event.getToolTip().add(1, Component.translatable(item.get().getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
                return;
            }
        }
    }
}
