package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.resources.ResourceLocation;

/**
 * The Farm Ledger, open: the vanilla book screen on the ledger's own pages, ruled cream paper with a red margin and a
 * column for the figures, in a maroon cloth binding with leather corners.
 */
public class LedgerScreen extends BookViewScreen {
    private static final ResourceLocation PAGE = ReikosFarming.id("textures/gui/farm_ledger.png");

    public LedgerScreen(BookAccess pages) {
        super(pages);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        graphics.blit(PAGE, (width - IMAGE_WIDTH) / 2, 2, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
    }
}
