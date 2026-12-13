package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.icehouse.ChilledDrinks;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** The ice house's and the Fish Trap's client side: drinks standing in an Ice Box, the catch in a trap, and chilled tooltips. */
public final class IceHouseClient {
    private IceHouseClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(IceHouse.ICE_BOX_BLOCK_ENTITY.get(), IceBoxRenderer::new);
            event.registerBlockEntityRenderer(FishTraps.FISH_TRAP_BLOCK_ENTITY.get(), FishTrapRenderer::new);
        });
        NeoForge.EVENT_BUS.addListener(IceHouseClient::onTooltip);
    }

    /** A chilled drink says what chilling does, under its name. */
    private static void onTooltip(ItemTooltipEvent event) {
        if (ChilledDrinks.isChilled(event.getItemStack()) && !event.getToolTip().isEmpty()) {
            event.getToolTip().add(1, Component.translatable("item.reikosfarming.chilled.hint").withStyle(ChatFormatting.AQUA));
        }
    }
}
