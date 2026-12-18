package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.CareState;
import io.github.reiko45.reikosfarming.vet.Examination;
import io.github.reiko45.reikosfarming.vet.HealthSigns;
import io.github.reiko45.reikosfarming.vet.Injuries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;

/**
 * The little pictures the Vet Bench's board and the Stethoscope show an animal's health with: a face for its mood, wheat when
 * it's hungry, and a mark for each thing that ails it or has been seen to; a health bar; its spawn egg as its portrait; and the
 * tooltip that spells it all out.
 */
public final class VetIcons {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/gui/vet_icons.png");
    /** Each icon is this many pixels square, side by side in one strip. */
    public static final int SIZE = 9;
    private static final int TEXTURE_WIDTH = 144;
    private static final int TEXTURE_HEIGHT = 9;

    // Where each icon is in the strip.
    static final int VERY_HAPPY = 0;
    static final int HAPPY = 1;
    static final int CONTENT = 2;
    static final int UNHAPPY = 3;
    static final int HUNGRY = 4;
    static final int STARVING = 5;
    static final int SICK = 6;
    static final int WOUND = 7;
    static final int BANDAGED = 8;
    static final int LAME = 9;
    static final int SPLINTED = 10;
    static final int TICKS = 11;
    static final int WORMS = 12;
    static final int VACCINATED = 13;
    static final int DEWORMED = 14;
    static final int PATIENT = 15;

    private VetIcons() {
    }

    public static void draw(GuiGraphics graphics, int icon, int x, int y) {
        graphics.blit(TEXTURE, x, y, icon * SIZE, 0, SIZE, SIZE, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    /** The icons for {@code signs}, in the order they're drawn: mood first, then hunger, then what ails it, then prevention. */
    public static List<Integer> icons(HealthSigns signs) {
        List<Integer> icons = new ArrayList<>();
        icons.add(switch (signs.mood()) {
            case VERY_HAPPY -> VERY_HAPPY;
            case HAPPY -> HAPPY;
            case CONTENT -> CONTENT;
            case UNHAPPY -> UNHAPPY;
        });
        if (signs.hunger() == CareState.Hunger.STARVING) {
            icons.add(STARVING);
        } else if (signs.hunger() == CareState.Hunger.HUNGRY) {
            icons.add(HUNGRY);
        }
        if (signs.sick()) {
            icons.add(SICK);
        }
        if (signs.wounded()) {
            icons.add(signs.bandaged() ? BANDAGED : WOUND);
        }
        if (signs.lame()) {
            icons.add(signs.splinted() ? SPLINTED : LAME);
        }
        if (signs.worms()) {
            icons.add(WORMS);
        }
        if (signs.ticks()) {
            icons.add(TICKS);
        }
        if (signs.vaccinated()) {
            icons.add(VACCINATED);
        }
        if (signs.dewormed()) {
            icons.add(DEWORMED);
        }
        return icons;
    }

    /** Draws {@code signs}' icons in a row from {@code x}, at most {@code room} pixels wide. Returns the width drawn. */
    public static int drawSigns(GuiGraphics graphics, HealthSigns signs, int x, int y, int room) {
        int drawn = 0;
        for (int icon : icons(signs)) {
            if (drawn + SIZE > room) {
                break;
            }
            draw(graphics, icon, x + drawn, y);
            drawn += SIZE + 1;
        }
        return drawn;
    }

    /** A health bar {@code width} by {@code height}: green when it's mostly well, then yellow, then red. */
    public static void drawHealth(GuiGraphics graphics, HealthSigns signs, int x, int y, int width, int height) {
        float share = signs.maxHealth() > 0.0F ? Math.max(0.0F, Math.min(1.0F, signs.health() / signs.maxHealth())) : 0.0F;
        int color = share > 0.6F ? 0xFF3FB34F : share > 0.3F ? 0xFFE0B020 : 0xFFD03A2E;
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF2A2A2A);
        graphics.fill(x, y, x + width, y + height, 0xFF5A5A5A);
        graphics.fill(x, y, x + Math.round(width * share), y + height, color);
    }

    /** The animal's portrait: its spawn egg, or a lead for an animal that has none. */
    public static ItemStack portrait(Animal animal) {
        SpawnEggItem egg = SpawnEggItem.byId(animal.getType());
        return new ItemStack(egg != null ? egg : Items.LEAD);
    }

    /** The animal's name for the board: its own name if it has one, else its breed's or kind's. */
    public static Component name(Animal animal) {
        return animal.hasCustomName() ? animal.getDisplayName() : Breeds.displayName(animal);
    }

    /** What the board's tooltip says about an animal: its name, health, mood and appetite, and each thing that ails it. */
    public static List<Component> tooltip(Animal animal, HealthSigns signs) {
        List<Component> lines = new ArrayList<>();
        lines.add(name(animal).copy().withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("vet.reikosfarming.board.health", Examination.hearts(signs.health()), Examination.hearts(signs.maxHealth()))
                .withStyle(signs.hurt() ? ChatFormatting.RED : ChatFormatting.GREEN));
        lines.add(Component.translatable("vet.reikosfarming.board.mood", Component.translatable(signs.mood().key()),
                Component.translatable(signs.hunger().key())).withStyle(ChatFormatting.GRAY));
        if (signs.sick()) {
            lines.add(Component.translatable("vet.reikosfarming.board.sick").withStyle(ChatFormatting.RED));
        }
        if (signs.wounded()) {
            lines.add(Component.translatable(signs.bandaged() ? "vet.reikosfarming.board.wound_dressed" : "vet.reikosfarming.board.wound")
                    .withStyle(signs.bandaged() ? ChatFormatting.WHITE : ChatFormatting.RED));
        }
        if (signs.lame()) {
            lines.add(Component.translatable(signs.splinted() ? "vet.reikosfarming.board.splinted" : "vet.reikosfarming.board.lame")
                    .withStyle(signs.splinted() ? ChatFormatting.WHITE : ChatFormatting.RED));
        }
        if (signs.worms()) {
            lines.add(Component.translatable("vet.reikosfarming.board.worms").withStyle(ChatFormatting.RED));
        }
        if (signs.ticks()) {
            lines.add(Component.translatable("vet.reikosfarming.board.ticks").withStyle(ChatFormatting.RED));
        }
        if (signs.vaccinated()) {
            lines.add(Component.translatable("vet.reikosfarming.board.vaccinated", Examination.duration(Injuries.vaccinatedFor(animal)))
                    .withStyle(ChatFormatting.AQUA));
        }
        if (signs.dewormed()) {
            lines.add(Component.translatable("vet.reikosfarming.board.dewormed", Examination.duration(Injuries.dewormedFor(animal)))
                    .withStyle(ChatFormatting.AQUA));
        }
        return lines;
    }
}
