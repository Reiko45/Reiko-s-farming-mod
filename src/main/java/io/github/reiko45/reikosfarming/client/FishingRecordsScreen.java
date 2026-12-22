package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.gamefish.ClientFishRecords;
import io.github.reiko45.reikosfarming.gamefish.FishCatch;
import io.github.reiko45.reikosfarming.gamefish.FishRecords;
import io.github.reiko45.reikosfarming.gamefish.FishRecordsPayload;
import io.github.reiko45.reikosfarming.gamefish.FishSize;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A Fishing Record Board read close to: every fish, the biggest there has been and who caught it, and your own best. */
public class FishingRecordsScreen extends Screen {
    private static final ResourceLocation WOOD = ResourceLocation.withDefaultNamespace("textures/block/dark_oak_planks.png");
    private static final int WIDTH = 316;
    private static final int ROW = 16;
    private static final int HEAD = 34;
    /** Where the columns start: the fish, the record, and your own. */
    private static final int NAME = 26;
    private static final int RECORD = 116;
    private static final int YOURS = 224;
    private static final int SLATE = 0xFF27302B;
    private static final int SLATE_LIGHT = 0xFF2E3933;
    private static final int LINE = 0xFF46544B;
    private static final int CHALK = 0xFFF1EFE2;
    private static final int GOLD = 0xFFFFD66B;
    private static final int FAINT = 0xFF93A096;

    private final List<Item> kinds;

    public FishingRecordsScreen() {
        super(Component.translatable("screen.reikosfarming.fishing_records"));
        kinds = FishRecords.kinds();
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new FishingRecordsScreen());
    }

    private int height() {
        return HEAD + kinds.size() * ROW + 6;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = (width - WIDTH) / 2;
        int top = Math.max(8, (height - height()) / 2);
        graphics.drawCenteredString(font, title, width / 2, top + 5, GOLD);
        graphics.drawString(font, Component.translatable("screen.reikosfarming.fishing_records.record"), left + RECORD, top + 20, FAINT, false);
        graphics.drawString(font, Component.translatable("screen.reikosfarming.fishing_records.yours"), left + YOURS, top + 20, FAINT, false);
        List<Component> tooltip = null;
        for (int row = 0; row < kinds.size(); row++) {
            Item fish = kinds.get(row);
            FishRecordsPayload.Row known = ClientFishRecords.of(fish);
            int y = top + HEAD + row * ROW;
            boolean over = mouseX >= left + 6 && mouseX < left + WIDTH - 6 && mouseY >= y && mouseY < y + ROW;
            graphics.renderItem(new ItemStack(fish), left + 7, y);
            graphics.drawString(font, clip(FishSize.name(fish), RECORD - NAME - 4), left + NAME, y + 4, CHALK, false);
            if (known == null) {
                graphics.drawString(font, Component.translatable("block.reikosfarming.fishing_record_board.none"), left + RECORD, y + 4, FAINT, false);
            } else {
                int far = mark(graphics, fish, known.record(), left + RECORD, y + 4);
                graphics.drawString(font, clip(Component.literal(known.record().angler()), left + YOURS - far - 10), far + 5, y + 4, CHALK, false);
                if (known.own().isPresent()) {
                    mark(graphics, fish, known.own().get(), left + YOURS, y + 4);
                } else {
                    graphics.drawString(font, "-", left + YOURS, y + 4, FAINT, false);
                }
            }
            if (over) {
                tooltip = about(fish, known);
            }
        }
        if (tooltip != null) {
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    /** A weight, in gold if it was a trophy. Returns where it ends. */
    private int mark(GuiGraphics graphics, Item fish, FishCatch landed, int x, int y) {
        FishSize size = FishSize.of(fish);
        return graphics.drawString(font, FishSize.shown(landed.weight()), x, y, size != null && size.isTrophy(landed.weight()) ? GOLD : CHALK, false);
    }

    private FormattedCharSequence clip(Component text, int room) {
        return font.split(text, Math.max(12, room)).stream().findFirst().orElse(FormattedCharSequence.EMPTY);
    }

    /** The whole story of a fish. */
    private List<Component> about(Item fish, @Nullable FishRecordsPayload.Row known) {
        List<Component> lines = new ArrayList<>();
        lines.add(FishSize.name(fish));
        FishSize size = FishSize.of(fish);
        if (size == null) {
            return lines;
        }
        String key = "screen.reikosfarming.fishing_records.";
        if (known == null) {
            lines.add(Component.translatable(key + "nobody").withStyle(ChatFormatting.GRAY));
        } else {
            FishCatch best = known.record();
            lines.add(Component.translatable(key + "best", FishSize.both(best.weight()), size.length(best.weight())).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("item.reikosfarming.trophy_fish.caught", best.angler(), best.day()).withStyle(ChatFormatting.GRAY));
            known.own().ifPresent(own -> lines.add(Component.translatable(key + "own", FishSize.both(own.weight()), size.length(own.weight()), own.day())));
            lines.add(Component.translatable(key + "count", known.count()).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable(key + "trophy", FishSize.both(size.typical() * FishSize.TROPHY)).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    /** A slate in a frame of dark oak. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = (width - WIDTH) / 2;
        int top = Math.max(8, (height - height()) / 2);
        int bottom = top + height();
        graphics.fill(left - 7, top - 7, left + WIDTH + 7, bottom + 7, 0xFF1A0F07);
        graphics.blit(WOOD, left - 6, top - 6, 0.0F, 0.0F, WIDTH + 12, height() + 12, 16, 16);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, bottom + 1, 0xFF1A0F07);
        graphics.fill(left, top, left + WIDTH, bottom, SLATE);
        for (int row = 0; row < kinds.size(); row++) {
            int y = top + HEAD + row * ROW;
            if (row % 2 == 0) {
                graphics.fill(left + 4, y, left + WIDTH - 4, y + ROW, SLATE_LIGHT);
            }
        }
        graphics.fill(left + 4, top + HEAD - 2, left + WIDTH - 4, top + HEAD - 1, LINE);
        graphics.fill(left + RECORD - 5, top + 18, left + RECORD - 4, bottom - 5, LINE);
        graphics.fill(left + YOURS - 5, top + 18, left + YOURS - 4, bottom - 5, LINE);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
