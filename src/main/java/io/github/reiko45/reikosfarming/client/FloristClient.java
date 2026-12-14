package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.florist.Arrangement;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.florist.WreathBlockEntity;
import io.github.reiko45.reikosfarming.pepper.Heat;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Hot peppers and flower farming on the client: how hot a pepper, sauce or spiced food is on its tooltip; bouquets and wreaths in
 * the colours of their flowers (tint 0 is the greenery, 1 to 3 the flowers); what's on a Florist's Bench, in a Flower Vase and
 * in a Flower Frame; and Pressed Flowers drawn as the flower they were.
 */
public final class FloristClient {
    private FloristClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FloristClient::registerItemColors);
        modEventBus.addListener(FloristClient::registerBlockColors);
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Floristry.FLORIST_BENCH_BLOCK_ENTITY.get(), FloristRenderers.Bench::new);
            event.registerBlockEntityRenderer(Floristry.FLOWER_VASE_BLOCK_ENTITY.get(), FloristRenderers.Vase::new);
            event.registerBlockEntityRenderer(Floristry.FLOWER_FRAME_BLOCK_ENTITY.get(), FloristRenderers.Frame::new);
        });
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(PressedFlowerRenderer.CARD));
        modEventBus.addListener(FloristClient::registerClientExtensions);
        NeoForge.EVENT_BUS.addListener(FloristClient::onTooltip);
    }

    /** Tint 0 untouched; tints 1 to 3 the arrangement's three colours. */
    private static int tint(Arrangement arrangement, int tintIndex) {
        if (tintIndex < 1 || tintIndex > 3) {
            return -1;
        }
        return FastColor.ARGB32.opaque(arrangement.colors()[tintIndex - 1]);
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tint(stack.getOrDefault(Floristry.ARRANGEMENT.get(), Arrangement.EMPTY), tintIndex),
                Floristry.BOUQUET.get(), Floristry.WREATH_ITEM.get());
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> tint(WreathBlockEntity.arrangementAt(level, pos), tintIndex), Floristry.WREATH.get());
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private PressedFlowerRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new PressedFlowerRenderer();
                }
                return renderer;
            }
        }, Floristry.PRESSED_FLOWER_ITEM.get());
    }

    /** "Heat: Hot" on a pepper or a sauce, and "Spiced: Hot" on food spiced with a sauce. */
    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Heat spiced = stack.get(HotPeppers.SPICED.get());
        Heat heat = spiced != null ? spiced : HotPeppers.heatOf(stack);
        if (heat == null || event.getToolTip().isEmpty()) {
            return;
        }
        event.getToolTip().add(1, Component.translatable(spiced != null ? "tooltip.reikosfarming.spiced" : "tooltip.reikosfarming.heat",
                heat.label()));
    }
}
