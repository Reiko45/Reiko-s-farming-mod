package io.github.reiko45.reikosfarming.breadstyle;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Breads of every style, baked in the Bakery Oven.
 *
 * <ul>
 *   <li>From the grain flours (see {@link io.github.reiko45.reikosfarming.grain.Grains}): Rye Bread (rye flour worked into wheat
 *       dough), dark, dense Pumpernickel (rye flour, levain and sweetening, baked long and slow), Oat Loaves (oat flour, dough and
 *       honey), Oatcakes (oat flour and butter), Spelt Loaves and Barley Flatbread.</li>
 *   <li>From wheat dough: Baguettes (dusted with flour), Ciabatta (flour and oil in a slack dough), Brioche (eggs, butter and
 *       sugar), Focaccia (oil and herbs), Naan (yogurt) and Pita (oil); from flour and oil, Flatbread. With HarvestCraft's Food
 *       Extended, the oven's naan and brioche are its own Naan and Brioche Bun.</li>
 * </ul>
 *
 * <p>The loaves are in {@code c:bread} for HarvestCraft's sandwiches and toast, and every bread is in {@code c:foods/bread}, so
 * kvass ferments from it.
 */
public final class BreadStyles {
    // --- Grain breads

    /** A close-crumbed, tangy loaf of rye and wheat. */
    public static final DeferredItem<Item> RYE_BREAD = food("rye_bread", 6, 0.7F);
    /** Black, dense and a little sweet: rye baked long and slow with levain. Filling. */
    public static final DeferredItem<Item> PUMPERNICKEL = food("pumpernickel", 7, 0.9F);
    /** A soft, honeyed loaf with oats on its crust. */
    public static final DeferredItem<Item> OAT_LOAF = food("oat_loaf", 6, 0.7F);
    /** A crisp, flat round of oats and butter. */
    public static final DeferredItem<Item> OATCAKE = food("oatcake", 3, 0.5F);
    /** A nutty, golden loaf of the old wheat. */
    public static final DeferredItem<Item> SPELT_LOAF = food("spelt_loaf", 6, 0.7F);
    /** A thin, chewy round of barley, baked quickly. */
    public static final DeferredItem<Item> BARLEY_FLATBREAD = food("barley_flatbread", 3, 0.5F);

    // --- Bread styles

    /** A long, thin loaf with a crackling crust. */
    public static final DeferredItem<Item> BAGUETTE = food("baguette", 5, 0.6F);
    /** A flat, floury slipper of a loaf, full of holes. */
    public static final DeferredItem<Item> CIABATTA = food("ciabatta", 5, 0.7F);
    /** A golden, buttery loaf rich with eggs. HarvestCraft's Food Extended bakes its own Brioche Bun instead. */
    public static final DeferredItem<Item> BRIOCHE = food("brioche", 6, 0.8F);
    /** A dimpled slab soaked in oil and strewn with herbs. */
    public static final DeferredItem<Item> FOCACCIA = food("focaccia", 7, 0.7F);
    /** Unleavened flour and oil, baked flat and quick. */
    public static final DeferredItem<Item> FLATBREAD = food("flatbread", 3, 0.5F);
    /** A soft, blistered teardrop of yogurt dough. HarvestCraft's Food Extended bakes its own Naan instead. */
    public static final DeferredItem<Item> NAAN = food("naan", 4, 0.6F);
    /** A round that puffs into a pocket in a hot oven. */
    public static final DeferredItem<Item> PITA = food("pita", 4, 0.5F);

    /** The grain breads, then the bread styles: right after the sourdough goods. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RYE_BREAD, PUMPERNICKEL, OAT_LOAF, OATCAKE, SPELT_LOAF,
            BARLEY_FLATBREAD, BAGUETTE, CIABATTA, BRIOCHE, FOCACCIA, FLATBREAD, NAAN, PITA);
    /** The loaves, in {@code c:bread} for HarvestCraft's sandwiches and toast. */
    public static final List<DeferredItem<Item>> LOAVES = List.of(RYE_BREAD, PUMPERNICKEL, OAT_LOAF, SPELT_LOAF, BAGUETTE, CIABATTA, BRIOCHE);

    // --- Tags

    /** What sweetens an Oat Loaf: a honey bottle, or any honey ({@code c:honey}: the meadow honeys, HarvestCraft's). */
    public static final TagKey<Item> BAKING_HONEYS = ItemTags.create(ReikosFarming.id("baking_honeys"));
    /** What's strewn on a Focaccia: rosemary, thyme or basil, this mod's or another's ({@code c:herbs/<herb>}). */
    public static final TagKey<Item> FOCACCIA_HERBS = ItemTags.create(ReikosFarming.id("focaccia_herbs"));

    private BreadStyles() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void bootstrap() {
    }
}
