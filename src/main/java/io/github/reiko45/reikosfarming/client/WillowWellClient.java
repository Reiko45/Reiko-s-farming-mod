package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.basketry.Basketry;
import io.github.reiko45.reikosfarming.basketry.EggFreshness;
import io.github.reiko45.reikosfarming.well.Wells;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Willow, wicker and wells on the client: what's heaped in a Wicker Basket, a Windpump's wheel turning, a Water Trough's water in
 * the biome's colour, the chair's invisible seat, a thrown Rotten Egg, and how fresh an egg is in its tooltip.
 */
public final class WillowWellClient {
    private WillowWellClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(WindpumpRenderer.LAYER, WindpumpRenderer::createLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Basketry.WICKER_BASKET_BLOCK_ENTITY.get(), WickerBasketRenderer::new);
            event.registerBlockEntityRenderer(Wells.WINDPUMP_BLOCK_ENTITY.get(), WindpumpRenderer::new);
            event.registerEntityRenderer(Basketry.SEAT.get(), NoopRenderer::new);
            event.registerEntityRenderer(Basketry.ROTTEN_EGG_ENTITY.get(), ThrownItemRenderer::new);
        });
        modEventBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register((state, level, pos, tintIndex) ->
                level != null && pos != null ? BiomeColors.getAverageWaterColor(level, pos) : 0x3F76E4, Wells.WATER_TROUGH.get()));
        NeoForge.EVENT_BUS.addListener(WillowWellClient::onTooltip);
    }

    /** "Fresh: keeps 3 more days", or "Going off" on its last day. */
    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !EggFreshness.goesOff(stack)) {
            return;
        }
        int age = EggFreshness.age(stack, EggFreshness.today(minecraft.level));
        if (age < 0) {
            return;
        }
        int left = EggFreshness.freshDays() - age;
        event.getToolTip().add(left <= 1
                ? Component.translatable("tooltip.reikosfarming.egg.going_off").withStyle(ChatFormatting.YELLOW)
                : Component.translatable("tooltip.reikosfarming.egg.fresh", left).withStyle(ChatFormatting.GREEN));
    }
}
