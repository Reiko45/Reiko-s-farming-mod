package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenMenu;
import io.github.reiko45.reikosfarming.proofing.BreadQuality;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Bakery Oven's screen: the ingredient grid on the left, the shelves on the right with the baking arrow between them, and
 * the firebox under the grid with its flame. Beside the firebox it says what's baking (or what would bake next) and how many,
 * and under the arrow a gauge shows how hot the oven is.
 */
public class BakeryOvenScreen extends AbstractContainerScreen<BakeryOvenMenu> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/gui/container/bakery_oven.png");
    private static final int ARROW_X = 80;
    private static final int ARROW_Y = 36;
    private static final int ARROW_WIDTH = 22;
    private static final int ARROW_HEIGHT = 15;
    private static final int FLAME_X = 17;
    private static final int FLAME_Y = 77;
    private static final int FLAME_SIZE = 14;
    /** The oven's heat gauge, under the baking arrow. */
    private static final int HEAT_X = 80;
    private static final int HEAT_Y = 56;
    private static final int HEAT_WIDTH = 22;
    private static final int HEAT_HEIGHT = 4;
    private static final int STATUS_X = 58;
    private static final int STATUS_Y = 76;
    private static final int TEXT = 0x404040;

    public BakeryOvenScreen(BakeryOvenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 186;
        inventoryLabelY = BakeryOvenMenu.INVENTORY_Y - 10;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        int bakeTime = menu.get(BakeryOvenBlockEntity.DATA_BAKE_TIME);
        if (bakeTime > 0 && isHovering(ARROW_X, ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, mouseX, mouseY)) {
            int left = Math.max(0, bakeTime - menu.get(BakeryOvenBlockEntity.DATA_PROGRESS));
            String time = StringUtil.formatTickDuration(left, minecraft != null && minecraft.level != null ? minecraft.level.tickRateManager().tickrate() : 20.0F);
            graphics.renderTooltip(font, Component.translatable("container.reikosfarming.bakery_oven.time_left", time), mouseX, mouseY);
        }
        if (isHovering(HEAT_X - 1, HEAT_Y - 1, HEAT_WIDTH + 2, HEAT_HEIGHT + 2, mouseX, mouseY)) {
            float heat = menu.get(BakeryOvenBlockEntity.DATA_HEAT) / 1000.0F;
            graphics.renderTooltip(font, Component.translatable("container.reikosfarming.bakery_oven.heat_tooltip",
                    Component.translatable(BreadQuality.Heat.of(heat).translationKey()), Math.round(heat * 100.0F)), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
        int burn = menu.get(BakeryOvenBlockEntity.DATA_BURN);
        int duration = Math.max(1, menu.get(BakeryOvenBlockEntity.DATA_BURN_DURATION));
        if (burn > 0) {
            int height = Math.max(1, Math.min(FLAME_SIZE, (int) Math.ceil(burn * (float) FLAME_SIZE / duration)));
            graphics.blit(TEXTURE, x + FLAME_X, y + FLAME_Y + FLAME_SIZE - height, 176, 16 + FLAME_SIZE - height, FLAME_SIZE, height);
        }
        // The heat gauge fills from left to right, glowing redder as it heats, and brighter once it's hot right through.
        int heat = menu.get(BakeryOvenBlockEntity.DATA_HEAT);
        int filled = Math.min(HEAT_WIDTH, Math.round(heat * HEAT_WIDTH / 1000.0F));
        if (heat > 0) {
            filled = Math.max(1, filled);
            for (int column = 0; column < filled; column++) {
                float along = (float) column / (HEAT_WIDTH - 1);
                graphics.fill(x + HEAT_X + column, y + HEAT_Y, x + HEAT_X + column + 1, y + HEAT_Y + HEAT_HEIGHT, heatColor(along));
            }
            if (heat >= Math.round(BreadQuality.ROARING_FRACTION * 1000.0F)) {
                graphics.fill(x + HEAT_X, y + HEAT_Y, x + HEAT_X + filled, y + HEAT_Y + 1, 0xFFFFE9A8);
            }
        }
        int bakeTime = menu.get(BakeryOvenBlockEntity.DATA_BAKE_TIME);
        if (bakeTime > 0) {
            int width = Math.min(ARROW_WIDTH, menu.get(BakeryOvenBlockEntity.DATA_PROGRESS) * ARROW_WIDTH / bakeTime);
            if (width > 0) {
                graphics.blit(TEXTURE, x + ARROW_X, y + ARROW_Y, 176, 0, width, ARROW_HEIGHT);
            }
        }
    }

    /** From a dull ember orange at the cold end of the gauge to a bright red-orange at the hot end. */
    private static int heatColor(float along) {
        int red = 0xC8 + Math.round(along * (0xFF - 0xC8));
        int green = 0x8A - Math.round(along * (0x8A - 0x3C));
        int blue = 0x2A - Math.round(along * (0x2A - 0x10));
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        BakeryOvenBlockEntity.Status status = BakeryOvenBlockEntity.Status.byId(menu.get(BakeryOvenBlockEntity.DATA_STATUS));
        int itemId = menu.get(BakeryOvenBlockEntity.DATA_ITEM);
        int count = menu.get(BakeryOvenBlockEntity.DATA_COUNT);
        Item item = itemId >= 0 ? BuiltInRegistries.ITEM.byId(itemId) : Items.AIR;
        int width = imageWidth - STATUS_X - 8;
        graphics.drawWordWrap(font, Component.translatable(status.key()), STATUS_X, STATUS_Y, width, TEXT);
        if (item != Items.AIR && count > 0) {
            Component line = Component.translatable("container.reikosfarming.bakery_oven.count", count, new ItemStack(item).getHoverName());
            String text = font.plainSubstrByWidth(line.getString(), width);
            graphics.drawString(font, text, STATUS_X, STATUS_Y + 10, TEXT, false);
        }
    }
}
