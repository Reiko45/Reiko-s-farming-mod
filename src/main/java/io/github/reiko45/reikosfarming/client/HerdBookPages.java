package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.genetics.AnimalTrait;
import io.github.reiko45.reikosfarming.genetics.Genes;
import io.github.reiko45.reikosfarming.herd.Herd;
import io.github.reiko45.reikosfarming.herd.HerdEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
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
 * Builds the Herd Book's pages from what the server sent, and opens them on its green-bound pages ({@link HerdBookScreen}).
 * Client only.
 *
 * <p>Pages: a title page with the herd's totals and its best animals, a page looking over an animal that isn't in the book
 * (when it was opened on one), a clickable list of the herd, a page for each animal (its number and name, breed, generation,
 * birthday, its parents and young, linked to their pages, its genes as stars, and all it has given), and how breeding works.
 */
public final class HerdBookPages {
    private static final String KEY = "herd_book.reikosfarming.";

    private HerdBookPages() {
    }

    /** Opens the book: {@code herd} as the server sent it, on day {@code today}, at {@code focus}'s page or the page looking over {@code lookedOver}. */
    public static void open(Herd herd, long today, @Nullable UUID focus, @Nullable HerdEntry lookedOver, boolean genetics) {
        Book book = build(herd, today, focus, lookedOver, genetics);
        Minecraft minecraft = Minecraft.getInstance();
        HerdBookScreen screen = new HerdBookScreen(new BookViewScreen.BookAccess(book.pages));
        minecraft.setScreen(screen);
        if (book.openAt > 0) {
            screen.setPage(book.openAt);
        }
    }

    /** The pages, and which one (from 0) to open at. */
    public record Book(List<Component> pages, int openAt) {
    }

    public static Book build(Herd herd, long today, @Nullable UUID focus, @Nullable HerdEntry lookedOver, boolean genetics) {
        Font font = Minecraft.getInstance().font;
        List<HerdEntry> entries = new ArrayList<>(herd.entries());
        entries.sort(Comparator.comparingInt(entry -> entry.number));
        Map<UUID, HerdEntry> byAnimal = new HashMap<>();
        entries.forEach(entry -> byAnimal.put(entry.animal, entry));

        // Count the pages first, to know the page numbers the links go to (a link fits the line just as the same text does).
        Map<UUID, Integer> none = Map.of();
        int titlePages = AlmanacBook.paginate(font, titleLines(font, entries, today, genetics, 1, 1), false).size();
        int lookPages = lookedOver == null ? 0 : AlmanacBook.paginate(font, animalLines(font, lookedOver, byAnimal, entries, none), false).size();
        int indexPages = entries.isEmpty() ? 0 : AlmanacBook.paginate(font, indexLines(font, entries, none), false).size();
        int indexStart = 1 + titlePages + lookPages; // book page numbers count from 1
        Map<UUID, Integer> starts = new HashMap<>();
        int page = indexStart + indexPages;
        for (HerdEntry entry : entries) {
            starts.put(entry.animal, page);
            page += AlmanacBook.paginate(font, animalLines(font, entry, byAnimal, entries, none), false).size();
        }
        int howStart = page;

        List<Component> pages = new ArrayList<>(AlmanacBook.paginate(font,
                titleLines(font, entries, today, genetics, entries.isEmpty() ? 0 : indexStart, howStart), false));
        int openAt = 0;
        if (lookedOver != null) {
            openAt = pages.size();
            pages.addAll(AlmanacBook.paginate(font, animalLines(font, lookedOver, byAnimal, entries, starts), false));
        }
        if (!entries.isEmpty()) {
            pages.addAll(AlmanacBook.paginate(font, indexLines(font, entries, starts), false));
        }
        for (HerdEntry entry : entries) {
            if (entry.animal.equals(focus)) {
                openAt = pages.size();
            }
            pages.addAll(AlmanacBook.paginate(font, animalLines(font, entry, byAnimal, entries, starts), false));
        }
        pages.addAll(AlmanacBook.paginate(font, howParagraphs(), true));
        return new Book(pages, openAt);
    }

    // ---- the title page

