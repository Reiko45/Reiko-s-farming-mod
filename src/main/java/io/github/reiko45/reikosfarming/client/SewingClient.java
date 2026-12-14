package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.sewing.FabricBlockEntity;
import io.github.reiko45.reikosfarming.sewing.FabricColors;
import io.github.reiko45.reikosfarming.sewing.FarmOverallsItem;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Sewing on the client: the Sewing Table's screen, and quilts, curtains, rugs and overalls in the colours of their cloth (tint 0
 * the main colour, tint 1 the trim), on the item and on the placed block.
 */
public final class SewingClient {
    private SewingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(Sewing.SEWING_TABLE_MENU.get(), SewingTableScreen::new));
        modEventBus.addListener(SewingClient::registerItemColors);
        modEventBus.addListener(SewingClient::registerBlockColors);
    }

    private static int tint(FabricColors colors, int tintIndex) {
        return switch (tintIndex) {
            case 0 -> FastColor.ARGB32.opaque(colors.main());
            case 1 -> FastColor.ARGB32.opaque(colors.trim());
            default -> -1;
        };
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tint(FabricColors.of(stack), tintIndex), Sewing.CHECKERED_QUILT_ITEM.get(),
                Sewing.STRIPED_QUILT_ITEM.get(), Sewing.STAR_QUILT_ITEM.get(), Sewing.RUG_ITEM.get(), Sewing.PILLOW_ITEM.get());
        // The curtain's rod and rings (layer 1) keep their own colour.
        event.register((stack, tintIndex) -> tintIndex == 0 ? tint(FabricColors.of(stack), 0) : -1, Sewing.CURTAIN_ITEM.get());
        event.register((stack, tintIndex) -> tintIndex == 0
                ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, FarmOverallsItem.DENIM)) : -1, (Item) Sewing.FARM_OVERALLS.get());
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        // A quilt's own colours (tints 0 and 1), and those of the pillow at its head (tints 2 and 3).
        event.register((state, level, pos, tintIndex) -> tintIndex >= 2
                        ? tint(FabricBlockEntity.pillowColorsAt(level, pos), tintIndex - 2)
                        : tint(FabricBlockEntity.colorsAt(level, pos), tintIndex),
                Sewing.QUILT_BLOCKS.stream().map(quilt -> (Block) quilt.get()).toArray(Block[]::new));
        event.register((state, level, pos, tintIndex) -> tint(FabricBlockEntity.colorsAt(level, pos), tintIndex),
                Sewing.CURTAIN.get(), Sewing.RUG.get(), Sewing.PILLOW.get());
    }
}
