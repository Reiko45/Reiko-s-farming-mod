package io.github.reiko45.reikosfarming.canning;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Canning: a cast-iron Canning Stove with a water-bath canner on top, the Glass Jars it fills, and what it puts up.
 *
 * <ul>
 *   <li>Fruit and sugar make jam: Berry Jam from berries, Fruit Jam from apples, melon and any other fruit, and Pumpkin
 *       Butter from pumpkins. HarvestCraft 2 has no jams, so these are always this mod's.</li>
 *   <li>Juice and sugar make jelly: HarvestCraft 2's own jellies (from its juices, which the Wine Press presses from fruit)
 *       when it's installed, and this mod's Grape Jelly and Green Grape Jelly from the Wine Press's grape juice when its Food
 *       Extended isn't.</li>
 *   <li>Vegetables and mushrooms are canned as they are: Canned Vegetables and Canned Mushrooms.</li>
 * </ul>
 *
 * <p>Every jar takes an empty Glass Jar, and the jar comes back when the jam, jelly or vegetables are eaten (or crafted into
 * something, like a Jam Sandwich).
 */
public final class Canning {
    // --- The stove

    public static final DeferredBlock<CanningStoveBlock> CANNING_STOVE = ModRegistries.BLOCKS.register("canning_stove",
            () -> new CanningStoveBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(CanningStoveBlock.LIT) ? 10 : 0)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CANNING_STOVE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CANNING_STOVE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CanningStoveBlockEntity>> CANNING_STOVE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("canning_stove",
                    () -> BlockEntityType.Builder.of(CanningStoveBlockEntity::new, CANNING_STOVE.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<CanningStoveMenu>> CANNING_STOVE_MENU =
            ModRegistries.MENU_TYPES.register("canning_stove", () -> IMenuTypeExtension.create(CanningStoveMenu::new));

    public static final DeferredHolder<RecipeType<?>, RecipeType<CanningRecipe>> CANNING_TYPE =
            ModRegistries.RECIPE_TYPES.register("canning", () -> RecipeType.simple(ReikosFarming.id("canning")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CanningRecipe>> CANNING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("canning", CanningRecipe.Serializer::new);

    // --- The jars, and what goes in them

    /** An empty jar with an iron lid. The stove fills one for every jar it puts up, and it comes back when they're eaten. */
    public static final DeferredItem<Item> GLASS_JAR = ModRegistries.ITEMS.registerSimpleItem("glass_jar");

    /** Sweet berries, glow berries or any of HarvestCraft's berries, boiled with sugar. */
    public static final DeferredItem<Item> BERRY_JAM = preserve("berry_jam", 5, 0.4F);
    /** Apples, melon or any other fruit, boiled with sugar. */
    public static final DeferredItem<Item> FRUIT_JAM = preserve("fruit_jam", 5, 0.4F);
    /** Pumpkin cooked down with sugar into a smooth, spiced spread. */
    public static final DeferredItem<Item> PUMPKIN_BUTTER = preserve("pumpkin_butter", 5, 0.4F);
    /** Grape juice set with sugar. In {@code c:jellies/grapejelly}; HarvestCraft 2 Food Extended makes its own instead. */
    public static final DeferredItem<Item> GRAPE_JELLY = preserve("grape_jelly", 4, 0.3F);
    /** Green grape juice set with sugar. HarvestCraft 2 Food Extended makes its own instead. */
    public static final DeferredItem<Item> GREEN_GRAPE_JELLY = preserve("green_grape_jelly", 4, 0.3F);
    /** Carrots, potatoes, beetroot or any other vegetable, packed in water and sealed. */
    public static final DeferredItem<Item> CANNED_VEGETABLES = preserve("canned_vegetables", 7, 0.7F);
    /** Mushrooms packed in water and sealed. */
    public static final DeferredItem<Item> CANNED_MUSHROOMS = preserve("canned_mushrooms", 6, 0.6F);
    /** Bread spread thick with jam (the jar comes back). */
    public static final DeferredItem<Item> JAM_SANDWICH = ModRegistries.ITEMS.register("jam_sandwich", () -> new Item(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.7F).build())));

    /** Jams: always this mod's, as HarvestCraft has none. */
    public static final List<DeferredItem<Item>> JAMS = List.of(BERRY_JAM, FRUIT_JAM, PUMPKIN_BUTTER);
    /** This mod's jellies, made only when HarvestCraft 2 Food Extended (which has its own) isn't installed. */
    public static final List<DeferredItem<Item>> JELLIES = List.of(GRAPE_JELLY, GREEN_GRAPE_JELLY);
    /** Canned goods. */
    public static final List<DeferredItem<Item>> CANNED = List.of(CANNED_VEGETABLES, CANNED_MUSHROOMS);

    /** The stove, in the creative tab after the Bakery Oven. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CANNING_STOVE_ITEM);
    /** The jar and what goes in it, at the end of the tab with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(GLASS_JAR, BERRY_JAM, FRUIT_JAM, PUMPKIN_BUTTER, GRAPE_JELLY,
            GREEN_GRAPE_JELLY, CANNED_VEGETABLES, CANNED_MUSHROOMS, JAM_SANDWICH);

    // --- Tags

    /** What sweetens jam and jelly: sugar, honey, and anything in {@code c:sugar} (Maple Sugar, Molasses, HarvestCraft's). */
    public static final TagKey<Item> SWEETENERS = ItemTags.create(ReikosFarming.id("canning_sweeteners"));
    /** Berries for Berry Jam: sweet berries, glow berries and anything in {@code c:berries}. */
    public static final TagKey<Item> JAM_BERRIES = ItemTags.create(ReikosFarming.id("jam_berries"));
    /** Fruit for Fruit Jam: apples, melon slices and anything in {@code c:fruits} (berries make Berry Jam instead). */
    public static final TagKey<Item> JAM_FRUITS = ItemTags.create(ReikosFarming.id("jam_fruits"));
    /** Vegetables a Canning Stove cans: carrots, potatoes, beetroot and anything in {@code c:vegetables}. */
    public static final TagKey<Item> CANNING_VEGETABLES = ItemTags.create(ReikosFarming.id("canning_vegetables"));
    /** Mushrooms it cans: brown and red mushrooms, and anything in {@code c:mushrooms}. */
    public static final TagKey<Item> CANNING_MUSHROOMS = ItemTags.create(ReikosFarming.id("canning_mushrooms"));
    /** This mod's jams. */
    public static final TagKey<Item> JAMS_TAG = ItemTags.create(ReikosFarming.id("jams"));
    /** Everything a Canning Stove puts up: the jams, the canned goods, and every jelly in {@code c:jellies}. */
    public static final TagKey<Item> PRESERVES = ItemTags.create(ReikosFarming.id("preserves"));
    /** HarvestCraft 2's tag of every jelly, which its toast and sandwiches are made from (each by its own tag under it). */
    public static final TagKey<Item> C_JELLIES = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "jellies"));

    private Canning() {
    }

    /** A jar of something to eat: stacks to 16 like honey, and gives the jar back when it's eaten or crafted with. */
    private static DeferredItem<Item> preserve(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties()
                .stacksTo(16)
                .craftRemainder(GLASS_JAR.get())
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).usingConvertsTo(GLASS_JAR.get()).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Canning::registerCapabilities);
    }

    /**
     * Hoppers put fruit and sugar in from above, jars and fuel from the sides, and take the jars out from below; pipes and tanks
     * fill its water bath.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CANNING_STOVE_BLOCK_ENTITY.get(), CanningStoveBlockEntity::getItemHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CANNING_STOVE_BLOCK_ENTITY.get(), (stove, side) -> stove.getFluidHandler());
    }
}