    private static List<Component> titleLines(Font font, List<HerdEntry> entries, long today, boolean genetics, int indexStart,
            int howStart) {
        List<Component> lines = new ArrayList<>();
        Component name = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getName() : Component.literal("?");
        lines.add(Component.translatable(KEY + "title").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        lines.add(Component.translatable(KEY + "kept_by", name).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable(KEY + "today", day(today)));
        lines.add(Component.literal(" ")); // a blank line: an empty one would count as no lines when paginating
        if (entries.isEmpty()) {
            lines.add(Component.translatable(KEY + "empty").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            long inHerd = entries.stream().filter(HerdEntry::inHerd).count();
            long born = entries.stream().filter(entry -> entry.bornDay >= 0).count();
            lines.add(leader(font, Component.translatable(KEY + "total.herd"), number(inHerd)));
            lines.add(leader(font, Component.translatable(KEY + "total.born"), number(born)));
            lines.add(leader(font, Component.translatable(KEY + "total.gone"), number(entries.size() - inHerd)));
            HerdEntry producer = best(entries, Comparator.comparingInt(HerdEntry::totalOutput));
            if (producer != null && producer.totalOutput() > 0) {
                lines.add(best(font, Component.translatable(KEY + "best.producer"), producer));
            }
            HerdEntry genes = best(entries, Comparator.comparingInt(entry -> entry.genes.total()));
            if (genetics && genes != null && genes.genes.total() > 0) {
                lines.add(best(font, Component.translatable(KEY + "best.genes"), genes));
            }
            int generation = entries.stream().filter(HerdEntry::inHerd).mapToInt(entry -> entry.generation).max().orElse(1);
            lines.add(leader(font, Component.translatable(KEY + "best.generation"), number(generation)));
        }
        if (!genetics) {
            lines.add(Component.translatable(KEY + "genetics_off").withStyle(ChatFormatting.DARK_RED));
        }
        lines.add(Component.literal(" "));
        if (indexStart > 0) {
            lines.add(link(Component.literal("▸ ").append(Component.translatable(KEY + "contents.herd")), indexStart));
        }
        if (howStart > 0) {
            lines.add(link(Component.literal("▸ ").append(Component.translatable(KEY + "contents.how")), howStart));
        }
        return lines;
    }

    /** The animal still in the herd that's best by {@code order}, or null if there's none. */
    @Nullable
    private static HerdEntry best(List<HerdEntry> entries, Comparator<HerdEntry> order) {
        return entries.stream().filter(HerdEntry::inHerd).max(order.thenComparing(entry -> -entry.number)).orElse(null);
    }

    // ---- the list of the herd

    /**
     * "#12 Daisy ....... Cow" (the kind of animal only: its breed is on its page), each linking to the animal's page; animals
     * no longer in the herd greyed out.
     */
    private static List<Component> indexLines(Font font, List<HerdEntry> entries, Map<UUID, Integer> starts) {
        List<Component> lines = new ArrayList<>();
        lines.add(heading("contents.herd"));
        for (HerdEntry entry : entries) {
            MutableComponent line = Component.empty().append(leader(font, label(entry), kindName(entry)));
            Style style = Style.EMPTY.withColor(entry.inHerd() ? ChatFormatting.DARK_BLUE : ChatFormatting.GRAY);
            Integer start = starts.get(entry.animal);
            if (start != null) {
                style = style.withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(start)));
            }
            lines.add(line.withStyle(style));
        }
        return lines;
    }

    // ---- an animal's page

    /**
     * {@code entry}'s page: its number and name, breed and age, generation and birthday, parents and young (linking to their
     * pages, at {@code starts}), genes and what it has given.
     */
    private static List<Component> animalLines(Font font, HerdEntry entry, Map<UUID, HerdEntry> byAnimal, List<HerdEntry> entries,
            Map<UUID, Integer> starts) {
        List<Component> lines = new ArrayList<>();
        boolean lookedOver = entry.number <= 0;
        lines.add(label(entry).copy().withStyle(entry.inHerd() ? ChatFormatting.DARK_GREEN : ChatFormatting.GRAY, ChatFormatting.BOLD));
        MutableComponent kind = typeName(entry).copy();
        if (entry.young) {
            kind = Component.translatable(KEY + "young_one", kind);
        }
        lines.add(kind.withStyle(ChatFormatting.DARK_GRAY));
        if (lookedOver) {
            lines.add(Component.translatable(KEY + "not_in_book").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        lines.add(entry.bornDay >= 0
                ? Component.translatable(KEY + "generation_born", entry.generation, day(entry.bornDay))
                : Component.translatable(KEY + "generation_found", entry.generation));
        lines.add(parents(entry, byAnimal, starts));
        if (!lookedOver) {
            lines.add(young(entry, entries, starts));
        }
        lines.add(Component.literal(" "));
        for (AnimalTrait trait : AnimalTrait.values()) {
            lines.add(stars(entry.genes, trait));
        }
        if (!entry.output.isEmpty()) {
            lines.add(Component.literal(" "));
            lines.add(Component.translatable(KEY + "gave").withStyle(ChatFormatting.DARK_GRAY));
            List<Map.Entry<ResourceLocation, Integer>> given = new ArrayList<>(entry.output.entrySet());
            given.sort(Map.Entry.<ResourceLocation, Integer>comparingByValue().reversed().thenComparing(item -> item.getKey().toString()));
            for (Map.Entry<ResourceLocation, Integer> item : given) {
                lines.add(leader(font, itemName(item.getKey()), number(item.getValue())));
            }
        }
        if (entry.status != HerdEntry.Status.IN_HERD) {
            lines.add(Component.literal(" "));
            lines.add(Component.translatable(KEY + "status." + entry.status.key(), day(entry.statusDay)).withStyle(ChatFormatting.DARK_RED));
        }
        return lines;
    }

    /** "Parents: #7 × #3", each a link to its page; a parent that isn't in the book is "untagged". */
    private static Component parents(HerdEntry entry, Map<UUID, HerdEntry> byAnimal, Map<UUID, Integer> starts) {
        if (entry.parentA == null && entry.parentB == null) {
            return Component.translatable(KEY + "parents.unknown");
        }
        MutableComponent both = Component.empty().append(parent(entry.parentA, byAnimal, starts));
        if (entry.parentB != null && !entry.parentB.equals(entry.parentA)) {
            both.append(" × ").append(parent(entry.parentB, byAnimal, starts));
        }
        return Component.translatable(KEY + "parents", both);
    }

    private static Component parent(@Nullable UUID parent, Map<UUID, HerdEntry> byAnimal, Map<UUID, Integer> starts) {
        HerdEntry entry = parent == null ? null : byAnimal.get(parent);
        if (entry == null) {
            return Component.translatable(KEY + "untagged").withStyle(ChatFormatting.GRAY);
        }
        return pageLink(entry, starts);
    }

    /** "Young: #15, #18" (as links), or "Young: none". */
    private static Component young(HerdEntry entry, List<HerdEntry> entries, Map<UUID, Integer> starts) {
        MutableComponent list = Component.empty();
        int count = 0;
        for (HerdEntry other : entries) {
            if (other.isChildOf(entry.animal)) {
                if (count > 0) {
                    list.append(", ");
                }
                list.append(pageLink(other, starts));
                count++;
            }
        }
        if (count == 0) {
            return Component.translatable(KEY + "young.none");
        }
        return Component.translatable(KEY + "young", list);
    }

    /** "#7", linking to its page if it has one. */
    private static Component pageLink(HerdEntry entry, Map<UUID, Integer> starts) {
        MutableComponent number = Component.literal("#" + entry.number);
        Integer start = starts.get(entry.animal);
        Style style = Style.EMPTY.withColor(ChatFormatting.DARK_BLUE);
        if (start != null) {
            style = style.withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(start)));
        }
        return number.withStyle(style);
    }

