package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.canning.CanningStoveBlockEntity;
import io.github.reiko45.reikosfarming.canning.CanningStoveMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Canning Stove's screen: the canner's water in a gauge on the left, the fruit, sugar and jar slots and the firebox with
 * its flame, the arrow to the filled jars on the right, and a line saying what it's putting up (or what's missing).
 */
public class CanningStoveScreen extends AbstractContainerScreen<CanningStoveMenu> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/gui/container/canning_stove.png");
    private static final int ARROW_X = 78;
    private static final int ARROW_Y = 41;
    private static final int ARROW_WIDTH = 22;
    private static final int ARROW_HEIGHT = 15;
    private static final int FLAME_X = 45;
    private static final int FLAME_Y = 59;
    private static final int FLAME_SIZE = 14;
    private static final int WATER_X = 9;
    private static final int WATER_Y = 18;
    private static final int WATER_WIDTH = 14;
    private static final int WATER_HEIGHT = 70;
    private static final int STATUS_X = 64;
    private static final int STATUS_Y = 70;
    private static final int TEXT = 0x404040;

    public CanningStoveScreen(CanningStoveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 186;
        inventoryLabelY = CanningStoveMenu.INVENTORY_Y - 10;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        int time = menu.get(CanningStoveBlockEntity.DATA_TIME);
        if (time > 0 && isHovering(ARROW_X, ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, mouseX, mouseY)) {
            int left = Math.max(0, time - menu.get(CanningStoveBlockEntity.DATA_PROGRESS));
            String text = StringUtil.formatTickDuration(left, minecraft != null && minecraft.level != null ? minecraft.level.tickRateManager().tickrate() : 20.0F);
            graphics.renderTooltip(font, Component.translatable("container.reikosfarming.canning_stove.time_left", text), mouseX, mouseY);
        }
        if (isHovering(WATER_X - 1, WATER_Y - 1, WATER_WIDTH + 2, WATER_HEIGHT + 2, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("container.reikosfarming.canning_stove.water",
                    menu.get(CanningStoveBlockEntity.DATA_WATER), CanningStoveBlockEntity.CAPACITY), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
        int burn = menu.get(CanningStoveBlockEntity.DATA_BURN);
        int duration = Math.max(1, menu.get(CanningStoveBlockEntity.DATA_BURN_DURATION));
        if (burn > 0) {
            int height = Math.max(1, Math.min(FLAME_SIZE, (int) Math.ceil(burn * (float) FLAME_SIZE / duration)));
            graphics.blit(TEXTURE, x + FLAME_X, y + FLAME_Y + FLAME_SIZE - height, 176, 16 + FLAME_SIZE - height, FLAME_SIZE, height);
        }
        int time = menu.get(CanningStoveBlockEntity.DATA_TIME);
        if (time > 0) {
            int width = Math.min(ARROW_WIDTH, menu.get(CanningStoveBlockEntity.DATA_PROGRESS) * ARROW_WIDTH / time);
            if (width > 0) {
                graphics.blit(TEXTURE, x + ARROW_X, y + ARROW_Y, 176, 0, width, ARROW_HEIGHT);
            }
        }
        int water = menu.get(CanningStoveBlockEntity.DATA_WATER);
        if (water > 0) {
            int height = Math.max(1, Math.min(WATER_HEIGHT, water * WATER_HEIGHT / CanningStoveBlockEntity.CAPACITY));
            graphics.blit(TEXTURE, x + WATER_X, y + WATER_Y + WATER_HEIGHT - height, 176, 32 + WATER_HEIGHT - height, WATER_WIDTH, height);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        CanningStoveBlockEntity.Status status = CanningStoveBlockEntity.Status.byId(menu.get(CanningStoveBlockEntity.DATA_STATUS));
        int itemId = menu.get(CanningStoveBlockEntity.DATA_ITEM);
        int count = menu.get(CanningStoveBlockEntity.DATA_COUNT);
        Item item = itemId >= 0 ? BuiltInRegistries.ITEM.byId(itemId) : Items.AIR;
        ItemStack fruit = menu.getSlot(CanningStoveBlockEntity.FRUIT).getItem();
        int width = imageWidth - STATUS_X - 6;
        int y = STATUS_Y;
        int lines = 0;
        for (FormattedCharSequence part : font.split(Component.translatable(status.key(), fruit.getHoverName()), width)) {
            if (lines++ < 2) {
                graphics.drawString(font, part, STATUS_X, y, TEXT, false);
                y += 9;
            }
        }
        if (item != Items.AIR && count > 0 && status != CanningStoveBlockEntity.Status.EMPTY && status != CanningStoveBlockEntity.Status.NO_RECIPE) {
            Component jars = Component.translatable("container.reikosfarming.canning_stove.count", count, new ItemStack(item).getHoverName());
            graphics.drawString(font, font.plainSubstrByWidth(jars.getString(), width), STATUS_X, y, TEXT, false);
        }
    }
}
