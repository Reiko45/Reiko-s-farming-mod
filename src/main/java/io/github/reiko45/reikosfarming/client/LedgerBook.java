package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ledger.LedgerData;
import io.github.reiko45.reikosfarming.ledger.LedgerData.Kind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/**
 * Builds the Farm Ledger's pages from what the server sent, and opens them on ruled ledger paper ({@link LedgerScreen}).
 * Client only.
 *
 * <p>Pages: a title page with the totals and a clickable list of contents, this week's crops and animal goods day by day as
 * tally bars (against the week before), the best crops of all time with their silver and gold, every animal good and
 * animal raised, a daily log of the days it keeps (newest first), and how the ledger is kept.
 */
public final class LedgerBook {
    private static final String KEY = "ledger.reikosfarming.";
    /** Days in a week, for the week pages. */
    private static final int WEEK = 7;
    /** How many crops the best crops pages list. */
    private static final int BEST_CROPS = 24;

    private LedgerBook() {
    }

    /** Opens the ledger: {@code data} as the server sent it, on day {@code today}. */
    public static void open(LedgerData data, long today, int keepDays, boolean enabled) {
        Minecraft.getInstance().setScreen(new LedgerScreen(new BookViewScreen.BookAccess(pages(data, today, keepDays, enabled))));
    }

    public static List<Component> pages(LedgerData data, long today, int keepDays, boolean enabled) {
        Font font = Minecraft.getInstance().font;
        List<Component> how = AlmanacBook.paginate(font, howParagraphs(keepDays), true);
        if (data.isEmpty()) {
            List<Component> title = new ArrayList<>(titleHead(today));
            title.add(Component.literal(" "));
            title.add(Component.translatable(KEY + "empty").withStyle(ChatFormatting.DARK_GRAY));
            if (!enabled) {
                title.add(Component.translatable(KEY + "disabled").withStyle(ChatFormatting.DARK_RED));
            }
            List<Component> pages = new ArrayList<>(AlmanacBook.paginate(font, title, false));
            pages.addAll(how);
            return pages;
        }
        List<List<Component>> sections = List.of(
                weekPages(font, data, today),
                bestCropPages(font, data),
                goodsPages(font, data),
                logPages(font, data, today, keepDays),
                how);
        // The title page links to each section, so count its pages first (the links don't change how the text fits).
        int titlePages = AlmanacBook.paginate(font, titleLines(font, data, today, enabled, new int[sections.size()]), false).size();
        int[] starts = new int[sections.size()];
        int page = 1 + titlePages; // page numbers start at 1
        for (int i = 0; i < sections.size(); i++) {
            starts[i] = page;
            page += sections.get(i).size();
        }
        List<Component> pages = new ArrayList<>(AlmanacBook.paginate(font, titleLines(font, data, today, enabled, starts), false));
        sections.forEach(pages::addAll);
        return pages;
    }

    // ---- the title page