    /** "★★★☆☆ Yield": the trait's stars (gold, then grey) and its name. */
    public static Component stars(Genes genes, AnimalTrait trait) {
        int stars = genes.stars(trait);
        return Component.empty()
                .append(Component.literal("★".repeat(stars)).withStyle(ChatFormatting.GOLD))
                .append(Component.literal("☆".repeat(Genes.MAX - stars)).withStyle(ChatFormatting.GRAY))
                .append(" ")
                .append(Component.translatable(trait.translationKey()));
    }

    // ---- how it works

    private static List<Component> howParagraphs() {
        List<Component> paragraphs = new ArrayList<>();
        paragraphs.add(heading("how"));
        paragraphs.add(Component.translatable(KEY + "how.1"));
        paragraphs.add(Component.translatable(KEY + "how.2"));
        for (AnimalTrait trait : AnimalTrait.values()) {
            paragraphs.add(Component.empty().append(Component.translatable(trait.translationKey()).withStyle(ChatFormatting.BOLD))
                    .append(": ").append(Component.translatable(trait.descriptionKey())));
        }
        paragraphs.add(Component.translatable(KEY + "how.3"));
        paragraphs.add(Component.translatable(KEY + "how.4"));
        return paragraphs;
    }

    // ---- bits

    /** "#12 Daisy", "#12" for an animal with no name, or just its name (or kind) for one that isn't in the book. */
    private static Component label(HerdEntry entry) {
        if (entry.number <= 0) {
            return entry.name.isEmpty() ? typeName(entry) : Component.literal(entry.name);
        }
        return Component.literal(entry.name.isEmpty() ? "#" + entry.number : "#" + entry.number + " " + entry.name);
    }

    /** "Holstein Cow", or the animal's kind ("Cow") if it's of no particular breed. */
    private static Component typeName(HerdEntry entry) {
        if (!entry.breed.isEmpty()) {
            return Component.translatable(entry.breed);
        }
        return kindName(entry);
    }

    /** The kind of animal: "Cow". */
    private static Component kindName(HerdEntry entry) {
        return EntityType.byString(entry.type.toString()).map(EntityType::getDescription)
                .orElse(Component.literal(entry.type.toString()));
    }

    private static Component itemName(ResourceLocation id) {
        return BuiltInRegistries.ITEM.getOptional(id).map(item -> new ItemStack(item).getHoverName())
                .orElse(Component.literal(id.toString()));
    }

    private static Component heading(String key) {
        return Component.translatable(KEY + key).withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD);
    }

    private static Component link(MutableComponent text, int page) {
        return text.withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_BLUE)
                .withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(page))));
    }

    /** A day as players count them, from 1. */
    private static String day(long day) {
        return number(day + 1);
    }

    private static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    private static Component leader(Font font, Component label, String value) {
        return leader(font, label, Component.literal(value));
    }

    /** "Best genes ...... #2 Clover", or just "#2" where the name won't fit beside the label. */
    private static Component best(Font font, Component label, HerdEntry entry) {
        Component value = label(entry);
        int room = AlmanacBook.PAGE_WIDTH - 1 - font.width(value) - 2 * font.width(" ") - 2 * font.width(".");
        return leader(font, label, font.width(label) <= room ? value : Component.literal("#" + entry.number));
    }

    /** "Milk Bucket ...... 42": {@code label}, dots, then {@code value}, filling the line. A label too long for it is cut short. */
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
