package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.resources.ResourceLocation;

/** The Herd Book, open: the vanilla book screen on the book's own pages, plain cream paper in a green leather binding. */
public class HerdBookScreen extends BookViewScreen {
    private static final ResourceLocation PAGE = ReikosFarming.id("textures/gui/herd_book.png");

    public HerdBookScreen(BookAccess pages) {
        super(pages);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        graphics.blit(PAGE, (width - IMAGE_WIDTH) / 2, 2, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
    }
}
