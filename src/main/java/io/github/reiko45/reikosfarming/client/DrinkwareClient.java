package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Drinkware's client side: glasses standing on tables, and full glasses in hand tinted the colour of what's in them. */
public final class DrinkwareClient {
    private DrinkwareClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Drinkware.DRINKWARE_BLOCK_ENTITY.get(), DrinkwareRenderer::new));
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> DrinkwareRenderer.models().forEach(event::register));
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(
                (stack, tintIndex) -> tintIndex == 0 ? FastColor.ARGB32.opaque(liquidColor(stack)) : -1,
                Drinkware.FILLED_MUG.get(), Drinkware.FILLED_WINE_GLASS.get(), Drinkware.FILLED_SHOT_GLASS.get()));
    }

    /** The colour of what's poured in a full glass, or of the drink its kind is usually filled with. */
    private static int liquidColor(ItemStack stack) {
        Item drink = Drinkware.drinkIn(stack);
        if (drink != null) {
            return Drinkware.colorOf(drink);
        }
        return Drinkware.kindOf(stack) == DrinkwareKind.WINE_GLASS ? 0x7A1029 : 0xD08A2B;
    }
}
