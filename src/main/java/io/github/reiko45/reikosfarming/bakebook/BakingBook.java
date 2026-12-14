package io.github.reiko45.reikosfarming.bakebook;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.brewbook.IngredientNames;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HearthBakingRecipe;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The baking chapter of the Farmer's Almanac: every bread, pastry, pie and pizza, toast and what goes on it, the spreads, and the
 * doughs they start from, in sections, each with how it's made.
 *
 * <p>Like the brewing chapter, nothing here is written out by hand: what's in it and how each is made come from the recipes
 * loaded in the world. A bake is in the book if it's this mod's and in one of the sections' tags
 * ({@code reikosfarming:baking_book/<section>}, which take in {@code c:bread}, {@code c:foods/bread}, {@code c:foods/pie} and the
 * like), or if this mod's Bakery Oven, Stone Hearth Oven or Toaster Rack makes it (whatever mod it's from: HarvestCraft's
 * croissant, vanilla bread). So a new bread, pie or pizza, from this mod, a data pack or another mod, finds its place by itself:
 * by its tags if it has them, otherwise among the other bakes.
 *
 * <p>The ways come from the Bakery Oven (with HarvestCraft's bakeware recipes, when it bakes them), the Stone Hearth Oven, the
 * Toaster Rack, the crafting grid, and any other kind of recipe, named by the block or item its recipe shows (a furnace, a
 * griddle). Works on either side, like the brewing chapter (see {@link IngredientNames}).
 */
public final class BakingBook {
    private static final String KEY = "almanac.reikosfarming.baking.";
    /** The catch-all section, for bakes in none of the others, and what its tag adds (stale bread and what's made of it). */
    public static final String OTHER = "other";

    /** The sections, in the order they're in the book. */
    public static final List<String> SECTIONS = List.of("loaves", "breads", "holiday", "pastries", "cakes", "cookies", "fried", "pies",
            "pizzas", "toast", "spreads", "doughs", OTHER);
    /**
     * The order a bake is sorted into the sections, the first whose tag it's in: toast and the pastries before the breads, as toast
     * and banana bread are bread too, cakes and cookies before the pastries (the Honey Cake is both), and loaves before the other
     * breads. A bake in none of them that an oven or the Toaster Rack makes goes in {@link #OTHER} too.
     */
    private static final List<String> SORTING = List.of("holiday", "fried", "toast", "spreads", "cakes", "cookies", "pastries", "pies",
            "pizzas", "doughs", "loaves", "breads", OTHER);

    /** A section of the chapter: its bakes, each with the ways it's made. */
    public record Section(String key, List<Bake> bakes) {
        public Component title() {
            return Component.translatable(KEY + "section." + key);
        }

        public Component intro() {
            return Component.translatable(KEY + "section." + key + ".intro");
        }
    }

    /** A bake and the ways it's made, one sentence each. */
    public record Bake(Item item, List<Component> ways) {
        public Component name() {
            return new ItemStack(item).getHoverName();
        }
    }

    private BakingBook() {
    }

    /** The tag of the section {@code key}: {@code reikosfarming:baking_book/<key>}. */
    public static TagKey<Item> tag(String key) {
        return ItemTags.create(ReikosFarming.id("baking_book/" + key));
    }

    /** The section {@code stack} goes in by its tags, or null if it's in none of them. */
    @Nullable
    public static String sectionOf(ItemStack stack) {
        for (String key : SORTING) {
            if (stack.is(tag(key))) {
                return key;
            }
        }
        return null;
    }

    /** The chapter's sections, those with anything in them, for the recipes loaded in {@code level}. */
    public static List<Section> sections(Level level) {
        Ways ways = new Ways(level);
        Map<String, List<Bake>> bySection = new HashMap<>();
        for (Item item : ways.bakes()) {
            ItemStack stack = new ItemStack(item);
            String key = sectionOf(stack);
            if (key == null) {
                if (!ways.baked.contains(item)) {
                    continue;
                }
                key = OTHER;
            }
            List<Component> how = ways.of(item);
            if (!how.isEmpty()) {
                bySection.computeIfAbsent(key, k -> new ArrayList<>()).add(new Bake(item, how));
            }
        }
        List<Section> sections = new ArrayList<>();
        for (String key : SECTIONS) {
            List<Bake> bakes = bySection.get(key);
            if (bakes != null) {
                bakes.sort(Comparator.comparing((Bake bake) -> bake.name().getString()).thenComparing(bake -> bake.item().toString()));
                sections.add(new Section(key, List.copyOf(bakes)));
            }
        }
        return sections;
    }

    /** How many bakes the chapter lists. */
    public static int count(List<Section> sections) {
        return sections.stream().mapToInt(section -> section.bakes().size()).sum();
    }

    /** Works out what's in the chapter, and the ways each is made, from the recipes in one world. */
    private static final class Ways {
        private final Level level;
        private final IngredientNames names = new IngredientNames();
        /** Every recipe that makes something, by what it makes, in order of recipe id. */
        private final Map<Item, List<RecipeHolder<?>>> made = new HashMap<>();
        /** What the Bakery Oven bakes, by what it makes. */
        private final Map<Item, List<OvenRecipes.Bake>> oven = new HashMap<>();
        /** The crafting recipes the oven bakes without their bakeware: told about as the oven's. */
        private final Set<String> ovenCrafting = new HashSet<>();
        /** What this mod's ovens and Toaster Rack make, whatever mod it's from: in the book even in no section's tag. */
        private final Set<Item> baked = new LinkedHashSet<>();
        /** What this mod's own recipes make, of any kind. */
        private final Set<Item> ours = new LinkedHashSet<>();

        Ways(Level level) {
            this.level = level;
            List<RecipeHolder<?>> holders = new ArrayList<>(level.getRecipeManager().getRecipes());
            holders.sort(Comparator.comparing(holder -> holder.id().toString()));
            for (RecipeHolder<?> holder : holders) {
                ItemStack result = result(holder.value());
                if (result.isEmpty()) {
                    continue;
                }
                made.computeIfAbsent(result.getItem(), item -> new ArrayList<>()).add(holder);
                if (holder.id().getNamespace().equals(ReikosFarming.MOD_ID)) {
                    ours.add(result.getItem());
                    RecipeType<?> type = holder.value().getType();
                    if (type == Hearth.HEARTH_BAKING_TYPE.get() || type == Toasting.TOASTING_TYPE.get()) {
                        baked.add(result.getItem());
                    }
                }
            }
            for (OvenRecipes.Bake bake : OvenRecipes.all(level)) {
                oven.computeIfAbsent(bake.result().getItem(), item -> new ArrayList<>()).add(bake);
                if (bake.bakeware()) {
                    ovenCrafting.add(bake.id().toString());
                } else {
                    baked.add(bake.result().getItem());
                }
            }
        }

        private ItemStack result(Recipe<?> recipe) {
            try {
                return recipe.getResultItem(level.registryAccess());
            } catch (RuntimeException e) {
                return ItemStack.EMPTY; // a special recipe with nothing to show
            }
        }

        /** Everything that might be in the book: this mod's bakes in a section's tag, and everything its ovens and rack make. */
        List<Item> bakes() {
            Set<Item> bakes = new LinkedHashSet<>();
            for (DeferredItem<? extends Item> entry : ModRegistries.creativeTabItems()) {
                if (sectionOf(new ItemStack(entry.get())) != null) {
                    bakes.add(entry.get());
                }
            }
            for (Item item : ours) {
                if (sectionOf(new ItemStack(item)) != null) {
                    bakes.add(item);
                }
            }
            bakes.addAll(baked);
            bakes.remove(Items.AIR);
            return new ArrayList<>(bakes);
        }

        List<Component> of(Item item) {
            List<Component> ways = new ArrayList<>();
            for (OvenRecipes.Bake bake : oven.getOrDefault(item, List.of())) {
                ways.add(makes("oven", bake.result().getCount(), names.countedList(bake.ingredients())));
            }
            for (RecipeHolder<?> holder : made.getOrDefault(item, List.of())) {
                Recipe<?> recipe = holder.value();
                RecipeType<?> type = recipe.getType();
                int count = result(recipe).getCount();
                if (type == RecipeType.CRAFTING) {
                    if (!recipe.isSpecial() && !ovenCrafting.contains(holder.id().toString())) {
                        ways.add(makes("craft", count, names.countedList(recipe.getIngredients())));
                    }
                } else if (recipe instanceof HearthBakingRecipe hearth) {
                    ways.add(makes("hearth", count, names.name(hearth.ingredient()), hearth.heat().displayName()));
                } else if (type == Toasting.TOASTING_TYPE.get()) {
                    ways.add(makes("toaster_rack", count, names.list(recipe.getIngredients())));
                } else if (type != Bakery.BAKING_TYPE.get()) {
                    other(recipe, count, ways);
                }
            }
            if (item == Sourdough.LEVAIN.get()) {
                ways.add(Component.translatable(KEY + "levain", names.name(Sourdough.STARTER_ITEM.get())));
            }
            if (item == BreadBoxes.STALE_BREAD.get() && Config.BREAD_STALE_DAYS.get() > 0) {
                // Made by time, not by a recipe.
                ways.add(Component.translatable(KEY + "stale", Config.BREAD_STALE_DAYS.get()));
            }
            if (item == Sandwiches.SANDWICH.get()) {
                ways.add(Component.translatable(KEY + "sandwich", names.name(Sandwiches.SANDWICH_BOARD_ITEM.get())));
            }
            if (!ways.isEmpty()) {
                // A holiday bread says when it bakes.
                io.github.reiko45.reikosfarming.holiday.Holiday.of(new ItemStack(item)).ifPresent(holiday ->
                        ways.add(Component.translatable(KEY + "holiday", holiday.displayName(), holiday.seasonText(), holiday.decorationsText())));
            }
            if (!ways.isEmpty() && new ItemStack(item).is(Proofing.PROOFABLE)) {
                ways.add(Component.translatable(KEY + "proofing", names.name(Proofing.PROOFING_BASKET_ITEM.get())));
            }
            return IngredientNames.dedupe(ways);
        }

        /**
         * Any other kind of recipe, from this mod or another: made in the block or item its recipe shows (a furnace, a smoker, a
         * griddle), or just from its ingredients when it shows a crafting table.
         */
        private void other(Recipe<?> recipe, int count, List<Component> ways) {
            List<Ingredient> ingredients = recipe.getIngredients();
            if (ingredients.stream().allMatch(Ingredient::isEmpty)) {
                return;
            }
            ItemStack station = recipe.getToastSymbol();
            if (station.isEmpty() || station.is(Items.CRAFTING_TABLE)) {
                ways.add(makes("other", count, names.countedList(ingredients)));
            } else {
                ways.add(makes("station", count, names.countedList(ingredients), names.name(station.getItem())));
            }
        }

        /** The sentence {@code baking.<key>}, or {@code baking.<key>.makes} with the count last when it makes more than one. */
        private static Component makes(String key, int count, Object... args) {
            if (count <= 1) {
                return Component.translatable(KEY + key, args);
            }
            Object[] withCount = new Object[args.length + 1];
            System.arraycopy(args, 0, withCount, 0, args.length);
            withCount[args.length] = count;
            return Component.translatable(KEY + key + ".makes", withCount);
        }
    }
}
