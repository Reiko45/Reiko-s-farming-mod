package io.github.reiko45.reikosfarming.holiday;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.time.LocalDate;
import java.time.Month;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * A holiday some breads belong to. Each has its season in the real-world calendar, the breads that bake only then (item tag
 * {@code reikosfarming:holiday_bakes/<holiday>}), and the festive decorations that let them bake out of season too (block tag
 * {@code reikosfarming:festive_decorations/<holiday>}). See {@link HolidayBreads}.
 */
public enum Holiday {
    /** Lent and Easter: from Ash Wednesday to Easter Monday. Hot Cross Buns. */
    EASTER,
    /** Christmastime: from 1 December (about Advent) to Epiphany, 6 January. Stollen and Panettone. */
    CHRISTMAS,
    /** Carnival season: from Epiphany, 6 January, to Mardi Gras, the day before Ash Wednesday. King Cake. */
    CARNIVAL;

    private final String id = name().toLowerCase(Locale.ROOT);
    private final TagKey<Item> bakes = ItemTags.create(ReikosFarming.id("holiday_bakes/" + id));
    private final TagKey<Block> decorations = BlockTags.create(ReikosFarming.id("festive_decorations/" + id));

    public String id() {
        return id;
    }

    /** What bakes only in this holiday's season, or by its decorations. */
    public TagKey<Item> bakes() {
        return bakes;
    }

    /** What decorates for this holiday: enough of it near a Bakery Oven, and its breads bake out of season too. */
    public TagKey<Block> decorations() {
        return decorations;
    }

    /** "Christmas", "Easter", "Carnival". */
    public Component displayName() {
        return Component.translatable("holiday.reikosfarming." + id);
    }

    /** When its season is, in words: "from 1 December to 6 January". */
    public Component seasonText() {
        return Component.translatable("holiday.reikosfarming." + id + ".season");
    }

    /** What decorates for it, in words: "Evergreen Garlands or Wreaths". */
    public Component decorationsText() {
        return Component.translatable("holiday.reikosfarming." + id + ".decorations");
    }

    /** Whether {@code date} is in this holiday's season. */
    public boolean inSeason(LocalDate date) {
        int year = date.getYear();
        return switch (this) {
            case CHRISTMAS -> date.getMonth() == Month.DECEMBER || date.getMonth() == Month.JANUARY && date.getDayOfMonth() <= 6;
            case CARNIVAL -> !date.isBefore(LocalDate.of(year, Month.JANUARY, 6)) && !date.isAfter(mardiGras(year));
            case EASTER -> !date.isBefore(ashWednesday(year)) && !date.isAfter(easter(year).plusDays(1));
        };
    }

    /** The holiday {@code stack} bakes for, if it's a holiday bread. */
    public static Optional<Holiday> of(ItemStack stack) {
        for (Holiday holiday : values()) {
            if (stack.is(holiday.bakes)) {
                return Optional.of(holiday);
            }
        }
        return Optional.empty();
    }

    // --- The movable feasts

    /** Easter Sunday in {@code year} (Gregorian calendar), by the anonymous Gregorian algorithm. */
    public static LocalDate easter(int year) {
        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int month = (h + l - 7 * m + 114) / 31;
        int day = (h + l - 7 * m + 114) % 31 + 1;
        return LocalDate.of(year, month, day);
    }

    /** Ash Wednesday, the first day of Lent: 46 days before Easter. */
    public static LocalDate ashWednesday(int year) {
        return easter(year).minusDays(46);
    }

    /** Mardi Gras (Shrove Tuesday), the last day of Carnival: the day before Ash Wednesday. */
    public static LocalDate mardiGras(int year) {
        return ashWednesday(year).minusDays(1);
    }
}
