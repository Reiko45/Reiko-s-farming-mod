package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
     * Every item gets the star decorator, which draws only on a stack with a quality. Quality isn't just for food (crops, milk,
     * mash, levain): grain, flour and dough have it too (see {@code GrainQuality}), and which items those are is up to tags,
     * which aren't loaded yet when decorators are registered.
     */
    public static void registerDecorations(RegisterItemDecorationsEvent event) {
        for (Item item : BuiltInRegistries.ITEM) {
            event.register(item, STAR);
        }
    }

    private static boolean drawStar(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        // A Grain Sack shows the star of the grain in it.
        Quality quality = CropQuality.get(stack.getItem() instanceof io.github.reiko45.reikosfarming.grain.GrainSackItem
                ? io.github.reiko45.reikosfarming.grain.GrainSackItem.getContents(stack).stack(1) : stack);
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
