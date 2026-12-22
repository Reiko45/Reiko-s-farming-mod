package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.checklist.AnimalChecklist;
import io.github.reiko45.reikosfarming.checklist.ClientAnimalChecklist;
import io.github.reiko45.reikosfarming.checklist.Habitat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

/**
 * The Farmer's Almanac's Animal Checklist pages: how it works and how far this player has got, the kinds of country, then the
 * animals of each, ticked off where found. Pointing at an animal says where it lives. Client only.
 */
final class AnimalChecklistPages {
    private static final String KEY = "almanac.reikosfarming.animals";
    /** How many biomes are named when pointing at an animal; the rest are only counted. */
    private static final int BIOMES_NAMED = 8;

    private AnimalChecklistPages() {
    }

    /** The title page's line about the checklist, linking to its first page. */
    static Component link(int start) {
        return Component.translatable(KEY + ".link", ClientAnimalChecklist.checklist().found(ClientAnimalChecklist.found()),
                ClientAnimalChecklist.checklist().size()).withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_BLUE).withClickEvent(toPage(start)));
    }

    /** The checklist's pages, the first of which is the book's page {@code start}. None if the checklist is off. */
    static List<Component> pages(Font font, int start) {
        AnimalChecklist.Checklist checklist = ClientAnimalChecklist.checklist();
        if (!ClientAnimalChecklist.enabled() || checklist.size() == 0) {
            return List.of();
        }
        Set<ResourceLocation> found = ClientAnimalChecklist.found();
        List<Component> pages = new ArrayList<>(AlmanacBook.paginate(font, List.of(
                Component.translatable(KEY).withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD),
                Component.translatable(KEY + ".1"),
                Component.translatable(KEY + ".2"),
                checklist.complete(found)
                        ? Component.translatable(KEY + ".complete", checklist.size()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        : Component.translatable(KEY + ".found", checklist.found(found), checklist.size())
                                .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD)), true));

        int contentsPage = start + pages.size();
        List<Map.Entry<Habitat, List<AnimalChecklist.Entry>>> sections = List.copyOf(checklist.sections().entrySet());
        // The links don't change how the text fits, so the contents' pages are counted before it's known where they lead.
        int page = contentsPage + AlmanacBook.paginate(font, contents(sections, found, null), false).size();
        List<Component> sectionPages = new ArrayList<>();
        List<Integer> starts = new ArrayList<>();
        for (Map.Entry<Habitat, List<AnimalChecklist.Entry>> section : sections) {
            starts.add(page + sectionPages.size());
            sectionPages.addAll(AlmanacBook.paginate(font, section(section.getKey(), section.getValue(), found, contentsPage), false));
        }
        pages.addAll(AlmanacBook.paginate(font, contents(sections, found, starts), false));
        pages.addAll(sectionPages);
        return pages;
    }

    /**
     * The kinds of country with how many of their animals are found, each linking to its first page if known. There are as many
     * as fit on a page, so they have no heading.
     */
    private static List<Component> contents(List<Map.Entry<Habitat, List<AnimalChecklist.Entry>>> sections, Set<ResourceLocation> found,
            @Nullable List<Integer> starts) {
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < sections.size(); i++) {
            List<AnimalChecklist.Entry> animals = sections.get(i).getValue();
            int count = AnimalChecklist.Checklist.count(animals, found);
            Style style = Style.EMPTY.withColor(ChatFormatting.DARK_BLUE);
            if (starts != null) {
                style = style.withClickEvent(toPage(starts.get(i)));
            }
            lines.add(Component.literal(count == animals.size() ? "✔ " : "• ")
                    .append(Component.translatable(KEY + ".section", sections.get(i).getKey().title(), count, animals.size())).withStyle(style));
        }
        return lines;
    }

    /** One kind of country: its name, linking back to the contents, then its animals by name. */
    private static List<Component> section(Habitat habitat, List<AnimalChecklist.Entry> animals, Set<ResourceLocation> found, int contentsPage) {
        int count = AnimalChecklist.Checklist.count(animals, found);
        List<Component> lines = new ArrayList<>();
        MutableComponent header = Component.translatable(KEY + ".section", habitat.title(), count, animals.size());
        if (count == animals.size()) {
            header.append(Component.literal(" ✔").withStyle(ChatFormatting.GOLD));
        }
        lines.add(header.withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_GREEN).withBold(true).withClickEvent(toPage(contentsPage))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable(KEY + ".back")))));
        animals.stream().sorted(Comparator.comparing((AnimalChecklist.Entry animal) -> animal.type().getDescription().getString(),
                String.CASE_INSENSITIVE_ORDER)).forEach(animal -> {
                    boolean has = found.contains(animal.key());
                    lines.add(Component.literal(has ? "✔ " : "○ ").append(animal.type().getDescription()).withStyle(Style.EMPTY
                            .withColor(has ? ChatFormatting.DARK_BLUE : ChatFormatting.GRAY)
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, whereabouts(animal, has)))));
                });
        return lines;
    }

    /** What pointing at an animal shows: its name, whether it's found, and where it lives. */
    private static Component whereabouts(AnimalChecklist.Entry animal, boolean has) {
        MutableComponent text = animal.type().getDescription().copy().withStyle(ChatFormatting.WHITE);
        text.append("\n").append(has ? Component.translatable(KEY + ".is_found").withStyle(ChatFormatting.GREEN)
                : Component.translatable(KEY + ".not_found").withStyle(ChatFormatting.GRAY));
        ResourceLocation key = animal.key();
        String hint = "animal_checklist.reikosfarming.hint." + key.getNamespace() + "." + key.getPath();
        if (Language.getInstance().has(hint)) {
            return text.append("\n").append(Component.translatable(hint).withStyle(ChatFormatting.YELLOW));
        }
        if (animal.biomes().isEmpty()) {
            return text.append("\n").append(Component.translatable(KEY + ".not_wild").withStyle(ChatFormatting.YELLOW));
        }
        MutableComponent biomes = Component.empty();
        // The biomes of its own section first.
        List<Holder<Biome>> homes = animal.biomes().stream()
                .sorted(Comparator.comparing((Holder<Biome> biome) -> Habitat.of(biome) != animal.habitat())).toList();
        int named = homes.size() <= BIOMES_NAMED + 1 ? homes.size() : BIOMES_NAMED;
        for (int i = 0; i < named; i++) {
            if (i > 0) {
                biomes.append(", ");
            }
            biomes.append(Component.translatable(homes.get(i).unwrapKey().orElseThrow().location().toLanguageKey("biome")));
        }
        Component where = named == homes.size() ? Component.translatable(KEY + ".lives_in", biomes)
                : Component.translatable(KEY + ".lives_in_more", biomes, homes.size() - named);
        return text.append("\n").append(where.copy().withStyle(ChatFormatting.YELLOW));
    }

    private static ClickEvent toPage(int page) {
        return new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(page));
    }
}
