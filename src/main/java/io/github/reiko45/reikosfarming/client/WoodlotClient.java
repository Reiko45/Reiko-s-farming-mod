package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.woodlot.CoppiceStoolBlock;
import io.github.reiko45.reikosfarming.woodlot.CoppiceWood;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * The woodlot on the client: a coppice stool's shoots are coloured like the leaves of its tree, the biome's green for oak, jungle,
 * acacia and dark oak, and the fixed greens of spruce, birch and mangrove. Cherry keeps its own pink.
 */
public final class WoodlotClient {
    private WoodlotClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(WoodlotClient::registerBlockColors);
        modEventBus.addListener(WoodlotClient::registerItemColors);
    }

    /** The colour of {@code wood}'s leaves at {@code pos}, or in no particular biome if there's no level. */
    public static int leafColor(CoppiceWood wood, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        return switch (wood.tint()) {
            case FOLIAGE -> level != null && pos != null ? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.getDefaultColor();
            case EVERGREEN -> FoliageColor.getEvergreenColor();
            case BIRCH -> FoliageColor.getBirchColor();
            case MANGROVE -> FoliageColor.getMangroveColor();
            case NONE -> -1;
        };
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> tintIndex == 0 && state.getBlock() instanceof CoppiceStoolBlock stool
                ? leafColor(stool.wood(), level, pos) : -1, Woodlot.stools().toArray(Block[]::new));
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        for (CoppiceWood wood : CoppiceWood.values()) {
            event.register((stack, tintIndex) -> tintIndex == 0 ? 0xFF000000 | leafColor(wood, null, null) : -1,
                    Woodlot.stoolItem(wood).get());
        }
    }
}
