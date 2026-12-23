package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.beef.BeefGrade;
import io.github.reiko45.reikosfarming.beef.BeefGrades;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Beef cattle on the client: graded beef's grade stamp (a small shield in the grade's colour) on the item and a line in its
 * tooltip, and raw beef and ribeye looking more marbled the better they grade.
 */
public final class BeefClient {
    private static final int STAMP_SIZE = 8;
    private static final IItemDecorator STAMP = BeefClient::drawStamp;

    private BeefClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(BeefClient::registerDecorations);
        NeoForge.EVENT_BUS.addListener(BeefClient::onTooltip);
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            for (Item beef : new Item[] {Items.BEEF, Butchery.RAW_RIBEYE.get()}) {
                ItemProperties.register(beef, BeefGrades.MODEL_PROPERTY, (stack, level, entity, seed) -> {
                    BeefGrade grade = BeefGrades.get(stack);
                    return grade == null ? 0.0F : grade.modelValue();
                });
            }
        }));
    }

    /**
     * Every item gets the stamp decorator, which draws only on graded beef: any food made of graded beef keeps its grade, and
     * which foods those are (other mods' too) isn't known when decorators are registered.
     */
    private static void registerDecorations(RegisterItemDecorationsEvent event) {
        for (Item item : BuiltInRegistries.ITEM) {
            event.register(item, STAMP);
        }
    }

    private static boolean drawStamp(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        BeefGrade grade = BeefGrades.get(stack);
        if (grade == null) {
            return false;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F); // above the item, like the stack count
        graphics.blitSprite(grade.sprite(), x, y, STAMP_SIZE, STAMP_SIZE);
        graphics.pose().popPose();
        return false;
    }

    private static void onTooltip(ItemTooltipEvent event) {
        BeefGrade grade = BeefGrades.get(event.getItemStack());
        if (grade != null && !event.getToolTip().isEmpty()) {
            event.getToolTip().add(1, Component.translatable("beef_grade.reikosfarming.tooltip", Component.translatable(grade.translationKey()))
                    .withColor(grade.rgb()));
        }
    }
}
