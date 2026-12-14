package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** The tea house and herb preserves on the client: a cup of tea in hand tinted the colour of the tea, and what food was seasoned with. */
public final class TeaHouseClient {
    /** The colour of a teacup with nothing known in it: black tea. */
    private static final int TEA_COLOR = 0x9A5524;

    private TeaHouseClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(
                (stack, tintIndex) -> tintIndex == 0 ? FastColor.ARGB32.opaque(teaColor(stack)) : -1, TeaHouse.FILLED_TEACUP.get()));
        NeoForge.EVENT_BUS.addListener(TeaHouseClient::onTooltip);
    }

    private static int teaColor(ItemStack stack) {
        Item drink = Drinkware.drinkIn(stack);
        return drink != null ? Drinkware.colorOf(drink) : TEA_COLOR;
    }

    /** "Seasoned with Basil Oil". */
    private static void onTooltip(ItemTooltipEvent event) {
        Item seasoning = event.getItemStack().get(HerbPreserves.SEASONED.get());
        if (seasoning != null) {
            event.getToolTip().add(Component.translatable("tooltip.reikosfarming.seasoned", seasoning.getDescription())
                    .withStyle(ChatFormatting.DARK_GREEN));
        }
    }
}
