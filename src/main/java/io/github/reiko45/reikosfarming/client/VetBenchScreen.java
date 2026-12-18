package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.vet.HealthSigns;
import io.github.reiko45.reikosfarming.vet.VetBenchMenu;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Inventory;

/**
 * A Vet Bench's screen. At the top, the herd health board: a row for each farm animal within the bench's reach, the ones that
 * most need seeing to first, each with its portrait, name, health bar and the marks for its mood, hunger and whatever ails it
 * (hover over a row for the whole of it). A red cross marks the patients, the animals brought to the bench; their Treat buttons
 * treat them with what's in the medicine cabinet below. Scroll the board to see more of the herd.
 */
public class VetBenchScreen extends AbstractContainerScreen<VetBenchMenu> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/gui/container/vet_bench.png");
    private static final String KEY = "vet.reikosfarming.board.";
    private static final int TEXT_COLOR = 0x404040;
    private static final int NAME_COLOR = 0x3A3226;
    private static final int RULE_COLOR = 0xFFC9BE9F;
    private static final int HOVER_COLOR = 0x30FFFFFF;
    /** Where things sit in a row. */
    private static final int NAME_X = 21;
    private static final int BAR_X = 21;
    private static final int BAR_Y = 13;
    private static final int BAR_WIDTH = 36;
    private static final int ICONS_X = 61;
    private static final int ICONS_Y = 10;
    private static final int BUTTON_X = 125;
    private static final int BUTTON_WIDTH = 30;
    private static final int BUTTON_HEIGHT = 14;
    private static final int SCROLLBAR_X = 157;
    /** How often the board looks round for the herd again, in ticks. */
    private static final int REFRESH = 10;

    private List<Animal> herd = List.of();
    private int scroll;
    private int sinceRefresh = REFRESH;
    private final List<TreatButton> treatButtons = new ArrayList<>();

    public VetBenchScreen(VetBenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = VetBenchMenu.INVENTORY_Y + 82;
        inventoryLabelY = VetBenchMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        treatButtons.clear();
        for (int row = 0; row < VetBenchMenu.ROWS; row++) {
            int y = topPos + VetBenchMenu.BOARD_Y + row * VetBenchMenu.ROW_HEIGHT + 3;
            treatButtons.add(addRenderableWidget(new TreatButton(leftPos + VetBenchMenu.BOARD_X + BUTTON_X, y)));
        }
        refresh();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (++sinceRefresh >= REFRESH) {
            refresh();
        }
        for (int row = 0; row < treatButtons.size(); row++) {
            TreatButton button = treatButtons.get(row);
            Animal animal = animalAt(row);
            button.animal = animal;
            button.visible = animal != null;
            boolean patient = animal != null && menu.isPatient(animal);
            button.active = patient && menu.canTreat(animal);
            button.setTooltip(animal == null || button.active ? null : Tooltip.create(
                    Component.translatable(KEY + (patient ? "nothing_to_treat" : "bring_to_bench"))));
        }
    }

    /** Looks round the bench for its herd again. */
    private void refresh() {
        sinceRefresh = 0;
        herd = menu.herd();
        scroll = Math.max(0, Math.min(scroll, herd.size() - VetBenchMenu.ROWS));
    }

    @Nullable
    private Animal animalAt(int row) {
        int index = scroll + row;
        if (index >= herd.size()) {
            return null;
        }
        Animal animal = herd.get(index);
        return animal.isAlive() ? animal : null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int row = rowAt(mouseX, mouseY);
        Animal animal = row >= 0 ? animalAt(row) : null;
        boolean overButton = row >= 0 && treatButtons.get(row).isHovered();
        if (animal != null && !overButton && menu.getCarried().isEmpty()) {
            List<Component> lines = VetIcons.tooltip(animal, HealthSigns.of(animal));
            lines.add(Component.translatable(KEY + (menu.isPatient(animal) ? "at_bench" : "away"))
                    .withStyle(menu.isPatient(animal) ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int left = leftPos + VetBenchMenu.BOARD_X;
        int top = topPos + VetBenchMenu.BOARD_Y;
        if (herd.isEmpty()) {
            Component none = Component.translatable(KEY + "empty", menu.radius());
            List<FormattedCharSequence> lines = font.split(none, VetBenchMenu.BOARD_WIDTH - 16);
            int y = top + (VetBenchMenu.ROWS * VetBenchMenu.ROW_HEIGHT - lines.size() * 9) / 2;
            for (FormattedCharSequence line : lines) {
                graphics.drawString(font, line, left + (VetBenchMenu.BOARD_WIDTH - font.width(line)) / 2, y, 0x8A7F66, false);
                y += 9;
            }
            return;
        }
        int hovered = rowAt(mouseX, mouseY);
        for (int row = 0; row < VetBenchMenu.ROWS; row++) {
            Animal animal = animalAt(row);
            int y = top + row * VetBenchMenu.ROW_HEIGHT;
            if (row > 0) {
                graphics.fill(left + 1, y, left + VetBenchMenu.BOARD_WIDTH - 5, y + 1, RULE_COLOR);
            }
            if (animal == null) {
                continue;
            }
            if (row == hovered) {
                graphics.fill(left, y + 1, left + VetBenchMenu.BOARD_WIDTH - 4, y + VetBenchMenu.ROW_HEIGHT, HOVER_COLOR);
            }
            drawRow(graphics, animal, left, y);
        }
        // The scrollbar, when there's more of the herd than fits.
        if (herd.size() > VetBenchMenu.ROWS) {
            int trackTop = top + 1;
            int trackHeight = VetBenchMenu.ROWS * VetBenchMenu.ROW_HEIGHT - 2;
            int thumbHeight = Math.max(8, trackHeight * VetBenchMenu.ROWS / herd.size());
            int thumbTop = trackTop + (trackHeight - thumbHeight) * scroll / (herd.size() - VetBenchMenu.ROWS);
            graphics.fill(left + SCROLLBAR_X, trackTop, left + SCROLLBAR_X + 2, trackTop + trackHeight, 0xFFB5AA8C);
            graphics.fill(left + SCROLLBAR_X, thumbTop, left + SCROLLBAR_X + 2, thumbTop + thumbHeight, 0xFF6B5F45);
        }
    }

    private void drawRow(GuiGraphics graphics, Animal animal, int left, int y) {
        HealthSigns signs = HealthSigns.of(animal);
        graphics.renderItem(VetIcons.portrait(animal), left + 2, y + 2);
        if (menu.isPatient(animal)) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 200.0F); // over the portrait
            VetIcons.draw(graphics, VetIcons.PATIENT, left + 11, y + 10);
            graphics.pose().popPose();
        }
        Component name = VetIcons.name(animal);
        String shown = font.plainSubstrByWidth(name.getString(), BUTTON_X - NAME_X - 2);
        graphics.drawString(font, shown, left + NAME_X, y + 2, NAME_COLOR, false);
        VetIcons.drawHealth(graphics, signs, left + BAR_X, y + BAR_Y, BAR_WIDTH, 3);
        VetIcons.drawSigns(graphics, signs, left + ICONS_X, y + ICONS_Y, BUTTON_X - ICONS_X - 2);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable("container.reikosfarming.vet_bench.cabinet"), 8, VetBenchMenu.CABINET_Y - 11,
                TEXT_COLOR, false);
        // How many animals there are, and how many need seeing to, at the top right.
        long ailing = herd.stream().filter(animal -> HealthSigns.of(animal).ailing()).count();
        Component count = ailing > 0 ? Component.translatable(KEY + "count_ailing", herd.size(), ailing)
                : Component.translatable(KEY + "count", herd.size());
        graphics.drawString(font, count, imageWidth - 8 - font.width(count), titleLabelY, ailing > 0 ? 0xA4301F : TEXT_COLOR, false);
    }

    /** The board's row under the mouse, or -1. */
    private int rowAt(double mouseX, double mouseY) {
        double x = mouseX - leftPos - VetBenchMenu.BOARD_X;
        double y = mouseY - topPos - VetBenchMenu.BOARD_Y;
        if (x < 0 || x >= VetBenchMenu.BOARD_WIDTH - 4 || y < 0 || y >= VetBenchMenu.ROWS * VetBenchMenu.ROW_HEIGHT) {
            return -1;
        }
        return (int) (y / VetBenchMenu.ROW_HEIGHT);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double x = mouseX - leftPos - VetBenchMenu.BOARD_X;
        double y = mouseY - topPos - VetBenchMenu.BOARD_Y;
        if (scrollY != 0 && x >= 0 && x < VetBenchMenu.BOARD_WIDTH && y >= 0 && y < VetBenchMenu.ROWS * VetBenchMenu.ROW_HEIGHT) {
            scroll = Math.max(0, Math.min(herd.size() - VetBenchMenu.ROWS, scroll - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** A patient's Treat button. */
    private final class TreatButton extends AbstractButton {
        @Nullable
        private Animal animal;

        TreatButton(int x, int y) {
            super(x, y, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable(KEY + "treat"));
            visible = false;
        }

        @Override
        public void onPress() {
            if (animal == null || minecraft == null || minecraft.player == null || minecraft.gameMode == null) {
                return;
            }
            int id = animal.getId();
            if (menu.clickMenuButton(minecraft.player, id)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            }
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            int face = !active ? 0xFFA89E86 : isHoveredOrFocused() ? 0xFFD9534A : 0xFFB8342B;
            graphics.fill(x, y, x + width, y + height, 0xFF3A2E22);
            graphics.fill(x, y, x + width - 1, y + height - 1, active ? 0xFFF0B0A8 : 0xFFC9BE9F);
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, face);
            int color = active ? 0xFFFFFFFF : 0xFF6E6553;
            graphics.drawString(font, getMessage(), x + (width - font.width(getMessage())) / 2, y + 3, color, active);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
