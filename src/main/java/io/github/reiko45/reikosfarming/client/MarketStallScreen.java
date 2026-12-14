package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.market.MarketPrices;
import io.github.reiko45.reikosfarming.market.MarketStallMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/**
 * A Market Stall's screen: its nine spots, each on a card with its price (coloured by how villagers will take it) and three
 * buttons, minus, fair and plus; the till; and whether it's market day. Minus and plus change a price by a hundredth of an
 * emerald, ten with Shift and a whole emerald with Ctrl; so does scrolling over the price. Hovering over a price tells what the
 * thing is worth and how it's selling today.
 */
public class MarketStallScreen extends AbstractContainerScreen<MarketStallMenu> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/gui/container/market_stall.png");
    private static final String KEY = "container.reikosfarming.market_stall.";
    /** Where on a card the price is written, and the buttons start. */
    private static final int PRICE_X = 21;
    private static final int PRICE_Y = 2;
    private static final int PRICE_WIDTH = 32;
    private static final int BUTTONS_Y = 11;
    private static final int BUTTON_SIZE = 10;
    private static final int TEXT_COLOR = 0x404040;
    private static final int OPEN_COLOR = 0x2E7D32;

    private final List<PriceButton> priceButtons = new ArrayList<>();

    public MarketStallScreen(MarketStallMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 208;
        inventoryLabelY = MarketStallMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        priceButtons.clear();
        for (int spot = 0; spot < 9; spot++) {
            int x = leftPos + MarketStallMenu.cardX(spot) + PRICE_X;
            int y = topPos + MarketStallMenu.cardY(spot) + BUTTONS_Y;
            priceButtons.add(addRenderableWidget(new PriceButton(x, y, spot, Kind.DOWN)));
            priceButtons.add(addRenderableWidget(new PriceButton(x + BUTTON_SIZE + 1, y, spot, Kind.FAIR)));
            priceButtons.add(addRenderableWidget(new PriceButton(x + 2 * (BUTTON_SIZE + 1), y, spot, Kind.UP)));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (PriceButton button : priceButtons) {
            button.active = !menu.goods(button.spot).isEmpty() && (button.kind != Kind.FAIR || !menu.fairPriced(button.spot));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int spot = priceAt(mouseX, mouseY);
        if (spot >= 0 && menu.getCarried().isEmpty()) {
            graphics.renderComponentTooltip(font, priceTooltip(spot), mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_COLOR, false);
        // Whether it's market day, at the top right.
        Component status = status();
        graphics.drawString(font, status, imageWidth - 8 - font.width(status), titleLabelY, menu.open() ? OPEN_COLOR : TEXT_COLOR, false);
        for (int spot = 0; spot < 9; spot++) {
            if (menu.goods(spot).isEmpty() || menu.price(spot) <= 0) {
                continue;
            }
            MarketPrices.Mood mood = MarketPrices.Mood.of(menu.price(spot), menu.fair(spot));
            MutableComponent price = MarketPrices.format(menu.price(spot));
            int x = MarketStallMenu.cardX(spot) + PRICE_X;
            int y = MarketStallMenu.cardY(spot) + PRICE_Y;
            int width = font.width(price);
            if (width > PRICE_WIDTH) {
                // A long price is written smaller, to fit on its card.
                float scale = (float) PRICE_WIDTH / width;
                graphics.pose().pushPose();
                graphics.pose().translate(x, y + (1.0F - scale) * 4.0F, 0.0F);
                graphics.pose().scale(scale, scale, 1.0F);
                graphics.drawString(font, price, 0, 0, mood.color(), false);
                graphics.pose().popPose();
            } else {
                graphics.drawString(font, price, x, y, mood.color(), false);
            }
        }
        // The day's takings, beside the till.
        Component takings = Component.translatable(KEY + "takings", MarketPrices.format(menu.takingsToday()), menu.soldToday());
        int tillLeft = MarketStallMenu.TILL_X - 4;
        List<FormattedCharSequence> lines = font.split(takings, tillLeft - 8);
        int y = MarketStallMenu.TILL_Y + 8 - lines.size() * 9 / 2;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, 8, y, TEXT_COLOR, false);
            y += 9;
        }
    }

    private Component status() {
        if (menu.open()) {
            return Component.translatable(KEY + "open");
        }
        int days = menu.daysUntilMarket();
        if (days == 0) {
            return Component.translatable(KEY + "closed_today");
        }
        return days == 1 ? Component.translatable(KEY + "tomorrow") : Component.translatable(KEY + "in_days", days);
    }

    /** The spot whose price is under the mouse, or -1. */
    private int priceAt(double mouseX, double mouseY) {
        for (int spot = 0; spot < 9; spot++) {
            double x = mouseX - leftPos - MarketStallMenu.cardX(spot) - PRICE_X;
            double y = mouseY - topPos - MarketStallMenu.cardY(spot) - PRICE_Y + 1;
            if (x >= 0 && x < PRICE_WIDTH && y >= 0 && y < 9 && !menu.goods(spot).isEmpty()) {
                return spot;
            }
        }
        return -1;
    }

    private List<Component> priceTooltip(int spot) {
        int price = menu.price(spot);
        int fair = menu.fair(spot);
        MarketPrices.Mood mood = MarketPrices.Mood.of(price, fair);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "price", MarketPrices.format(price)).withColor(mood.color() == TEXT_COLOR ? 0xFFFFFF : brighter(mood.color())));
        lines.add(Component.translatable(KEY + (menu.fairPriced(spot) ? "fair_priced" : "worth"), MarketPrices.format(fair))
                .withStyle(ChatFormatting.GRAY));
        int chance = (int) Math.round(MarketPrices.buyChance(price, fair) * 100.0);
        lines.add(Component.translatable(KEY + "mood." + mood.key(), chance).withStyle(ChatFormatting.GRAY));
        int sold = menu.soldToday(spot);
        int refused = menu.refusedToday(spot);
        if (sold > 0 || refused > 0) {
            lines.add(Component.translatable(KEY + "today", sold, refused).withStyle(ChatFormatting.DARK_GRAY));
        }
        lines.add(Component.translatable(KEY + "how").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    /** A mood's colour, lighter, for a dark tooltip. */
    private static int brighter(int color) {
        int r = Math.min(255, ((color >> 16) & 0xFF) + 90);
        int g = Math.min(255, ((color >> 8) & 0xFF) + 90);
        int b = Math.min(255, (color & 0xFF) + 90);
        return (r << 16) | (g << 8) | b;
    }

    /** Scrolling over a price raises or lowers it, by ten with Shift. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int spot = priceAt(mouseX, mouseY);
        if (spot >= 0 && scrollY != 0) {
            boolean up = scrollY > 0;
            int action = Screen.hasShiftDown() ? (up ? MarketStallMenu.UP_10 : MarketStallMenu.DOWN_10)
                    : up ? MarketStallMenu.UP_1 : MarketStallMenu.DOWN_1;
            press(spot, action);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void press(int spot, int action) {
        int id = MarketStallMenu.button(spot, action);
        if (minecraft != null && minecraft.player != null && minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, id)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private enum Kind {
        DOWN("-"), FAIR("="), UP("+");

        private final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    /** A small square button on a spot's card. */
    private final class PriceButton extends AbstractButton {
        private final int spot;
        private final Kind kind;

        PriceButton(int x, int y, int spot, Kind kind) {
            super(x, y, BUTTON_SIZE, BUTTON_SIZE, Component.literal(kind.label));
            this.spot = spot;
            this.kind = kind;
            setTooltip(Tooltip.create(Component.translatable(KEY + "button." + kind.name().toLowerCase(java.util.Locale.ROOT))));
        }

        @Override
        public void onPress() {
            int action = switch (kind) {
                case DOWN -> Screen.hasControlDown() ? MarketStallMenu.DOWN_100 : Screen.hasShiftDown() ? MarketStallMenu.DOWN_10 : MarketStallMenu.DOWN_1;
                case UP -> Screen.hasControlDown() ? MarketStallMenu.UP_100 : Screen.hasShiftDown() ? MarketStallMenu.UP_10 : MarketStallMenu.UP_1;
                case FAIR -> MarketStallMenu.FAIR;
            };
            press(spot, action);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            int face = !active ? 0xFF6F6F6F : isHoveredOrFocused() ? 0xFF9AA8C8 : 0xFF8B8B8B;
            graphics.fill(x, y, x + width, y + height, 0xFF373737);
            graphics.fill(x, y, x + width - 1, y + height - 1, active ? 0xFFFFFFFF : 0xFF8B8B8B);
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, face);
            int color = active ? 0xFFFFFFFF : 0xFFA0A0A0;
            graphics.drawString(font, kind.label, x + (width - font.width(kind.label)) / 2 + 1, y + 1, color, active);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
