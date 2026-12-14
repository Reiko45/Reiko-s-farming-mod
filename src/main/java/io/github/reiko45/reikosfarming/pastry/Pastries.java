package io.github.reiko45.reikosfarming.pastry;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Sweet breads and pastries from the Bakery Oven.
 *
 * <ul>
 *   <li>Dough folded with butter, twice over, makes Puff Pastry (in the crafting grid). Baked, it puffs into Croissants (brushed
 *       with egg), Chocolate Croissants (rolled round a bar of chocolate), Fruit Danishes (a spoonful of jam or jelly) and Cheese
 *       Danishes (sweetened cheese).</li>
 *   <li>Dough spread with butter, cinnamon and sugar and rolled up bakes into Cinnamon Rolls.</li>
 *   <li>Batter with two ripe bananas and sugar bakes into Banana Bread. Bananas grow on HarvestCraft 2's trees, so it's only
 *       in the creative tab with HarvestCraft Trees.</li>
 *   <li>Batter, honey and eggs bake into a Honey Cake: set it down and eat it a slice at a time, like a cake, but each slice is
 *       more filling.</li>
 * </ul>
 *
 * <p>With HarvestCraft's Food Extended, the oven bakes its Croissant, Cheese Danish and Cinnamon Roll instead of this mod's.
 */
public final class Pastries {
    /** Dough folded around butter and rolled out, over and over: what croissants and danishes are made from. */
    public static final DeferredItem<Item> PUFF_PASTRY = ModRegistries.ITEMS.registerSimpleItem("puff_pastry");
    /** A flaky, buttery crescent. HarvestCraft's Food Extended bakes its own Croissant instead. */
    public static final DeferredItem<Item> CROISSANT = food("croissant", 5, 0.6F);
    /** A flaky croissant rolled round a bar of chocolate. */
    public static final DeferredItem<Item> CHOCOLATE_CROISSANT = food("chocolate_croissant", 7, 0.6F);
    /** A pastry square with a spoonful of jam or jelly baked in its middle. */
    public static final DeferredItem<Item> FRUIT_DANISH = food("fruit_danish", 7, 0.6F);
    /** A pastry square with sweet cheese baked in its middle. HarvestCraft's Food Extended bakes its own instead. */
    public static final DeferredItem<Item> CHEESE_DANISH = food("cheese_danish", 7, 0.7F);
    /** A spiral of soft dough, butter, cinnamon and sugar. HarvestCraft's Food Extended bakes its own instead. */
    public static final DeferredItem<Item> CINNAMON_ROLL = food("cinnamon_roll", 6, 0.6F);
    /** A moist, sweet loaf of ripe bananas. */
    public static final DeferredItem<Item> BANANA_BREAD = food("banana_bread", 7, 0.7F);

    /** A layered cake of honey sponge and cream, glazed with honey. Eaten a slice at a time, like a cake. */
    public static final DeferredBlock<HoneyCakeBlock> HONEY_CAKE = ModRegistries.BLOCKS.register("honey_cake",
            () -> new HoneyCakeBlock(BlockBehaviour.Properties.of()
                    .forceSolidOn()
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> HONEY_CAKE_ITEM = ModRegistries.ITEMS.register("honey_cake",
            () -> new BlockItem(HONEY_CAKE.get(), new Item.Properties().stacksTo(1)));

    /** The pastries and sweet breads, in the creative tab after the sourdough. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(PUFF_PASTRY, CROISSANT, CHOCOLATE_CROISSANT, FRUIT_DANISH,
            CHEESE_DANISH, CINNAMON_ROLL, BANANA_BREAD, HONEY_CAKE_ITEM);

    // --- Tags

    /** What a Fruit Danish is filled with: any jam from the Canning Stove, or a jelly ({@code c:jellies}). */
    public static final TagKey<Item> DANISH_FILLINGS = ItemTags.create(ReikosFarming.id("danish_fillings"));
    /** Bananas, as HarvestCraft 2's recipes take them: {@code c:crops/banana}. */
    public static final TagKey<Item> BANANAS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "crops/banana"));

    private Pastries() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Banana Bread stays out of the creative tab without HarvestCraft Trees, the only bananas there are. */
    public static boolean hiddenFromTab(Item item) {
        return item == BANANA_BREAD.get() && !HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void bootstrap() {
    }
}
