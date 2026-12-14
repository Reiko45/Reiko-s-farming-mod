package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.pie.PieBlockEntity;
import io.github.reiko45.reikosfarming.pie.PieFillings;
import io.github.reiko45.reikosfarming.pie.PieItem;
import io.github.reiko45.reikosfarming.pie.PieKind;
import io.github.reiko45.reikosfarming.pie.PieBlock;
import io.github.reiko45.reikosfarming.pie.RawPieItem;
import io.github.reiko45.reikosfarming.worldbread.WorldBreads;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Bread from around the world and pies on the client: what lies on a Griddle, and pies and quiches drawn in the colours of their
 * fillings (tint 1 of the item, tint 0 of the block), worked out from the filling's own picture as sandwiches are (see
 * {@link KitchenClient#fillingColor}).
 */
public final class WorldBreadClient {
    private WorldBreadClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(WorldBreads.GRIDDLE_BLOCK_ENTITY.get(), GriddleRenderer::new));
        modEventBus.addListener(WorldBreadClient::registerItemColors);
        modEventBus.addListener(WorldBreadClient::registerBlockColors);
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        for (PieKind kind : PieKind.values()) {
            event.register(WorldBreadClient::pieTint, kind.raw().get(), kind.item().get());
        }
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> tintIndex != 0 ? -1
                        : fillingTint(((PieBlock) state.getBlock()).kind(), PieBlockEntity.fillingAt(level, pos)),
                Arrays.stream(PieKind.values()).map(kind -> (Block) kind.block().get()).toArray(Block[]::new));
    }

    /** Tint 1, the filling, in the filling's colour; the crust and dish keep their own. */
    private static int pieTint(ItemStack stack, int tintIndex) {
        if (tintIndex != 1) {
            return -1;
        }
        PieKind kind = stack.getItem() instanceof PieItem pie ? pie.kind() : stack.getItem() instanceof RawPieItem raw ? raw.kind() : PieKind.FRUIT;
        return fillingTint(kind, PieFillings.fillingOf(stack));
    }

    private static int fillingTint(PieKind kind, @Nullable Item filling) {
        return FastColor.ARGB32.opaque(filling == null ? kind.defaultColor() : KitchenClient.fillingColor(filling));
    }
}
