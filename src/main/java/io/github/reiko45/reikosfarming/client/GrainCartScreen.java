package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.GrainCartEntity;
import io.github.reiko45.reikosfarming.tractor.GrainCartMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A Grain Cart's screen: its bin as two chests' worth of slots side by side, the player's inventory under the middle, a gauge of
 * how full the bin is on its left, and on its right the button that swings the unloading auger out or folds it, with what the
 * auger's doing under it.
 */
public class GrainCartScreen extends AbstractContainerScreen<GrainCartMenu> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/gui/container/grain_cart.png");
    private static final int TEXTURE_WIDTH = 512;
    private static final int TEXTURE_HEIGHT = 256;
    /** The gauge's inside, relative to the screen's corner (see the texture). */
    private static final int GAUGE_X = 31;
    private static final int GAUGE_Y = 141;
    private static final int GAUGE_WIDTH = 34;
    private static final int GAUGE_HEIGHT = 74;
    private static final int GRAIN = 0xFFD9A93C;
    private static final int GRAIN_LIGHT = 0xFFEFCB6A;
    /** The auger's button and the lines under it. */
    private static final int BUTTON_X = 258;
    private static final int BUTTON_Y = 146;
    private static final int BUTTON_WIDTH = 78;
    private static final int STATUS_Y = 172;
    private static final int TEXT = 0x404040;
    private static final int GOOD = 0x2E7D32;
    private static final int WAITING = 0x9A5B12;

    private Button augerButton;

    public GrainCartScreen(GrainCartMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = GrainCartMenu.WIDTH;
        imageHeight = GrainCartMenu.HEIGHT;
        inventoryLabelX = GrainCartMenu.INVENTORY_X;
        inventoryLabelY = GrainCartMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        augerButton = Button.builder(buttonLabel(), button -> {
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GrainCartMenu.AUGER_BUTTON);
                    }
                })
                .bounds(leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("container.reikosfarming.grain_cart.auger.hint",
                        AttachmentClient.USE_LOADER.getTranslatedKeyMessage())))
                .build();
        addRenderableWidget(augerButton);
        containerTick();
    }

    private Component buttonLabel() {
        GrainCartEntity cart = menu.cart();
        return Component.translatable(cart != null && cart.isAugerOut() ? "container.reikosfarming.grain_cart.fold_auger"
                : "container.reikosfarming.grain_cart.swing_auger");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (augerButton != null) {
            augerButton.setMessage(buttonLabel());
            augerButton.active = menu.cart() != null;
        }
    }

    /** How full the bin is, 0 to 1: its items over what its slots could hold of them. */
    private float fill() {
        int held = 0;
        int room = 0;
        for (int index = 0; index < GrainCartEntity.ROWS * 9; index++) {
            Slot slot = menu.slots.get(index);
            ItemStack stack = slot.getItem();
            held += stack.getCount();
            room += stack.isEmpty() ? 64 : slot.getMaxStackSize(stack);
        }
        return room == 0 ? 0.0F : (float) held / room;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        int height = Mth.ceil(fill() * GAUGE_HEIGHT);
        if (height > 0) {
            int top = topPos + GAUGE_Y + GAUGE_HEIGHT - height;
            graphics.fill(leftPos + GAUGE_X, top, leftPos + GAUGE_X + GAUGE_WIDTH, topPos + GAUGE_Y + GAUGE_HEIGHT, GRAIN);
            graphics.fill(leftPos + GAUGE_X, top, leftPos + GAUGE_X + GAUGE_WIDTH, top + 1, GRAIN_LIGHT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component full = Component.translatable("container.reikosfarming.grain_cart.fill", Math.round(fill() * 100.0F));
        graphics.drawString(font, full, GAUGE_X + GAUGE_WIDTH / 2 - font.width(full) / 2, inventoryLabelY, TEXT, false);
        GrainCartEntity cart = menu.cart();
        if (cart == null) {
            return;
        }
        GrainCartEntity.AugerStatus status = cart.augerStatus();
        int color = switch (status) {
            case UNLOADING -> GOOD;
            case NOTHING_UNDER, FULL -> WAITING;
            default -> TEXT;
        };
        int y = STATUS_Y;
        for (FormattedCharSequence line : font.split(Component.translatable(status.key()), BUTTON_WIDTH)) {
            graphics.drawString(font, line, BUTTON_X, y, color, false);
            y += font.lineHeight;
        }
    }
}
