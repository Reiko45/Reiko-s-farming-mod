package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.sewing.SewingMenu;
import io.github.reiko45.reikosfarming.sewing.SewingRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The Sewing Table's screen: the cloth, trim and thread slots on the left, the patterns in a grid in the middle (dimmed when
 * there isn't enough on the table for one), each shown in the colours of the cloth on the table, and what's sewn on the right.
 * Hovering a pattern says what it takes.
 */
public class SewingTableScreen extends AbstractContainerScreen<SewingMenu> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/gui/container/sewing_table.png");
    private static final ResourceLocation SCROLLER = ResourceLocation.withDefaultNamespace("container/stonecutter/scroller");
    private static final ResourceLocation SCROLLER_DISABLED = ResourceLocation.withDefaultNamespace("container/stonecutter/scroller_disabled");
    private static final ResourceLocation RECIPE_SELECTED = ResourceLocation.withDefaultNamespace("container/stonecutter/recipe_selected");
    private static final ResourceLocation RECIPE_HIGHLIGHTED = ResourceLocation.withDefaultNamespace("container/stonecutter/recipe_highlighted");
    private static final ResourceLocation RECIPE = ResourceLocation.withDefaultNamespace("container/stonecutter/recipe");
    private static final int COLUMNS = 4;
    private static final int ROWS = 3;
    private static final int BUTTON_WIDTH = 16;
    private static final int BUTTON_HEIGHT = 18;
    private static final int RECIPES_X = 52;
    private static final int RECIPES_Y = 14;
    private static final int SCROLLER_X = 119;
    private static final int SCROLLER_Y = 15;
    private static final int SCROLLER_HEIGHT = 54;

    private float scrollOffs;
    private boolean scrolling;
    private int startIndex;

    public SewingTableScreen(SewingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        titleLabelY--;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
        int scroll = (int) ((SCROLLER_HEIGHT - 13) * scrollOffs);
        graphics.blitSprite(isScrollBarActive() ? SCROLLER : SCROLLER_DISABLED, x + SCROLLER_X, y + SCROLLER_Y + scroll, 12, 15);
        int last = startIndex + COLUMNS * ROWS;
        List<?> recipes = menu.getRecipes();
        for (int index = startIndex; index < last && index < recipes.size(); index++) {
            int slot = index - startIndex;
            int buttonX = x + RECIPES_X + slot % COLUMNS * BUTTON_WIDTH;
            int buttonY = y + RECIPES_Y + slot / COLUMNS * BUTTON_HEIGHT + 2;
            ResourceLocation sprite = index == menu.getSelectedRecipeIndex() ? RECIPE_SELECTED
                    : mouseX >= buttonX && mouseY >= buttonY && mouseX < buttonX + BUTTON_WIDTH && mouseY < buttonY + BUTTON_HEIGHT
                    ? RECIPE_HIGHLIGHTED : RECIPE;
            graphics.blitSprite(sprite, buttonX, buttonY - 1, BUTTON_WIDTH, BUTTON_HEIGHT);
            graphics.renderItem(menu.preview(index), buttonX, buttonY);
            if (!menu.canSew(index)) {
                // Not enough on the table for this one: greyed out.
                graphics.fill(buttonX, buttonY, buttonX + 16, buttonY + 16, 300, 0x88555555);
            }
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int last = startIndex + COLUMNS * ROWS;
        for (int index = startIndex; index < last && index < menu.getRecipes().size(); index++) {
            int slot = index - startIndex;
            int buttonX = leftPos + RECIPES_X + slot % COLUMNS * BUTTON_WIDTH;
            int buttonY = topPos + RECIPES_Y + slot / COLUMNS * BUTTON_HEIGHT + 2;
            if (mouseX >= buttonX && mouseX < buttonX + BUTTON_WIDTH && mouseY >= buttonY && mouseY < buttonY + BUTTON_HEIGHT) {
                graphics.renderComponentTooltip(font, tooltip(index), mouseX, mouseY);
            }
        }
    }

    /** A pattern's name, how many it makes, and what it takes. */
    private List<Component> tooltip(int index) {
        SewingRecipe recipe = menu.getRecipes().get(index).value();
        ItemStack result = menu.preview(index);
        List<Component> lines = new ArrayList<>();
        lines.add(result.getCount() > 1
                ? Component.translatable("container.reikosfarming.sewing_table.makes", result.getCount(), result.getHoverName())
                : result.getHoverName().copy());
        String key = "container.reikosfarming.sewing_table.";
        lines.add(Component.translatable(key + "cloth", recipe.clothCount()).withStyle(ChatFormatting.GRAY));
        if (recipe.trimCount() > 0) {
            lines.add(Component.translatable(key + "trim", recipe.trimCount()).withStyle(ChatFormatting.GRAY));
        }
        if (recipe.threadCount() > 0) {
            lines.add(Component.translatable(key + "thread", recipe.threadCount()).withStyle(ChatFormatting.GRAY));
        }
        if (recipe.takesFilling()) {
            lines.add(Component.translatable(key + (recipe.fillingOptional() ? "filling_optional" : "filling"), recipe.fillingCount())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (!menu.canSew(index)) {
            lines.add(Component.translatable(key + "not_enough").withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        scrolling = false;
        int last = startIndex + COLUMNS * ROWS;
        for (int index = startIndex; index < last && index < menu.getRecipes().size(); index++) {
            int slot = index - startIndex;
            double dx = mouseX - (leftPos + RECIPES_X + slot % COLUMNS * BUTTON_WIDTH);
            double dy = mouseY - (topPos + RECIPES_Y + slot / COLUMNS * BUTTON_HEIGHT);
            if (dx >= 0 && dy >= 0 && dx < BUTTON_WIDTH && dy < BUTTON_HEIGHT && minecraft != null && minecraft.player != null
                    && minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, index)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.0F));
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
                return true;
            }
        }
        int scrollerX = leftPos + SCROLLER_X;
        int scrollerY = topPos + 9;
        if (mouseX >= scrollerX && mouseX < scrollerX + 12 && mouseY >= scrollerY && mouseY < scrollerY + SCROLLER_HEIGHT) {
            scrolling = true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (scrolling && isScrollBarActive()) {
            int top = topPos + RECIPES_Y;
            scrollOffs = Mth.clamp(((float) mouseY - top - 7.5F) / (SCROLLER_HEIGHT - 15.0F), 0.0F, 1.0F);
            startIndex = (int) (scrollOffs * offscreenRows() + 0.5) * COLUMNS;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isScrollBarActive()) {
            scrollOffs = Mth.clamp(scrollOffs - (float) scrollY / offscreenRows(), 0.0F, 1.0F);
            startIndex = (int) (scrollOffs * offscreenRows() + 0.5) * COLUMNS;
        }
        return true;
    }

    private boolean isScrollBarActive() {
        return menu.getRecipes().size() > COLUMNS * ROWS;
    }

    private int offscreenRows() {
        return (menu.getRecipes().size() + COLUMNS - 1) / COLUMNS - ROWS;
    }
}
