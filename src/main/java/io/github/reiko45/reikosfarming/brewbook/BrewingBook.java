package io.github.reiko45.reikosfarming.brewbook;

import io.github.reiko45.reikosfarming.brewing.Brew;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.dairy.ChurningRecipe;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.cocktail.CocktailRecipe;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.distillery.DistillingRecipe;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentingRecipe;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.liqueur.InfusingRecipe;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.soy.TofuPressingRecipe;
import io.github.reiko45.reikosfarming.tavern.BarkeepTrades;
import io.github.reiko45.reikosfarming.vineyard.PressingRecipe;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The brewing chapter of the Farmer's Almanac: every drink this mod makes, in sections (beer, mead, wine, cider, sake, spirits,
 * fortified wines, liqueurs, cocktails, light ferments and soft drinks), each with how it's made.
 *
 * <p>Nothing here is written out by hand: the ways come from the recipes loaded in the world (crock, still, Infusion Jar, Bar
 * Counter, Wine Press, Tofu Press and crafting), what the Sap Boiler makes, what ages into what in a Spirit Cask, and the Ale Cask's brews, so the chapter always
 * matches the game, data packs and HarvestCraft 2 included. A drink that can't be made in this world (a cocktail whose citrus
 * isn't there, say) is left out.
 *
 * <p>Works on either side: the Almanac builds it on the client from the recipes the server sent. Those come without their tags,
 * so an ingredient that's several items is named by a tag that holds just those items and has a name of its own
 * ({@code tag.item.<namespace>.<path>} in the language file), or else by its first item, "or the like".
 */
public final class BrewingBook {
    private static final String KEY = "almanac.reikosfarming.brewing.";

    /** The sections, in the order they're in the book, and which drinks go in each: the first section whose tag a drink is in. */
    private static final List<SectionKind> KINDS = List.of(
            new SectionKind("beer", List.of(Drinks.BEERS)),
            new SectionKind("mead", List.of(Brewing.MEADS)),
            new SectionKind("wine", List.of(Fermentation.WINES)),
            new SectionKind("cider", List.of(Drinks.CIDERS)),
            new SectionKind("sake", List.of(SakeBrewing.SAKES)),
            new SectionKind("spirits", List.of(Distilling.SPIRITS)),
            new SectionKind("fortified", List.of(FortifiedWines.FORTIFIED_WINES, FortifiedWines.VERMOUTHS)),
            new SectionKind("liqueurs", List.of(Liqueurs.LIQUEURS)),
            new SectionKind("cocktails", List.of(Cocktails.COCKTAILS)),
            new SectionKind("light", List.of(KombuchaAndKvass.LOW_ALCOHOL_DRINKS)),
            new SectionKind("soft", List.of()));

    private record SectionKind(String key, List<TagKey<Item>> tags) {
        boolean holds(ItemStack stack) {
            return tags.isEmpty() || tags.stream().anyMatch(stack::is);
        }
    }

    /** A section of the chapter: its drinks, each with the ways it's made. */
    public record Section(String key, List<Drink> drinks) {
        public Component title() {
            return Component.translatable(KEY + "section." + key);
        }

        public Component intro() {
            return Component.translatable(KEY + "section." + key + ".intro");
        }
    }

    /** A drink and the ways it's made, one sentence each. */
    public record Drink(Item item, List<Component> ways) {
        public Component name() {
            return new ItemStack(item).getHoverName();
        }
    }

    private BrewingBook() {
    }

    /** The chapter's sections, those with any drinks in them, for the recipes loaded in {@code level}. */
    public static List<Section> sections(Level level) {
        Ways ways = new Ways(level);
        Set<Item> placed = new HashSet<>();
        List<Section> sections = new ArrayList<>();
        List<Item> drinks = drinks();
        for (SectionKind kind : KINDS) {
            List<Drink> listed = new ArrayList<>();
            for (Item item : drinks) {
                if (placed.contains(item) || !kind.holds(new ItemStack(item)) || !BarkeepTrades.canBeMade(level, item)) {
                    continue;
                }
                List<Component> how = ways.of(item);
                if (!how.isEmpty()) {
                    placed.add(item);
                    listed.add(new Drink(item, how));
                }
            }
            if (!listed.isEmpty()) {
                sections.add(new Section(kind.key(), listed));
            }
        }
        return sections;
    }

    /** How many drinks the chapter lists. */
    public static int count(List<Section> sections) {
        return sections.stream().mapToInt(section -> section.drinks().size()).sum();
    }

