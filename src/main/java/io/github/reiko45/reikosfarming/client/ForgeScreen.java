package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.smithy.ForgeBlockEntity;
import io.github.reiko45.reikosfarming.smithy.ForgeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;

/**
 * The Blacksmith's Forge's screen: a heat gauge on the left that glows from dull red through orange to white as the forge heats
 * up (with a notch at forging heat), the two metal slots over the fire, the firebox with its flame, and the arrow to what's
 * forged on the right.
 */
public class ForgeScreen extends AbstractContainerScreen<ForgeMenu> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/gui/container/blacksmith_forge.png");
    private static final int ARROW_X = 89;
    private static final int ARROW_Y = 35;
    private static final int ARROW_WIDTH = 24;
    private static final int ARROW_HEIGHT = 17;
    private static final int FLAME_X = 56;
    private static final int FLAME_Y = 37;
    private static final int FLAME_SIZE = 14;
    private static final int GAUGE_X = 13;
    private static final int GAUGE_Y = 17;
    private static final int GAUGE_WIDTH = 10;
    private static final int GAUGE_HEIGHT = 52;

    public ForgeScreen(ForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = ForgeMenu.INVENTORY_Y - 10;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(GAUGE_X - 1, GAUGE_Y - 1, GAUGE_WIDTH + 2, GAUGE_HEIGHT + 2, mouseX, mouseY)) {
            int heat = menu.get(ForgeBlockEntity.DATA_HEAT);
            String glow = heat >= ForgeBlockEntity.WHITE_HEAT ? "white" : heat >= ForgeBlockEntity.FORGING_HEAT ? "orange"
                    : heat > 0 ? "red" : "cold";
            graphics.renderTooltip(font, Component.translatable("container.reikosfarming.blacksmith_forge.heat." + glow,
                    heat * 100 / ForgeBlockEntity.MAX_HEAT), mouseX, mouseY);
        }
        int time = menu.get(ForgeBlockEntity.DATA_TIME);
        if (time > 0 && isHovering(ARROW_X, ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, mouseX, mouseY)) {
            int job = menu.get(ForgeBlockEntity.DATA_JOB);
            Component text;
            if (menu.get(ForgeBlockEntity.DATA_HEAT) < ForgeBlockEntity.FORGING_HEAT) {
                text = Component.translatable("container.reikosfarming.blacksmith_forge.too_cold");
            } else {
                int left = Math.max(0, time - menu.get(ForgeBlockEntity.DATA_PROGRESS));
                float rate = minecraft != null && minecraft.level != null ? minecraft.level.tickRateManager().tickrate() : 20.0F;
                text = Component.translatable(job == ForgeBlockEntity.JOB_REPAIR ? "container.reikosfarming.blacksmith_forge.mending"
                        : "container.reikosfarming.blacksmith_forge.forging", StringUtil.formatTickDuration(left, rate));
            }
            graphics.renderTooltip(font, text, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
        int burn = menu.get(ForgeBlockEntity.DATA_BURN);
        int duration = Math.max(1, menu.get(ForgeBlockEntity.DATA_BURN_DURATION));
        if (burn > 0) {
            int height = Math.max(1, Math.min(FLAME_SIZE, (int) Math.ceil(burn * (float) FLAME_SIZE / duration)));
            graphics.blit(TEXTURE, x + FLAME_X, y + FLAME_Y + FLAME_SIZE - height, 176, 17 + FLAME_SIZE - height, FLAME_SIZE, height);
        }
        int time = menu.get(ForgeBlockEntity.DATA_TIME);
        if (time > 0) {
            int width = Math.min(ARROW_WIDTH, menu.get(ForgeBlockEntity.DATA_PROGRESS) * ARROW_WIDTH / time);
            if (width > 0) {
                graphics.blit(TEXTURE, x + ARROW_X, y + ARROW_Y, 176, 0, width, ARROW_HEIGHT);
            }
        }
        // The gauge fills from the bottom, each row the colour of metal at that heat.
        int heat = menu.get(ForgeBlockEntity.DATA_HEAT);
        int filled = heat * GAUGE_HEIGHT / ForgeBlockEntity.MAX_HEAT;
        for (int row = 0; row < filled; row++) {
            float at = (row + 0.5F) / GAUGE_HEIGHT;
            int top = y + GAUGE_Y + GAUGE_HEIGHT - 1 - row;
            graphics.fill(x + GAUGE_X, top, x + GAUGE_X + GAUGE_WIDTH, top + 1, glowColor(at));
        }
        // A notch at forging heat.
        int notch = y + GAUGE_Y + GAUGE_HEIGHT - ForgeBlockEntity.FORGING_HEAT * GAUGE_HEIGHT / ForgeBlockEntity.MAX_HEAT;
        graphics.fill(x + GAUGE_X - 2, notch, x + GAUGE_X, notch + 1, 0xFF3F3F3F);
        graphics.fill(x + GAUGE_X + GAUGE_WIDTH, notch, x + GAUGE_X + GAUGE_WIDTH + 2, notch + 1, 0xFF3F3F3F);
    }

    /** The colour of hot iron at {@code heat} (0 to 1): dull red, cherry, orange, yellow, then white. */
    private static int glowColor(float heat) {
        float[][] stops = {{0.0F, 0x5A, 0x10, 0x08}, {0.35F, 0xB0, 0x1E, 0x0A}, {0.55F, 0xF0, 0x6A, 0x10}, {0.75F, 0xFF, 0xB0, 0x30},
                {0.9F, 0xFF, 0xF0, 0xA0}, {1.0F, 0xFF, 0xFF, 0xF4}};
        for (int i = 1; i < stops.length; i++) {
            if (heat <= stops[i][0]) {
                float t = (heat - stops[i - 1][0]) / (stops[i][0] - stops[i - 1][0]);
                int r = (int) Mth.lerp(t, stops[i - 1][1], stops[i][1]);
                int g = (int) Mth.lerp(t, stops[i - 1][2], stops[i][2]);
                int b = (int) Mth.lerp(t, stops[i - 1][3], stops[i][3]);
                return 0xFF000000 | r << 16 | g << 8 | b;
            }
        }
        return 0xFFFFFFF4;
    }
}
