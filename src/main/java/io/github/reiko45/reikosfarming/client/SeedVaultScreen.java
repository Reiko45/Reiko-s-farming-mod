package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.vault.SeedVaultBlockEntity;
import io.github.reiko45.reikosfarming.vault.SeedVaultContents;
import io.github.reiko45.reikosfarming.vault.SeedVaultMenu;
import io.github.reiko45.reikosfarming.vault.SeedVaultPayloads;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The Seed Vault's screen: every seed inside on its own paper label, with its name and count,
 * grouped under where it comes from and sorted by name or by count. A search box narrows the list.
 *
 * <p>Click a label to take a stack, right-click for half, shift-click to send a stack to the
 * inventory. Click the list while holding seeds to put them in (right-click puts in one).
 */
public class SeedVaultScreen extends AbstractContainerScreen<SeedVaultMenu> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/gui/container/seed_vault.png");
    private static final ResourceLocation SCROLLER = ResourceLocation.withDefaultNamespace("container/creative_inventory/scroller");
    private static final ResourceLocation SCROLLER_DISABLED =
            ResourceLocation.withDefaultNamespace("container/creative_inventory/scroller_disabled");

    // The seed list and its scroll bar, relative to the screen's corner (see the texture).
    private static final int LIST_X = 8;
    private static final int LIST_Y = 18;
    private static final int LIST_WIDTH = 164;
    private static final int LIST_HEIGHT = 108;
    private static final int SCROLLBAR_X = 174;
    private static final int SCROLLER_WIDTH = 12;
    private static final int SCROLLER_HEIGHT = 15;
    private static final int ROW_HEIGHT = 18;
    private static final int HEADING_HEIGHT = 12;

    // Colours of the paper labels.
    private static final int LABEL = 0xFFEDE3C4;
    private static final int LABEL_HOVERED = 0xFFFFF7DE;
    private static final int LABEL_EDGE = 0xFFB59F72;
    private static final int LABEL_TEXT = 0xFF4A3B22;
    private static final int COUNT_TEXT = 0xFF7A6440;
    private static final int FULL_TEXT = 0xFFA33A22;
    private static final int HEADING_TEXT = 0xFFE9DAB0;

    private enum Sort {
        NAME("container.reikosfarming.seed_vault.sort.name"),
        COUNT("container.reikosfarming.seed_vault.sort.count");

        final String key;

        Sort(String key) {
            this.key = key;
        }
    }

    /** One line of the list: a heading (entry is null) or a seed. */
    private record Row(int y, int height, @Nullable Component heading, @Nullable SeedVaultContents.Entry entry,
            ItemStack stack, String name) {
    }

    private static Sort sort = Sort.NAME;

    private final List<Row> rows = new ArrayList<>();
    private int listHeight;
    private int seenUpdates = -1;
    private int scroll;
    private boolean draggingScroller;
    private EditBox search;
    private Button sortButton;
    private String lastSearch = "";

    public SeedVaultScreen(SeedVaultMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = SeedVaultMenu.WIDTH;
        imageHeight = SeedVaultMenu.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + 68, topPos + 6, 78, 9, Component.translatable("container.reikosfarming.seed_vault.search"));
        search.setMaxLength(50);
        search.setBordered(false);
        search.setTextColor(0xFFFFFF);
        search.setHint(Component.translatable("container.reikosfarming.seed_vault.search").withStyle(ChatFormatting.GRAY));
        search.setValue(lastSearch);
        addRenderableWidget(search);

        sortButton = Button.builder(Component.translatable(sort.key), button -> {
                    sort = sort == Sort.NAME ? Sort.COUNT : Sort.NAME;
                    button.setMessage(Component.translatable(sort.key));
                    rebuildRows();
                })
                .bounds(leftPos + 150, topPos + 4, 36, 12)
                .tooltip(Tooltip.create(Component.translatable("container.reikosfarming.seed_vault.sort.hint")))
                .build();
        addRenderableWidget(sortButton);

        addRenderableWidget(Button.builder(Component.translatable("container.reikosfarming.seed_vault.store_all"),
                        button -> send(SeedVaultMenu.Action.STORE_INVENTORY, Items.AIR))
                .bounds(leftPos + 122, topPos + 128, 64, 13)
                .tooltip(Tooltip.create(Component.translatable("container.reikosfarming.seed_vault.store_all.hint")))
                .build());
        rebuildRows();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (menu.clientUpdates() != seenUpdates || !search.getValue().equals(lastSearch)) {
            rebuildRows();
        }
    }

    // --- Building the list

    /** Groups, sorts and filters the seeds into rows. Hybrids come first, then Minecraft, then other mods. */
    private void rebuildRows() {
        seenUpdates = menu.clientUpdates();
        lastSearch = search.getValue();
        String filter = lastSearch.trim().toLowerCase(Locale.ROOT);

        Map<String, List<Row>> groups = new TreeMap<>(Comparator.comparing(SeedVaultScreen::groupOrder));
        for (SeedVaultContents.Entry entry : menu.contents().entries()) {
            ItemStack stack = new ItemStack(entry.item());
            String name = stack.getHoverName().getString();
            if (!filter.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(filter)) {
                continue;
            }
            String namespace = BuiltInRegistries.ITEM.getKey(entry.item()).getNamespace();
            groups.computeIfAbsent(namespace, ns -> new ArrayList<>()).add(new Row(0, ROW_HEIGHT, null, entry, stack, name));
        }

        Comparator<Row> byName = Comparator.comparing(row -> row.name().toLowerCase(Locale.ROOT));
        Comparator<Row> order = sort == Sort.COUNT
                ? Comparator.<Row>comparingInt(row -> row.entry().count()).reversed().thenComparing(byName)
                : byName;
        rows.clear();
        int y = 0;
        for (Map.Entry<String, List<Row>> group : groups.entrySet()) {
            // "Pam's HarvestCraft - Crops (10)", with a long mod name cut short to fit.
            String count = " (" + group.getValue().size() + ")";
            String name = groupName(group.getKey());
            int room = LIST_WIDTH - 4 - font.width(count);
            if (font.width(name) > room) {
                name = font.plainSubstrByWidth(name, room - font.width("…")) + "…";
            }
            Component heading = Component.literal(name + count);
            rows.add(new Row(y, HEADING_HEIGHT, heading, null, ItemStack.EMPTY, ""));
            y += HEADING_HEIGHT;
            group.getValue().sort(order);
            for (Row row : group.getValue()) {
                rows.add(new Row(y, ROW_HEIGHT, null, row.entry(), row.stack(), row.name()));
                y += ROW_HEIGHT;
            }
        }
        listHeight = y;
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    /** Sort key for a group: this mod's hybrids first, then Minecraft, then other mods by name. */
    private static String groupOrder(String namespace) {
        if (namespace.equals(ReikosFarming.MOD_ID)) {
            return "0";
        }
        if (namespace.equals("minecraft")) {
            return "1";
        }
        return "2" + groupName(namespace).toLowerCase(Locale.ROOT);
    }

    private static String groupName(String namespace) {
        if (namespace.equals(ReikosFarming.MOD_ID)) {
            return Component.translatable("container.reikosfarming.seed_vault.hybrids").getString();
        }
        return ModList.get().getModContainerById(namespace)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(namespace);
    }

    private int maxScroll() {
        return Math.max(0, listHeight - LIST_HEIGHT);
    }

    // --- Drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderListTooltip(graphics, mouseX, mouseY);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        renderList(graphics, mouseX, mouseY);

        int scrollerY = topPos + LIST_Y + (maxScroll() == 0 ? 0 : scroll * (LIST_HEIGHT - SCROLLER_HEIGHT) / maxScroll());
        graphics.blitSprite(maxScroll() == 0 ? SCROLLER_DISABLED : SCROLLER, leftPos + SCROLLBAR_X, scrollerY,
                SCROLLER_WIDTH, SCROLLER_HEIGHT);
    }

    private void renderList(GuiGraphics graphics, int mouseX, int mouseY) {
        int left = leftPos + LIST_X;
        int top = topPos + LIST_Y;
        graphics.enableScissor(left, top, left + LIST_WIDTH, top + LIST_HEIGHT);
        if (rows.isEmpty()) {
            Component message = Component.translatable(menu.contents().isEmpty()
                    ? "container.reikosfarming.seed_vault.empty" : "container.reikosfarming.seed_vault.no_match");
            int lineY = top + LIST_HEIGHT / 2 - 4 * font.split(message, LIST_WIDTH - 16).size();
            for (var line : font.split(message, LIST_WIDTH - 16)) {
                graphics.drawString(font, line, left + (LIST_WIDTH - font.width(line)) / 2, lineY, HEADING_TEXT, true);
                lineY += 9;
            }
        }
        Row hovered = rowAt(mouseX, mouseY);
        int capacity = SeedVaultBlockEntity.capacity();
        for (Row row : rows) {
            int y = top + row.y() - scroll;
            if (y + row.height() < top || y > top + LIST_HEIGHT) {
                continue;
            }
            if (row.heading() != null) {
                graphics.drawString(font, row.heading(), left + 2, y + 3, HEADING_TEXT, true);
                continue;
            }
            // The seed, then its label: a little paper tag with the name and how many there are.
            graphics.renderItem(row.stack(), left + 1, y + 1);
            int labelLeft = left + 19;
            int labelRight = left + LIST_WIDTH - 1;
            graphics.fill(labelLeft, y + 2, labelRight, y + 16, LABEL_EDGE);
            graphics.fill(labelLeft + 1, y + 3, labelRight - 1, y + 15, row == hovered ? LABEL_HOVERED : LABEL);

            String count = SeedVaultMenu.formatCount(row.entry().count());
            int countWidth = font.width(count);
            int nameRoom = labelRight - labelLeft - countWidth - 10;
            String name = row.name();
            if (font.width(name) > nameRoom) {
                name = font.plainSubstrByWidth(name, nameRoom - font.width("…")) + "…";
            }
            graphics.drawString(font, name, labelLeft + 3, y + 5, LABEL_TEXT, false);
            graphics.drawString(font, count, labelRight - 3 - countWidth, y + 5,
                    row.entry().count() >= capacity ? FULL_TEXT : COUNT_TEXT, false);
        }
        graphics.disableScissor();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        // In place of the "Inventory" label: how much the vault holds.
        SeedVaultContents contents = menu.contents();
        Component summary = Component.translatable("container.reikosfarming.seed_vault.summary",
                contents.kinds(), SeedVaultMenu.formatCount(contents.total()));
        graphics.drawString(font, summary, 8, 131, 0x404040, false);
    }

    private void renderListTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        Row row = rowAt(mouseX, mouseY);
        if (row == null || row.entry() == null || !menu.getCarried().isEmpty()) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(row.stack().getHoverName());
        lines.add(Component.translatable("container.reikosfarming.seed_vault.stored",
                SeedVaultMenu.formatCount(row.entry().count()), SeedVaultMenu.formatCount(SeedVaultBlockEntity.capacity()))
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("container.reikosfarming.seed_vault.take_hint").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("container.reikosfarming.seed_vault.shift_hint").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal(groupName(BuiltInRegistries.ITEM.getKey(row.entry().item()).getNamespace()))
                .withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    // --- Clicking and scrolling

    private boolean isOverList(double mouseX, double mouseY) {
        double x = mouseX - leftPos - LIST_X;
        double y = mouseY - topPos - LIST_Y;
        return x >= 0 && x < LIST_WIDTH && y >= 0 && y < LIST_HEIGHT;
    }

    private boolean isOverScrollbar(double mouseX, double mouseY) {
        double x = mouseX - leftPos - SCROLLBAR_X;
        double y = mouseY - topPos - LIST_Y;
        return x >= 0 && x < SCROLLER_WIDTH && y >= 0 && y < LIST_HEIGHT;
    }

    @Nullable
    private Row rowAt(double mouseX, double mouseY) {
        if (!isOverList(mouseX, mouseY)) {
            return null;
        }
        int y = (int) (mouseY - topPos - LIST_Y) + scroll;
        for (Row row : rows) {
            if (y >= row.y() && y < row.y() + row.height()) {
                return row;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isOverScrollbar(mouseX, mouseY) && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            draggingScroller = maxScroll() > 0;
            scrollTo(mouseY);
            return true;
        }
        if (isOverList(mouseX, mouseY)) {
            if (!menu.getCarried().isEmpty()) {
                // Holding seeds: anywhere on the list puts them in.
                send(button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? SeedVaultMenu.Action.STORE_ONE : SeedVaultMenu.Action.STORE_CARRIED, Items.AIR);
                return true;
            }
            Row row = rowAt(mouseX, mouseY);
            if (row != null && row.entry() != null) {
                Item item = row.entry().item();
                if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    send(SeedVaultMenu.Action.TAKE_HALF, item);
                } else if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    send(hasShiftDown() ? SeedVaultMenu.Action.TAKE_TO_INVENTORY : SeedVaultMenu.Action.TAKE_STACK, item);
                }
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScroller) {
            scrollTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScroller = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (maxScroll() > 0 && (isOverList(mouseX, mouseY) || isOverScrollbar(mouseX, mouseY))) {
            scroll = Mth.clamp(scroll - (int) (scrollY * ROW_HEIGHT), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void scrollTo(double mouseY) {
        double fraction = (mouseY - topPos - LIST_Y - SCROLLER_HEIGHT / 2.0) / (LIST_HEIGHT - SCROLLER_HEIGHT);
        scroll = Mth.clamp((int) Math.round(fraction * maxScroll()), 0, maxScroll());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // While typing in the search box, keys type instead of closing the screen.
        if (search.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            return search.keyPressed(keyCode, scanCode, modifiers) || search.canConsumeInput() || super.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void send(SeedVaultMenu.Action action, Item item) {
        PacketDistributor.sendToServer(new SeedVaultPayloads.Action(menu.containerId, action, item));
    }
}
