package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MilkBucketItem;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Shows quality: a small bronze, silver or gold star on the item, and a line in its tooltip. */
public final class QualityClient {
    private static final int STAR_SIZE = 8;

    private static final IItemDecorator STAR = QualityClient::drawStar;

    private QualityClient() {
    }

    /**
     * Every food can come out of a crop with quality, so every food gets the star decorator, and so does every milk
     * bucket (happy animals give silver or gold quality milk), the mash that silver and gold fruit ferments into, and the
     * levain a strong sourdough starter gives.
     */
    public static void registerDecorations(RegisterItemDecorationsEvent event) {
        for (Item item : BuiltInRegistries.ITEM) {
            if (item.components().has(DataComponents.FOOD) || item instanceof MilkBucketItem || DrinkQuality.carriesQuality(item)
                    || item == Sourdough.LEVAIN.get()) {
                event.register(item, STAR);
            }
        }
    }

    private static boolean drawStar(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        Quality quality = CropQuality.get(stack);
        if (quality == null) {
            return false;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F); // above the item, like the stack count
        graphics.blitSprite(quality.sprite(), x, y, STAR_SIZE, STAR_SIZE);
        graphics.pose().popPose();
        return false;
    }

    public static void onTooltip(ItemTooltipEvent event) {
        Quality quality = CropQuality.get(event.getItemStack());
        if (quality != null && !event.getToolTip().isEmpty()) {
            event.getToolTip().add(1, Component.translatable(quality.translationKey()).withColor(quality.rgb()));
        }
    }
}
