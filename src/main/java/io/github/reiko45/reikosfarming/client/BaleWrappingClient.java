package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.tractor.BaleWrapItem;
import io.github.reiko45.reikosfarming.tractor.BaleWrapping;
import io.github.reiko45.reikosfarming.tractor.WrappedBaleBlock;
import io.github.reiko45.reikosfarming.tractor.WrappedBaleItem;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * The Bale Wrapper's and Bale Stacker's models and the wrapper's bin; and the colours of Bale Wrap and the bales wrapped in it,
 * which are drawn in one grey film tinted the colour of the wrap.
 */
public final class BaleWrappingClient {
    private BaleWrappingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(BaleWrapperModel.LAYER, BaleWrapperModel::createBodyLayer);
            event.registerLayerDefinition(BaleStackerModel.LAYER, BaleStackerModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(BaleWrapping.BALE_WRAPPER_ENTITY.get(), BaleWrapperRenderer::new);
            event.registerEntityRenderer(BaleWrapping.BALE_STACKER_ENTITY.get(), BaleStackerRenderer::new);
        });
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(BaleWrapping.BALE_WRAPPER_MENU.get(), ContainerScreen::new));
        // The film (tint 0) in its colour; the hay showing at a bale's ends and a roll's cardboard core keep theirs.
        modEventBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register((state, level, pos, tintIndex) ->
                        tintIndex == 0 ? FastColor.ARGB32.opaque(state.getValue(WrappedBaleBlock.WRAP).rgb()) : -1,
                BaleWrapping.WRAPPED_BALE.get(), BaleWrapping.HAYLAGE_BALE.get()));
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> {
            event.register((stack, tintIndex) -> tintIndex == 0 ? FastColor.ARGB32.opaque(WrappedBaleItem.color(stack).rgb()) : -1,
                    BaleWrapping.WRAPPED_BALE_ITEM.get(), BaleWrapping.HAYLAGE_BALE_ITEM.get());
            BaleWrapping.WRAPS.values().forEach(wrap -> event.register((stack, tintIndex) -> tintIndex == 0
                    ? FastColor.ARGB32.opaque(((BaleWrapItem) stack.getItem()).color().rgb()) : -1, (Item) wrap.get()));
        });
    }
}
