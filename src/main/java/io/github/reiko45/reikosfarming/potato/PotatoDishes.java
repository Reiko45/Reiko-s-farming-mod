package io.github.reiko45.reikosfarming.potato;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Potato dishes, and the potato that makes each best.
 *
 * <p>Every potato dish takes any potato, but each variety is the best for some ({@code reikosfarming:potato_dishes/<variety>}):
 * made with only that variety's potatoes, the dish comes out silver (a quarter more food), or stays better if it was already. Russets
 * are the best for baked potatoes, fries and mash; red potatoes for potato salad, soups, stews and boils; purple potatoes for roast
 * potatoes and chips. HarvestCraft 2's potato dishes are in the tags too, so they come out silver the same way. ({@code
 * potatoDishBonus} turns it off.)
 *
 * <p>A baked potato baked from a russet, red or purple potato keeps the variety (the {@code reikosfarming:potato_variety}
 * component), so a dish made from baked potatoes, like mash or a loaded baked potato, knows what it was made from.
 *
 * <p>Where dishes are made: the crafting grid ({@link #crafted}, from {@code CraftingMenuMixin}), the Fryer and the Griddle, the
 * Stone Hearth Oven and the Bakery Oven all call {@link #cooked}. A furnace, smoker or campfire bakes a russet into a silver baked
 * potato by its own recipe.
 */
public final class PotatoDishes {
    /** What counts as a potato in a dish: raw potatoes ({@code c:crops/potato}) and baked ones. */
    public static final TagKey<Item> DISH_POTATOES = ItemTags.create(ReikosFarming.id("dish_potatoes"));

    /** Two baked potatoes mashed with butter and milk. Best with russets. */
    public static final DeferredItem<Item> MASHED_POTATOES = bowlFood("mashed_potatoes", 9, 0.7F);
    /** Potatoes dressed with egg and oil. Best with red potatoes, which keep their shape. */
    public static final DeferredItem<Item> POTATO_SALAD = bowlFood("potato_salad", 8, 0.7F);
    /** Potatoes roasted crisp in oil with herbs. Best with purple potatoes. */
    public static final DeferredItem<Item> ROAST_POTATOES = ModRegistries.ITEMS.registerSimpleItem("roast_potatoes",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.7F).build()));
    /** Thin slices fried crisp and salted, quick to eat. Best with purple potatoes, which make them violet. */
    public static final DeferredItem<Item> POTATO_CHIPS = ModRegistries.ITEMS.registerSimpleItem("potato_chips",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).fast().build()));

    /** The dishes, for the creative tab. */
    public static final List<DeferredItem<? extends Item>> DISHES = List.of(MASHED_POTATOES, POTATO_SALAD, ROAST_POTATOES, POTATO_CHIPS);

    private PotatoDishes() {
    }

    /** Called from {@link Potatoes#register}, so the dishes above are registered in time. */
    public static void bootstrap() {
    }

    private static DeferredItem<Item> bowlFood(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.registerSimpleItem(name, new Item.Properties().stacksTo(1)
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).usingConvertsTo(Items.BOWL).build()));
    }

    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.POTATO_DISH_BONUS.get() : Config.POTATO_DISH_BONUS.getDefault();
    }

    /** The variety {@code dish} is best made with, or null if it isn't a potato dish (or no variety is best for it). */
    @Nullable
    public static PotatoVariety bestFor(ItemStack dish) {
        for (PotatoVariety variety : PotatoVariety.values()) {
            if (dish.is(variety.dishes())) {
                return variety;
            }
        }
        return null;
    }

    /**
     * {@code result}, made from {@code ingredients}: silver (or as good as it was, if better) when it's a potato dish and every potato
     * that went into it, raw or baked, was of the variety best for it.
     */
    public static ItemStack cooked(ItemStack result, Iterable<ItemStack> ingredients) {
        if (result.isEmpty() || !enabled()) {
            return result;
        }
        PotatoVariety best = bestFor(result);
        if (best == null || !madeOnlyWith(best, ingredients)) {
            return result;
        }
        return atLeast(result, Quality.SILVER);
    }

    /** {@code result}, crafted in the crafting grid from {@code input}: see {@link #cooked}. */
    public static ItemStack crafted(ItemStack result, CraftingInput input) {
        return cooked(result, input.items());
    }

    /** Whether there's a potato among {@code ingredients}, and every one of them is a {@code variety} potato. */
    public static boolean madeOnlyWith(PotatoVariety variety, Iterable<ItemStack> ingredients) {
        boolean any = false;
        for (ItemStack stack : ingredients) {
            if (stack.isEmpty() || !stack.is(DISH_POTATOES)) {
                continue;
            }
            if (PotatoVariety.of(stack) != variety) {
                return false;
            }
            any = true;
        }
        return any;
    }

    /** {@code stack} with at least {@code quality}, if it's food. */
    private static ItemStack atLeast(ItemStack stack, Quality quality) {
        Quality now = CropQuality.get(stack);
        if (now != null && now.ordinal() >= quality.ordinal()) {
            return stack;
        }
        FoodProperties food = stack.getItem().components().get(DataComponents.FOOD);
        if (food == null || food.nutrition() <= 0) {
            return stack;
        }
        return CropQuality.withQuality(stack, quality);
    }

    /**
     * A baked potato baked from {@code variety}: it keeps the variety, and a russet's is silver. What the furnace, smoker, campfire
     * and Stone Hearth Oven recipes for the varieties give.
     */
    public static ItemStack bakedPotato(PotatoVariety variety) {
        ItemStack baked = new ItemStack(Items.BAKED_POTATO);
        baked.set(Potatoes.VARIETY.get(), variety);
        return variety == PotatoVariety.RUSSET ? CropQuality.withQuality(baked, Quality.SILVER) : baked;
    }
}
