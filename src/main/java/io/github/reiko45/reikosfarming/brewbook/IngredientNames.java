package io.github.reiko45.reikosfarming.brewbook;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DifferenceIngredient;

/**
 * Names recipe ingredients for the Almanac's recipe chapters (brewing and baking), in blue like the book's other item names.
 *
 * <p>Recipes reach the client without their tags, so an ingredient that's several items is named by a tag that holds just those
 * items and has a name of its own ({@code tag.item.<namespace>.<path>} in the language file), or by the one name its items share,
 * or by its items one by one when there are only two or three ("A or B"), or else by its first item, "or the like". When several
 * named tags hold the same items, a common ({@code c:}) tag's name wins, since those name what a thing is, then this mod's
 * (many of which say what a thing does, like "Sourdough Starter Food"), then other mods', and between equals the shortest name.
 */
public final class IngredientNames {
    private static final String KEY = "almanac.reikosfarming.brewing.";

    private final Map<Set<Item>, Component> tagNames = new HashMap<>();
    private final Map<Set<Item>, Named> tagBest = new HashMap<>();

    /** A tag's name, with what decides between tags that hold the same items. */
    private record Named(int rank, String name, String id) {
    }

    /** Looks up the named tags as they are now: make one for each time a chapter is written. */
    public IngredientNames() {
        Language language = Language.getInstance();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> {
            TagKey<Item> tag = pair.getFirst();
            String key = Tags.getTagTranslationKey(tag);
            if (!language.has(key) || pair.getSecond().size() < 2) {
                return;
            }
            Set<Item> items = new HashSet<>();
            pair.getSecond().forEach(holder -> items.add(holder.value()));
            String name = language.getOrDefault(key);
            Named named = new Named(rank(tag), name, tag.location().toString());
            Named best = best(named, tagBest.get(items));
            if (best == named) {
                tagNames.put(items, Component.translatable(key));
                tagBest.put(items, named);
            }
        });
    }

    /** Of two tags' names, the one to use: the higher ranked, then the shorter name, then the first id, so it never hangs on order. */
    private static Named best(Named a, @Nullable Named b) {
        if (b == null || a.rank() != b.rank()) {
            return b == null || a.rank() > b.rank() ? a : b;
        }
        if (a.name().length() != b.name().length()) {
            return a.name().length() < b.name().length() ? a : b;
        }
        return a.id().compareTo(b.id()) <= 0 ? a : b;
    }

    /** How strongly a tag's name names its items: common tags first, then this mod's, then the rest. */
    private static int rank(TagKey<Item> tag) {
        String namespace = tag.location().getNamespace();
        return namespace.equals("c") ? 2 : namespace.equals("reikosfarming") ? 1 : 0;
    }

    /**
     * What an ingredient is called: its item if it's one, a named tag holding just its items, the one name its items share,
     * or its first item "or the like".
     */
    public Component name(Ingredient ingredient) {
        if (ingredient.getCustomIngredient() instanceof DifferenceIngredient difference) {
            // "Butter, but not Garlic Butter" reads as Butter in a recipe.
            return name(difference.base());
        }
        ItemStack[] stacks = ingredient.getItems();
        List<Item> items = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (!items.contains(stack.getItem())) {
                items.add(stack.getItem());
            }
        }
        if (items.isEmpty()) {
            return Component.literal("?");
        }
        if (items.size() == 1) {
            return stacks[0].getHoverName().copy().withStyle(ChatFormatting.DARK_BLUE);
        }
        Component tagName = tagNames.get(new HashSet<>(items));
        if (tagName != null) {
            return tagName.copy().withStyle(ChatFormatting.DARK_BLUE);
        }
        Set<String> names = new HashSet<>();
        items.forEach(item -> names.add(new ItemStack(item).getHoverName().getString()));
        if (names.size() == 1) {
            return name(items.get(0));
        }
        if (items.size() <= 3) {
            List<Component> each = new ArrayList<>();
            items.forEach(item -> each.add(name(item)));
            return join(each, KEY + "or");
        }
        return Component.translatable(KEY + "or_like", name(items.get(0)));
    }

    /** An item's name, in blue. */
    public Component name(Item item) {
        return new ItemStack(item).getHoverName().copy().withStyle(ChatFormatting.DARK_BLUE);
    }

    /** {@code ingredients} (the empty ones left out, each kind once) as "A, B and C". */
    public Component list(List<Ingredient> ingredients) {
        Map<String, Component> names = new LinkedHashMap<>();
        for (Ingredient ingredient : ingredients) {
            if (!ingredient.isEmpty()) {
                Component name = name(ingredient);
                names.putIfAbsent(name.getString(), name);
            }
        }
        return join(new ArrayList<>(names.values()));
    }

    /**
     * {@code ingredients} (the empty ones left out) as "2 A, B and C": each kind once, with how many of it when that's more
     * than one.
     */
    public Component countedList(List<Ingredient> ingredients) {
        Map<String, Component> names = new LinkedHashMap<>();
        Map<String, Integer> counts = new HashMap<>();
        for (Ingredient ingredient : ingredients) {
            if (!ingredient.isEmpty()) {
                Component name = name(ingredient);
                names.putIfAbsent(name.getString(), name);
                counts.merge(name.getString(), 1, Integer::sum);
            }
        }
        List<Component> parts = new ArrayList<>();
        names.forEach((text, name) -> {
            int count = counts.get(text);
            parts.add(count > 1 ? Component.literal(count + " ").append(name) : name);
        });
        return join(parts);
    }

    /** "A, B and C". */
    public static Component join(List<Component> names) {
        return join(names, KEY + "and");
    }

    /** "A, B and C", or with another last joining word. */
    private static Component join(List<Component> names, String lastKey) {
        MutableComponent joined = Component.empty();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                joined.append(i == names.size() - 1 ? Component.translatable(lastKey) : Component.literal(", "));
            }
            joined.append(names.get(i));
        }
        return joined;
    }

    /** {@code ways} with no sentence twice (as when a recipe is there both with and without HarvestCraft's pot). */
    public static List<Component> dedupe(List<Component> ways) {
        Set<String> seen = new HashSet<>();
        List<Component> kept = new ArrayList<>();
        for (Component way : ways) {
            if (seen.add(way.getString())) {
                kept.add(way);
            }
        }
        return kept;
    }
}