    private static List<Component> titleHead(long today) {
        Component name = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getName() : Component.literal("?");
        return List.of(
                Component.translatable(KEY + "title").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD),
                Component.translatable(KEY + "kept_by", name).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC),
                Component.translatable(KEY + "today", day(today)));
    }

    /** The title page: who keeps it, the totals, the best day, and the contents, linking to the pages in {@code starts}. */
    private static List<Component> titleLines(Font font, LedgerData data, long today, boolean enabled, int[] starts) {
        List<Component> lines = new ArrayList<>(titleHead(today));
        lines.add(Component.literal(" ")); // a blank line: an empty one would count as no lines when paginating
        lines.add(leader(font, Component.translatable(KEY + "total.crops"), number(data.total(Kind.CROPS))));
        lines.add(leader(font, Component.translatable(KEY + "total.goods"), number(data.total(Kind.GOODS))));
        lines.add(leader(font, Component.translatable(KEY + "total.raised"), number(data.total(Kind.RAISED))));
        long bestDay = -1;
        int best = 0;
        for (long day : data.days().keySet()) {
            int crops = data.dayTotal(day, Kind.CROPS);
            if (crops > best) {
                best = crops;
                bestDay = day;
            }
        }
        if (bestDay >= 0) {
            lines.add(leader(font, Component.translatable(KEY + "best_day"), Component.translatable(KEY + "day", day(bestDay))));
        }
        if (!enabled) {
            lines.add(Component.translatable(KEY + "disabled").withStyle(ChatFormatting.DARK_RED));
        }
        lines.add(Component.literal(" "));
        String[] contents = {"week", "best", "goods", "log", "how"};
        for (int i = 0; i < contents.length; i++) {
            lines.add(Component.literal("▸ ").append(Component.translatable(KEY + "contents." + contents[i])).withStyle(Style.EMPTY
                    .withColor(ChatFormatting.DARK_BLUE)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(starts[i])))));
        }
        return lines;
    }

    // ---- this week

    /** This week's crops, then its animal goods: a tally bar for each day, newest first, and how the week compares. */
    private static List<Component> weekPages(Font font, LedgerData data, long today) {
        List<Component> pages = new ArrayList<>();
        for (Kind kind : List.of(Kind.CROPS, Kind.GOODS)) {
            List<Component> lines = new ArrayList<>();
            lines.add(heading("week." + kind.key()));
            int[] counts = new int[WEEK];
            int max = 0;
            int labelWidth = 0;
            for (int i = 0; i < WEEK; i++) {
                counts[i] = data.dayTotal(today - i, kind);
                max = Math.max(max, counts[i]);
                labelWidth = Math.max(labelWidth, font.width(dayLabel(today - i, i == 0)));
            }
            int numberWidth = font.width(number(max));
            for (int i = 0; i < WEEK; i++) {
                lines.add(bar(font, today - i, i == 0, counts[i], max, labelWidth, numberWidth));
            }
            lines.add(Component.literal(" "));
            int thisWeek = sum(data, kind, today, WEEK);
            lines.add(leader(font, Component.translatable(KEY + "week.total"), number(thisWeek)));
            int before = sum(data, kind, today - WEEK, WEEK);
            if (before > 0) {
                int change = Math.round((thisWeek - before) * 100.0F / before);
                String key = change > 0 ? "week.up" : change < 0 ? "week.down" : "week.same";
                lines.add(Component.translatable(KEY + key, Math.abs(change)).withStyle(change >= 0 ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));
            }
            ResourceLocation top = null;
            int topCount = 0;
            for (Map.Entry<ResourceLocation, Integer> entry : weekCounts(data, kind, today).entrySet()) {
                if (entry.getValue() > topCount || entry.getValue() == topCount && top != null && entry.getKey().compareTo(top) < 0) {
                    top = entry.getKey();
                    topCount = entry.getValue();
                }
            }
            if (top != null) {
                lines.add(Component.literal(" "));
                lines.add(Component.translatable(KEY + "week.top." + kind.key()).withStyle(ChatFormatting.DARK_GRAY));
                lines.add(leader(font, name(kind, top).copy().withStyle(ChatFormatting.DARK_BLUE), number(topCount)));
            }
            pages.addAll(AlmanacBook.paginate(font, lines, false));
        }
        return pages;
    }

    /** Everything of {@code kind} written down over {@code days} days up to {@code last}. */
    private static int sum(LedgerData data, Kind kind, long last, int days) {
        int total = 0;
        for (int i = 0; i < days; i++) {
            total += data.dayTotal(last - i, kind);
        }
        return total;
    }

    /** Each thing of {@code kind} written down this week, with its count. */
    private static Map<ResourceLocation, Integer> weekCounts(LedgerData data, Kind kind, long today) {
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        for (int i = 0; i < WEEK; i++) {
            data.onDay(today - i, kind).forEach((id, count) -> counts.merge(id, count, Integer::sum));
        }
        return counts;
    }

    /** "Day 42 |||||| 312": the day, a tally bar as long as its share of the best day's, and the count. */
    private static Component bar(Font font, long day, boolean today, int count, int max, int labelWidth, int numberWidth) {
        MutableComponent label = dayLabel(day, today);
        int room = AlmanacBook.PAGE_WIDTH - 1 - labelWidth - numberWidth - 2 * font.width(" ");
        int most = Math.max(1, room / font.width("|"));
        int length = max <= 0 ? 0 : Math.round((float) count * most / max);
        if (count > 0) {
            length = Math.max(1, length);
        }
        MutableComponent line = Component.empty().append(label).append(pad(labelWidth - font.width(label))).append(" ");
        if (length > 0) {
            line.append(Component.literal("|".repeat(length)).withStyle(ChatFormatting.DARK_GREEN));
            line.append(" ").append(number(count));
        } else {
            line.append(Component.literal("-").withStyle(ChatFormatting.GRAY));
        }
        return line;
    }

    /** "Day 42", in bold for today. */
    private static MutableComponent dayLabel(long day, boolean today) {
        MutableComponent label = Component.translatable(KEY + "day", day(day));
        return today ? label.withStyle(ChatFormatting.BOLD) : label;
    }

    // ---- best crops

    /** The crops harvested most since the ledger began, best first, with how many came out silver and gold. */
    private static List<Component> bestCropPages(Font font, LedgerData data) {
        List<Component> lines = new ArrayList<>();
        lines.add(heading("best"));
        List<Map.Entry<ResourceLocation, Long>> crops = sorted(data.totals(Kind.CROPS));
        boolean anyQuality = crops.stream().anyMatch(crop -> data.gold(crop.getKey()) > 0 || data.silver(crop.getKey()) > 0);
        if (anyQuality) {
            lines.add(Component.empty()
                    .append(Component.translatable(KEY + "best.gold").withStyle(ChatFormatting.GOLD))
                    .append("   ")
                    .append(Component.translatable(KEY + "best.silver").withStyle(ChatFormatting.DARK_GRAY)));
        }
        for (int i = 0; i < Math.min(BEST_CROPS, crops.size()); i++) {
            ResourceLocation id = crops.get(i).getKey();
            // A crop and its silver and gold under it are one paragraph, so they stay on the same page.
            MutableComponent entry = Component.empty()
                    .append(leader(font, Component.literal((i + 1) + ". ").append(name(Kind.CROPS, id)), number(crops.get(i).getValue())));
            long gold = data.gold(id);
            long silver = data.silver(id);
            if (gold > 0 || silver > 0) {
                entry.append("\n    ");
                if (gold > 0) {
                    entry.append(Component.translatable(KEY + "gold", number(gold)).withStyle(ChatFormatting.GOLD));
                }
                if (gold > 0 && silver > 0) {
                    entry.append("   ");
                }
                if (silver > 0) {
                    entry.append(Component.translatable(KEY + "silver", number(silver)).withStyle(ChatFormatting.DARK_GRAY));
                }
            }
            lines.add(entry);
        }
        if (crops.isEmpty()) {
            lines.add(Component.translatable(KEY + "none").withStyle(ChatFormatting.DARK_GRAY));
        } else if (crops.size() > BEST_CROPS) {
            lines.add(Component.translatable(KEY + "more", crops.size() - BEST_CROPS).withStyle(ChatFormatting.DARK_GRAY));
        }
        return AlmanacBook.paginate(font, lines, false);
    }

    // ---- animal goods and animals raised

    private static List<Component> goodsPages(Font font, LedgerData data) {
        List<Component> lines = new ArrayList<>();
        for (Kind kind : List.of(Kind.GOODS, Kind.PANTRY, Kind.MARKET, Kind.RAISED)) {
            if (kind != Kind.GOODS) {
                lines.add(Component.literal(" "));
            }
            lines.add(heading("totals." + kind.key()));
            List<Map.Entry<ResourceLocation, Long>> things = sorted(data.totals(kind));
            for (Map.Entry<ResourceLocation, Long> thing : things) {
                lines.add(leader(font, name(kind, thing.getKey()), number(thing.getValue())));
            }
            if (things.isEmpty()) {
                lines.add(Component.translatable(KEY + "none").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        return AlmanacBook.paginate(font, lines, false);
    }

    // ---- the daily log

    /**
     * A table of the days it keeps, newest first, one line each: how many crops were picked, animal goods gathered and
     * animals bred that day. Each page has the column headings at its top.
     */
    private static List<Component> logPages(Font font, LedgerData data, long today, int keepDays) {
        int[] rights = logColumns(font);
        Component headings = logRow(font, rights, ChatFormatting.DARK_GRAY,
                Component.translatable(KEY + "log.day"), Component.translatable(KEY + "log.crops"),
                Component.translatable(KEY + "log.goods"), Component.translatable(KEY + "log.raised"));
        long first = Math.max(Math.max(0, data.firstDay()), today - keepDays + 1);
        List<Component> pages = new ArrayList<>();
        List<Component> lines = new ArrayList<>();
        lines.add(heading("log"));
        lines.add(headings);
        for (long day = today; day >= first; day--) {
            if (lines.size() == AlmanacBook.PAGE_LINES) {
                pages.add(AlmanacBook.joinLines(lines));
                lines = new ArrayList<>();
                lines.add(headings);
            }
            // Today's line is in bold: each cell on its own, as the spaces between them must stay their own width.
            Style style = day == today ? Style.EMPTY.withBold(true) : Style.EMPTY;
            Component[] cells = new Component[4];
            cells[0] = Component.literal(day(day)).withStyle(style);
            Kind[] kinds = {Kind.CROPS, Kind.GOODS, Kind.RAISED};
            for (int k = 0; k < kinds.length; k++) {
                int count = data.dayTotal(day, kinds[k]);
                cells[k + 1] = count > 0 ? Component.literal(number(count)).withStyle(style)
                        : Component.literal("-").withStyle(style.withColor(ChatFormatting.GRAY));
            }
            lines.add(logRow(font, rights, null, cells));
        }
        pages.add(AlmanacBook.joinLines(lines));
        return pages;
    }

    /**
     * Where the daily log's four columns end, in pixels from the left: the headings and numbers line up on their right.
     * The headings sit a space apart, and any room left over on the line goes between them.
     */
    private static int[] logColumns(Font font) {
        String[] keys = {"log.day", "log.crops", "log.goods", "log.raised"};
        int space = font.width(" ");
        int[] rights = new int[keys.length];
        int x = -space;
        for (int i = 0; i < keys.length; i++) {
            x += space + font.width(Component.translatable(KEY + keys[i]));
            rights[i] = x;
        }
        int spare = Math.max(0, AlmanacBook.PAGE_WIDTH - x);
        for (int i = 1; i < keys.length; i++) {
            rights[i] += spare * i / (keys.length - 1);
        }
        return rights;
    }

    /** One line of the daily log: each cell lined up on the right of its column. */
    private static MutableComponent logRow(Font font, int[] rights, @Nullable ChatFormatting style, Component... cells) {
        MutableComponent row = Component.empty();
        int x = 0;
        for (int i = 0; i < cells.length; i++) {
            Component cell = style == null ? cells[i] : cells[i].copy().withStyle(style);
            int width = font.width(cell);
            Component space = pad(rights[i] - width - x);
            row.append(space).append(cell);
            x += font.width(space) + width;
        }
        return row;
    }

    /**
     * Blank space as near to {@code width} pixels as it can be made, never wider: spaces are 4 pixels and bold ones 5, so
     * any width from 12 up comes out exactly.
     */
    private static Component pad(int width) {
        if (width < 4) {
            return Component.empty();
        }
        for (int bold = 0; bold <= 3; bold++) {
            int rest = width - 5 * bold;
            if (rest >= 0 && rest % 4 == 0) {
                return Component.empty().append(" ".repeat(rest / 4)).append(Component.literal(" ".repeat(bold)).withStyle(ChatFormatting.BOLD));
            }
        }
        // 6, 7 and 11 can't be made: one pixel short of the nearest that can.
        return pad(width - 1);
    }

    // ---- how it's kept

    private static List<Component> howParagraphs(int keepDays) {
        return List.of(
                heading("how"),
                Component.translatable(KEY + "how.1"),
                Component.translatable(KEY + "how.2"),
                Component.translatable(KEY + "how.3"),
                Component.translatable(KEY + "how.4", keepDays));
    }

    // ---- bits

    private static Component heading(String key) {
        return Component.translatable(KEY + key).withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD);
    }

    /** A day as players count them, from 1. */
    private static String day(long day) {
        return number(day + 1);
    }

    private static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    private static <T extends Comparable<T>> List<Map.Entry<ResourceLocation, T>> sorted(Map<ResourceLocation, T> counts) {
        List<Map.Entry<ResourceLocation, T>> list = new ArrayList<>(counts.entrySet());
        list.sort(Map.Entry.<ResourceLocation, T>comparingByValue().reversed().thenComparing(entry -> entry.getKey().toString()));
        return list;
    }

    /** The name of an item (crops and goods) or an animal (raised), or its ID if this game doesn't know it. */
    private static Component name(Kind kind, ResourceLocation id) {
        if (kind == Kind.RAISED) {
            return EntityType.byString(id.toString()).map(EntityType::getDescription).orElse(Component.literal(id.toString()));
        }
        return BuiltInRegistries.ITEM.getOptional(id).map(item -> new ItemStack(item).getHoverName())
                .orElse(Component.literal(id.toString()));
    }

    /**
     * "Wheat .......... 1,204": {@code label}, dots, then {@code value}, filling the line as a ledger's columns do. A label
     * too long for the line is cut short.
     */
    private static Component leader(Font font, Component label, String value) {
        return leader(font, label, Component.literal(value));
    }

    private static Component leader(Font font, Component label, Component value) {
        int space = font.width(" ");
        int dot = font.width(".");
        int room = AlmanacBook.PAGE_WIDTH - 1 - font.width(value) - 2 * space - 2 * dot;
        Component shown = label;
        if (font.width(label) > room) {
            String cut = font.plainSubstrByWidth(label.getString(), room - font.width("…"));
            shown = Component.literal(cut + "…").withStyle(label.getStyle());
        }
        int dots = Math.max(2, (AlmanacBook.PAGE_WIDTH - 1 - font.width(shown) - font.width(value) - 2 * space) / dot);
        return Component.empty().append(shown)
                .append(Component.literal(" " + ".".repeat(dots) + " ").withStyle(ChatFormatting.GRAY))
                .append(value);
    }
}
