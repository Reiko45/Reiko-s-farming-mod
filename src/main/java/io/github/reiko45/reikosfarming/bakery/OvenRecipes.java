package io.github.reiko45.reikosfarming.bakery;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Everything a Bakery Oven can bake, and how to tell what the things in it make.
 *
 * <p>The oven bakes its own {@link BakingRecipe}s, and also every crafting recipe that takes HarvestCraft's bakeware
 * ({@code c:tool_bakeware}): its pies, cakes, breads, muffins, pizzas and roasts, made from the same ingredients minus the
 * bakeware, which the oven stands in for. Its own recipes come first. Recipes are gathered once per recipe reload.
 */
public final class OvenRecipes {
    /** The longest a bake can take, in ticks. The oven's screen syncs times as shorts. */
    public static final int MAX_TIME = 32000;

    /** One thing the oven can bake: from what, into what, and in how long. */
    public record Bake(ResourceLocation id, List<Ingredient> ingredients, ItemStack result, int time, boolean bakeware) {
    }

    /** A bake that what's in the oven makes, how many of each slot one batch takes, and how many batches it holds. */
    public record Match(Bake bake, int[] uses, int batches) {
    }

    /** What was gathered from one side's recipes: the server's, or the client's for the oven's screen. */
    private static final class Gathered {
        private WeakReference<RecipeManager> manager = new WeakReference<>(null);
        private List<Bake> own = List.of();
        private List<Bake> bakeware = List.of();
    }

    private static final Gathered SERVER = new Gathered();
    private static final Gathered CLIENT = new Gathered();

    private OvenRecipes() {
    }

    /** Everything the oven bakes, its own recipes first, then HarvestCraft's bakeware recipes if the config allows them. */
    public static List<Bake> all(Level level) {
        Gathered gathered = gather(level);
        List<Bake> own;
        List<Bake> bakeware;
        synchronized (gathered) {
            own = gathered.own;
            bakeware = gathered.bakeware;
        }
        if (!Config.OVEN_BAKEWARE_RECIPES.get() || bakeware.isEmpty()) {
            return own;
        }
        List<Bake> all = new ArrayList<>(own.size() + bakeware.size());
        all.addAll(own);
        all.addAll(bakeware);
        return all;
    }

    private static Gathered gather(Level level) {
        Gathered gathered = level.isClientSide() ? CLIENT : SERVER;
        RecipeManager manager = level.getRecipeManager();
        synchronized (gathered) {
            if (gathered.manager.get() == manager) {
                return gathered;
            }
            List<Bake> ownBakes = new ArrayList<>();
            for (RecipeHolder<BakingRecipe> holder : manager.getAllRecipesFor(Bakery.BAKING_TYPE.get())) {
                BakingRecipe recipe = holder.value();
                ownBakes.add(new Bake(holder.id(), List.copyOf(recipe.ingredients()), recipe.result(), recipe.time(), false));
            }
            List<Bake> bakewareBakes = new ArrayList<>();
            for (RecipeHolder<CraftingRecipe> holder : manager.getAllRecipesFor(RecipeType.CRAFTING)) {
                CraftingRecipe recipe = holder.value();
                if (recipe.isSpecial()) {
                    continue;
                }
                List<Ingredient> ingredients = new ArrayList<>();
                int tools = 0;
                for (Ingredient ingredient : recipe.getIngredients()) {
                    if (ingredient.isEmpty()) {
                        continue;
                    }
                    if (isBakeware(ingredient)) {
                        tools++;
                    } else {
                        ingredients.add(ingredient);
                    }
                }
                ItemStack result = recipe.getResultItem(level.registryAccess());
                if (tools == 1 && !ingredients.isEmpty() && ingredients.size() <= BakeryOvenBlockEntity.INGREDIENT_SLOTS && !result.isEmpty()) {
                    bakewareBakes.add(new Bake(holder.id(), List.copyOf(ingredients), result.copy(), 0, true));
                }
            }
            gathered.own = List.copyOf(ownBakes);
            gathered.bakeware = List.copyOf(bakewareBakes);
            gathered.manager = new WeakReference<>(manager);
            return gathered;
        }
    }

    /** Forgets the gathered recipes, so they are gathered again. */
    public static void forget() {
        for (Gathered gathered : List.of(SERVER, CLIENT)) {
            synchronized (gathered) {
                gathered.manager = new WeakReference<>(null);
            }
        }
    }

    private static boolean isBakeware(Ingredient ingredient) {
        return Arrays.stream(ingredient.getItems()).anyMatch(stack -> stack.is(ModTags.Items.TOOL_BAKEWARE));
    }

