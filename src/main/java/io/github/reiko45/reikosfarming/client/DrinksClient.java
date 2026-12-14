package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.caskwood.CaskWood;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drinks.Tipsiness;
import io.github.reiko45.reikosfarming.liqueur.InfusionJarBlock;
import io.github.reiko45.reikosfarming.liqueur.LiqueurColor;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FastColor;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * The drinks' client side: bottles in a Bottle Rack, what's on a Bar Counter, the colour of the liqueur in an Infusion Jar, the
 * tipsy wobble, and tooltips saying how strong a drink is, what its quality does, what it was garnished with and the wood it
 * aged in.
 */
public final class DrinksClient {
    /** The most dots a strength line shows. */
    private static final int MAX_DOTS = 6;

    private DrinksClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Drinks.BOTTLE_RACK_BLOCK_ENTITY.get(), BottleRackRenderer::new);
            event.registerBlockEntityRenderer(Cocktails.BAR_COUNTER_BLOCK_ENTITY.get(), BarCounterRenderer::new);
        });
        modEventBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register(
                (state, level, pos, tintIndex) -> tintIndex == 0 ? state.getValue(InfusionJarBlock.COLOR).rgb() : -1,
                Liqueurs.INFUSION_JAR.get()));
        // The jar in hand is three quarters full of amber liqueur.
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(
                (stack, tintIndex) -> tintIndex == 0 ? FastColor.ARGB32.opaque(LiqueurColor.AMBER.rgb()) : -1,
                Liqueurs.INFUSION_JAR_ITEM.get()));
        NeoForge.EVENT_BUS.addListener(TipsyClient::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(TipsyClient::onMovementInput);
        NeoForge.EVENT_BUS.addListener(DrinksClient::onTooltip);
    }

    /**
     * Under the name (and the quality line): how many units of alcohol a drink is, or that it sobers you up; what a silver or
     * gold drink's quality does to its effects; the fruit a cocktail was garnished with; and the cask wood a spirit aged in.
     */
    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();
        if (tooltip.isEmpty()) {
            return;
        }
        Quality quality = CropQuality.get(stack);
        int at = lineAfter(tooltip, quality);
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (DrinkQuality.level(quality) > 0 && food != null && !food.effects().isEmpty() && Config.QUALITY_DRINK_BOOST.get()) {
            tooltip.add(at++, Component.translatable("tooltip.reikosfarming.drink_quality." + quality.getSerializedName())
                    .withColor(quality.rgb()));
        }
        Item garnish = stack.get(Cocktails.GARNISH.get());
        if (garnish != null) {
            tooltip.add(at++, Component.translatable("tooltip.reikosfarming.garnished", new ItemStack(garnish).getHoverName())
                    .withStyle(ChatFormatting.GREEN));
        }
        CaskWood finish = CaskWoods.finishOf(stack);
        if (finish != null) {
            tooltip.add(at++, Component.translatable("tooltip.reikosfarming.cask_finish." + finish.getSerializedName())
                    .withStyle(finish.color()));
        }
        if (!Config.TIPSINESS.get()) {
            return;
        }
        int units = Tipsiness.units(stack);
        if (units > 0) {
            String dots = "●".repeat(Math.min(units, MAX_DOTS)) + (units > MAX_DOTS ? "+" : "");
            tooltip.add(at, Component.translatable("tooltip.reikosfarming.alcohol", dots).withStyle(ChatFormatting.DARK_RED));
        } else if (units < 0) {
            tooltip.add(at, Component.translatable("tooltip.reikosfarming.sobering").withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    /** Where the drink lines go: right under the quality line, wherever other lines have pushed it, or under the name. */
    private static int lineAfter(List<Component> tooltip, @Nullable Quality quality) {
        if (quality != null) {
            for (int i = 1; i < tooltip.size(); i++) {
                if (tooltip.get(i).getContents() instanceof TranslatableContents line && line.getKey().equals(quality.translationKey())) {
                    return i + 1;
                }
            }
        }
        return Math.min(1, tooltip.size());
    }
}
