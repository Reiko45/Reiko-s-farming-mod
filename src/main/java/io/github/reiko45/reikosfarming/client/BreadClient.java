package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breadbox.Staleness;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * The hearth and the bread on the client: what lies on a Stone Hearth Oven's floor, a Bread Box's screen, and how fresh a loaf
 * is in its tooltip.
 */
public final class BreadClient {
    private BreadClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Hearth.HEARTH_OVEN_BLOCK_ENTITY.get(), HearthOvenRenderer::new));
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(BreadBoxes.BREAD_BOX_MENU.get(), BreadBoxScreen::new));
        NeoForge.EVENT_BUS.addListener(BreadClient::onTooltip);
    }

    /** "Fresh: keeps 3 more days", or "Going stale" on its last day; Stale Bread says how to use it up. */
    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();
        if (stack.is(BreadBoxes.STALE_BREAD.get())) {
            tooltip.add(Component.translatable("item.reikosfarming.stale_bread.hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !Staleness.goesStale(stack)) {
            return;
        }
        int age = Staleness.age(stack, Staleness.today(minecraft.level));
        if (age < 0) {
            return;
        }
        int left = Staleness.staleDays() - age;
        if (left <= 1) {
            tooltip.add(Component.translatable("tooltip.reikosfarming.bread.going_stale").withStyle(ChatFormatting.YELLOW));
        } else {
            tooltip.add(Component.translatable("tooltip.reikosfarming.bread.fresh", left).withStyle(ChatFormatting.GREEN));
        }
    }
}