    /**
     * This mod's drinks, in the creative tab's order: everything there that's drunk, but not a glass poured from another drink
     * (the glasses are the drinks in them).
     */
    public static List<Item> drinks() {
        Set<Item> filled = new HashSet<>();
        Drinkware.FILLED.forEach(item -> filled.add(item.get()));
        List<Item> drinks = new ArrayList<>();
        for (DeferredItem<? extends Item> entry : ModRegistries.creativeTabItems()) {
            Item item = entry.get();
            ItemStack stack = new ItemStack(item);
            if (!filled.contains(item) && stack.getFoodProperties(null) != null && stack.getUseAnimation() == UseAnim.DRINK
                    && !drinks.contains(item)) {
                drinks.add(item);
            }
        }
        return drinks;
    }

    /** Works out the ways each drink is made from the recipes in one world. */
    private static final class Ways {
        private final Level level;
        private final Map<Set<Item>, Component> tagNames = new HashMap<>();

        Ways(Level level) {
            this.level = level;
            // Tags with a name of their own, by what's in them; this mod's names win over others' for the same items.
            Language language = Language.getInstance();
            BuiltInRegistries.ITEM.getTags().forEach(pair -> {
                TagKey<Item> tag = pair.getFirst();
                String key = Tags.getTagTranslationKey(tag);
                if (!language.has(key) || pair.getSecond().size() < 2) {
                    return;
                }
                Set<Item> items = new HashSet<>();
                pair.getSecond().forEach(holder -> items.add(holder.value()));
                boolean ours = tag.location().getNamespace().equals("reikosfarming");
                if (ours || !tagNames.containsKey(items)) {
                    tagNames.put(items, Component.translatable(key));
                }
            });
        }

        List<Component> of(Item item) {
            List<Component> ways = new ArrayList<>();
            aleCask(item, ways);
            for (FermentingRecipe recipe : recipes(Fermentation.FERMENTING_TYPE.get(), item, FermentingRecipe::result)) {
                ways.add(crock(recipe));
            }
            for (DistillingRecipe recipe : recipes(Distilling.DISTILLING_TYPE.get(), item, DistillingRecipe::result)) {
                ways.add(still(recipe));
            }
            for (InfusingRecipe recipe : recipes(Liqueurs.INFUSING_TYPE.get(), item, InfusingRecipe::result)) {
                ways.add(recipe.sweetener().isPresent()
                        ? Component.translatable(KEY + "jar.sweetened", name(recipe.spirit()), name(recipe.flavor()), name(recipe.sweetener().get()))
                        : Component.translatable(KEY + "jar", name(recipe.spirit()), name(recipe.flavor())));
            }
            for (CocktailRecipe recipe : recipes(Cocktails.COCKTAIL_TYPE.get(), item, CocktailRecipe::result)) {
                ways.add(Component.translatable(KEY + (recipe.ice() ? "bar.ice" : "bar"), list(recipe.ingredients()), recipe.result().getCount()));
            }
            spiritCask(item, ways);
            for (PressingRecipe recipe : recipes(Vineyard.PRESSING_TYPE.get(), item, PressingRecipe::result)) {
                ways.add(Component.translatable(KEY + "press", recipe.count(), name(recipe.ingredient())));
            }
            for (TofuPressingRecipe recipe : recipes(SoyFoods.TOFU_PRESSING_TYPE.get(), item, TofuPressingRecipe::result)) {
                ways.add(Component.translatable(KEY + "tofu_press", recipe.count(), name(recipe.ingredient())));
            }
            if (item == MapleTapping.syrup()) {
                ways.add(Component.translatable(KEY + "sap_boiler", name(MapleTapping.SAP_BUCKET.get())));
            }
            if (item == CulturedDairy.BUTTERMILK.get()) {
                // What's left in a Butter Churn when it churns something that leaves buttermilk (milk into butter).
                for (ChurningRecipe recipe : recipes(Dairy.CHURNING_TYPE.get(), item, recipe -> recipe.buttermilk() > 0
                        ? new ItemStack(CulturedDairy.BUTTERMILK.get()) : ItemStack.EMPTY)) {
                    ways.add(Component.translatable(KEY + "churn", name(recipe.ingredient()), recipe.result().getHoverName()));
                }
            }
            for (CraftingRecipe recipe : recipes(RecipeType.CRAFTING, item, recipe -> recipe.getResultItem(level.registryAccess()))) {
                if (!recipe.isSpecial()) {
                    ways.add(Component.translatable(KEY + "craft", list(recipe.getIngredients())));
                }
            }
            return dedupe(ways);
        }

