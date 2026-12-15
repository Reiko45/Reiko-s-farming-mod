package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.candy.CottonCandyItem;
import io.github.reiko45.reikosfarming.candy.CottonCandySpinnerBlock;
import io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.util.FastColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The candy kitchen and harvest decorations on the client: what's boiling in a Candy Pot and its thermometer, the floss in a
 * Cotton Candy Spinner and on Cotton Candy in its colour, and the faces carved in pumpkins, placed or held.
 */
public final class CandyDecorClient {
    private CandyDecorClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Candy.CANDY_POT_BLOCK_ENTITY.get(), CandyPotRenderer::new);
            event.registerBlockEntityRenderer(HarvestDecor.CARVED_PUMPKIN_BLOCK_ENTITY.get(), CarvedPumpkinRenderer::new);
        });
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(
                (stack, tintIndex) -> tintIndex == 1 ? FastColor.ARGB32.opaque(CottonCandyItem.color(stack)) : -1, Candy.COTTON_CANDY.get()));
        modEventBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register(
                (state, level, pos, tintIndex) -> tintIndex == 0 ? CottonCandySpinnerBlock.flossColor(level, pos) : -1,
                Candy.COTTON_CANDY_SPINNER.get()));
        modEventBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            private CarvedPumpkinRenderer.Item renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new CarvedPumpkinRenderer.Item();
                }
                return renderer;
            }
        }, HarvestDecor.CARVED_PUMPKIN_ITEM.get()));
    }
}