    /** How long {@code bake} takes, in ticks: its recipe's time, or {@code ovenBakeTime} for a bakeware recipe. */
    public static int time(Bake bake) {
        return Math.clamp(bake.bakeware() ? Config.OVEN_BAKE_TIME.get() : bake.time(), 1, MAX_TIME);
    }

    /** Whether {@code stack} goes into something the oven bakes. */
    public static boolean isIngredient(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (Bake bake : all(level)) {
            for (Ingredient ingredient : bake.ingredients()) {
                if (ingredient.test(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The first bake that what's in {@code slots} makes, with as many batches as they hold, up to {@code maxBatches}. */
    public static Optional<Match> find(Level level, List<ItemStack> slots, int maxBatches) {
        if (slots.stream().allMatch(ItemStack::isEmpty)) {
            return Optional.empty();
        }
        for (Bake bake : all(level)) {
            int[] uses = new int[slots.size()];
            int batches = batches(bake.ingredients(), slots, maxBatches, uses);
            if (batches > 0) {
                return Optional.of(new Match(bake, uses, batches));
            }
        }
        return Optional.empty();
    }

    /**
     * How many batches of a recipe taking {@code ingredients} the {@code slots} hold, up to {@code maxBatches}: 0 if they don't
     * make it. Every ingredient takes one item from a slot it matches (two ingredients can share a slot), and every slot that
     * isn't empty must be used. Of the ways to share the ingredients out, the one making the most batches wins, and how many
     * items it takes from each slot per batch goes in {@code usesOut}, if given.
     */
    public static int batches(List<Ingredient> ingredients, List<ItemStack> slots, int maxBatches, @Nullable int[] usesOut) {
        int filled = 0;
        for (ItemStack stack : slots) {
            if (!stack.isEmpty()) {
                filled++;
            }
        }
        if (filled == 0 || filled > ingredients.size() || maxBatches <= 0) {
            return 0;
        }
        // Which slots each ingredient could come from.
        int[][] options = new int[ingredients.size()][];
        for (int i = 0; i < ingredients.size(); i++) {
            List<Integer> matching = new ArrayList<>();
            for (int slot = 0; slot < slots.size(); slot++) {
                ItemStack stack = slots.get(slot);
                if (!stack.isEmpty() && ingredients.get(i).test(stack)) {
                    matching.add(slot);
                }
            }
            if (matching.isEmpty()) {
                return 0;
            }
            options[i] = matching.stream().mapToInt(Integer::intValue).toArray();
        }
        Search search = new Search(options, slots, filled, maxBatches);
        search.assign(0, new int[slots.size()], 0);
        if (search.best > 0 && usesOut != null) {
            System.arraycopy(search.bestUses, 0, usesOut, 0, Math.min(usesOut.length, search.bestUses.length));
        }
        return search.best;
    }

    /** A search over the ways to share ingredients out between slots, for the one that makes the most batches. */
    private static final class Search {
        private final int[][] options;
        private final List<ItemStack> slots;
        private final int filled;
        private final int maxBatches;
        private int best;
        private int[] bestUses;

        Search(int[][] options, List<ItemStack> slots, int filled, int maxBatches) {
            this.options = options;
            this.slots = slots;
            this.filled = filled;
            this.maxBatches = maxBatches;
            this.bestUses = new int[slots.size()];
        }

        void assign(int ingredient, int[] uses, int used) {
            if (best >= maxBatches) {
                return;
            }
            // Every filled slot still unused needs an ingredient of its own.
            if (filled - used > options.length - ingredient) {
                return;
            }
            if (ingredient == options.length) {
                int batches = maxBatches;
                for (int slot = 0; slot < uses.length; slot++) {
                    if (uses[slot] > 0) {
                        batches = Math.min(batches, slots.get(slot).getCount() / uses[slot]);
                    }
                }
                if (batches > best) {
                    best = batches;
                    bestUses = uses.clone();
                }
                return;
            }
            for (int slot : options[ingredient]) {
                boolean first = uses[slot] == 0;
                uses[slot]++;
                assign(ingredient + 1, uses, used + (first ? 1 : 0));
                uses[slot]--;
            }
        }
    }

    /** What one batch of {@code bake} gives back besides the result: the empty buckets and bottles its ingredients leave. */
    public static List<ItemStack> leftovers(Match match, List<ItemStack> slots) {
        List<ItemStack> left = new ArrayList<>();
        for (int slot = 0; slot < match.uses().length; slot++) {
            if (match.uses()[slot] > 0 && slots.get(slot).hasCraftingRemainingItem()) {
                ItemStack remainder = slots.get(slot).getCraftingRemainingItem();
                if (!remainder.isEmpty()) {
                    left.add(remainder.copyWithCount(remainder.getCount() * match.uses()[slot]));
                }
            }
        }
        return left.isEmpty() ? Collections.emptyList() : left;
    }
}