        /** The Ale Cask: beers ferment there from their wort, mead and sake age there, and rice wine settles into sake. */
        private void aleCask(Item item, List<Component> ways) {
            for (Brew brew : Brew.values()) {
                if (brew.isBeer() && item == brew.young()) {
                    Component wort = name(brew.wort().bucket());
                    ways.add(brew.isLager()
                            ? Component.translatable(KEY + "ale_cask.lager", wort, name(Brewing.LAGER_YEAST.get()))
                            : Component.translatable(KEY + "ale_cask.ale", wort, name(Brewing.BREWERS_YEAST.get())));
                } else if (brew == Brew.SAKE && item == brew.young()) {
                    ways.add(Component.translatable(KEY + "ale_cask.settle", name(SakeBrewing.RICE_WINE.get())));
                } else if (item == brew.aged()) {
                    ways.add(Component.translatable(KEY + (brew.isLager() ? "ale_cask.aged_cold" : "ale_cask.aged"), name(brew.young())));
                }
            }
        }

        /** The Spirit Cask: what ages into {@code item} there (some only somewhere warm). */
        private void spiritCask(Item item, List<Component> ways) {
            Map<ResourceKey<Item>, Distilling.AgesInto> agesInto = BuiltInRegistries.ITEM.getDataMap(Distilling.AGES_INTO);
            List<Item> from = new ArrayList<>();
            agesInto.forEach((key, ages) -> {
                Item young = BuiltInRegistries.ITEM.get(key);
                if (ages.item() == item && young != item) {
                    from.add(young);
                }
            });
            from.sort(Comparator.comparing(young -> BuiltInRegistries.ITEM.getKey(young).toString()));
            for (Item young : from) {
                boolean warm = new ItemStack(young).is(CaskWoods.AGES_WARM);
                ways.add(Component.translatable(KEY + (warm ? "cask.warm" : "cask"), name(young)));
            }
        }

        private Component crock(FermentingRecipe recipe) {
            String water = recipe.brine() ? ".water" : "";
            Component ingredient = name(recipe.ingredient());
            if (recipe.seasoning().isEmpty()) {
                return Component.translatable(KEY + "crock" + water, ingredient);
            }
            return Component.translatable(KEY + (recipe.culture() ? "crock.culture" : "crock.seasoned") + water, ingredient,
                    name(recipe.seasoning().get()));
        }

        private Component still(DistillingRecipe recipe) {
            int bottles = recipe.result().getCount();
            String makes = bottles > 1 ? ".makes" : "";
            if (recipe.botanical().isPresent()) {
                return Component.translatable(KEY + "still.botanical" + makes, recipe.count(), name(recipe.ingredient()),
                        name(recipe.botanical().get()), bottles);
            }
            return Component.translatable(KEY + "still" + makes, recipe.count(), name(recipe.ingredient()), bottles);
        }

        /** The recipes of {@code type} that make {@code item}, by id so the book reads the same every time. */
        private <I extends net.minecraft.world.item.crafting.RecipeInput, R extends Recipe<I>> List<R> recipes(RecipeType<R> type, Item item,
                Function<R, ItemStack> result) {
            List<RecipeHolder<R>> holders = new ArrayList<>(level.getRecipeManager().getAllRecipesFor(type));
            holders.sort(Comparator.comparing(holder -> holder.id().toString()));
            List<R> made = new ArrayList<>();
            for (RecipeHolder<R> holder : holders) {
                if (result.apply(holder.value()).is(item)) {
                    made.add(holder.value());
                }
            }
            return made;
        }

        /** {@code ingredients} (the empty ones left out, each kind once) as "A, B and C". */
        private Component list(List<Ingredient> ingredients) {
            List<Component> names = new ArrayList<>();
            Set<String> seen = new LinkedHashSet<>();
            for (Ingredient ingredient : ingredients) {
                if (ingredient.isEmpty()) {
                    continue;
                }
                Component name = name(ingredient);
                if (seen.add(name.getString())) {
                    names.add(name);
                }
            }
            MutableComponent joined = Component.empty();
            for (int i = 0; i < names.size(); i++) {
                if (i > 0) {
                    joined.append(i == names.size() - 1 ? Component.translatable(KEY + "and") : Component.literal(", "));
                }
                joined.append(names.get(i));
            }
            return joined;
        }

        /**
         * What an ingredient is called: its item if it's one, a named tag holding just its items, the one name its items share,
         * or its first item "or the like".
         */
        Component name(Ingredient ingredient) {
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
            return Component.translatable(KEY + "or_like", name(items.get(0)));
        }

        private Component name(Item item) {
            return new ItemStack(item).getHoverName().copy().withStyle(ChatFormatting.DARK_BLUE);
        }

        /** {@code ways} with no sentence twice (as when a recipe is there both with and without HarvestCraft's pot). */
        private static List<Component> dedupe(List<Component> ways) {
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
}
