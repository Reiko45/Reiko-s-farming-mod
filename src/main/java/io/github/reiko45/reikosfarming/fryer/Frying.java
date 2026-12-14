package io.github.reiko45.reikosfarming.fryer;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Frying: the {@link FryerBlock Fryer}, a pot of oil over a fire, and what comes out of it.
 *
 * <ul>
 *   <li>Rings of sweet dough fry into Donuts (HarvestCraft's Plain Donut, with its Food Core), then take a glaze of sugar, chocolate
 *       (HarvestCraft's Chocolate Donut), a filling of jam or jelly, or sugar and sprinkles (HarvestCraft's Sprinkles Donut).</li>
 *   <li>Churro Dough, piped in ridged ropes, fries into Churros; Beignet Dough into New Orleans Beignets under a snow of sugar.</li>
 *   <li>Batter with apple fries into an Apple Fritter (HarvestCraft's, with its Food Extended), batter with corn into Corn
 *       Fritters.</li>
 *   <li>Potatoes fry into Fries (HarvestCraft's, with its Food Core).</li>
 * </ul>
 *
 * <p>The oil comes from the Oil Press (or any mod's {@code c:cookingoil}); each bottle fries eight things.
 */
public final class Frying {
    // --- The Fryer

    public static final DeferredBlock<FryerBlock> FRYER = ModRegistries.BLOCKS.register("fryer",
            () -> new FryerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> FRYER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FRYER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FryerBlockEntity>> FRYER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("fryer",
                    () -> BlockEntityType.Builder.of(FryerBlockEntity::new, FRYER.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<FryingRecipe>> FRYING_TYPE =
            ModRegistries.RECIPE_TYPES.register("frying", () -> RecipeType.simple(ReikosFarming.id("frying")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FryingRecipe>> FRYING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("frying",
                    () -> new SimpleCookingSerializer<>(FryingRecipe::new, FryingRecipe.DEFAULT_TIME));

    // --- Donuts

    /** A ring of soft, sweet egg dough, ready for the fryer. */
    public static final DeferredItem<Item> RAW_DONUT = ModRegistries.ITEMS.registerSimpleItem("raw_donut");
    /** A plain golden ring of fried dough. HarvestCraft's Food Core fries its Plain Donut instead. */
    public static final DeferredItem<Item> DONUT = food("donut", 4, 0.4F);
    /** A donut dipped in a thin, shiny sugar glaze. */
    public static final DeferredItem<Item> GLAZED_DONUT = food("glazed_donut", 6, 0.5F);
    /** A donut dipped in chocolate. HarvestCraft's Food Core makes its own Chocolate Donut. */
    public static final DeferredItem<Item> CHOCOLATE_DONUT = food("chocolate_donut", 7, 0.5F);
    /** A round donut piped full of jam or jelly and rolled in sugar. */
    public static final DeferredItem<Item> JELLY_DONUT = food("jelly_donut", 7, 0.6F);
    /** A donut with pink icing and a scatter of sprinkles. HarvestCraft's Food Core makes its own Sprinkles Donut. */
    public static final DeferredItem<Item> SPRINKLES_DONUT = food("sprinkles_donut", 7, 0.5F);

    // --- Churros and beignets

    /** A stiff dough of flour, water and butter, piped into ridged ropes for the fryer. */
    public static final DeferredItem<Item> CHURRO_DOUGH = ModRegistries.ITEMS.registerSimpleItem("churro_dough");
    /** Crisp, ridged sticks of fried dough rolled in cinnamon sugar. */
    public static final DeferredItem<Item> CHURROS = food("churros", 5, 0.5F);
    /** Squares of soft egg-and-milk dough, ready for the fryer. */
    public static final DeferredItem<Item> BEIGNET_DOUGH = ModRegistries.ITEMS.registerSimpleItem("beignet_dough");
    /** Puffy fried squares of dough buried in powdered sugar, the way they're served in New Orleans. */
    public static final DeferredItem<Item> BEIGNETS = food("beignets", 5, 0.5F);

    // --- Fritters and fries

    /** Batter with chopped apple stirred through, ready to be dropped in the fryer. */
    public static final DeferredItem<Item> APPLE_FRITTER_BATTER = ModRegistries.ITEMS.registerSimpleItem("apple_fritter_batter");
    /** A craggy fried cake of batter and apple under a sugar glaze. HarvestCraft's Food Extended makes its own. */
    public static final DeferredItem<Item> APPLE_FRITTER = food("apple_fritter", 6, 0.6F);
    /** Batter with sweet corn kernels stirred through. */
    public static final DeferredItem<Item> CORN_FRITTER_BATTER = ModRegistries.ITEMS.registerSimpleItem("corn_fritter_batter");
    /** Golden fried rounds of batter studded with corn. */
    public static final DeferredItem<Item> CORN_FRITTERS = food("corn_fritters", 6, 0.6F);
    /** Potatoes cut in sticks and fried golden. HarvestCraft's Food Core fries its own Fries instead. */
    public static final DeferredItem<Item> FRIES = food("fries", 5, 0.6F);

    /** The Fryer, in the creative tab right after the Griddle and the Bamboo Steamer. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(FRYER_ITEM);
    /** What it fries, raw and fried, in the creative tab after the breads from around the world. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RAW_DONUT, DONUT, GLAZED_DONUT, CHOCOLATE_DONUT, JELLY_DONUT,
            SPRINKLES_DONUT, CHURRO_DOUGH, CHURROS, BEIGNET_DOUGH, BEIGNETS, APPLE_FRITTER_BATTER, APPLE_FRITTER, CORN_FRITTER_BATTER,
            CORN_FRITTERS, FRIES);
    /** What comes out of the fryer, and what's made from it: fried goods, for bakery shelves and the Almanac. */
    public static final List<DeferredItem<Item>> FRIED = List.of(DONUT, GLAZED_DONUT, CHOCOLATE_DONUT, JELLY_DONUT, SPRINKLES_DONUT,
            CHURROS, BEIGNETS, APPLE_FRITTER, CORN_FRITTERS, FRIES);

    // --- Tags

    /** Plain donuts, any mod's, ready for a glaze or a filling: this mod's Donut and HarvestCraft's Plain Donut. */
    public static final TagKey<Item> PLAIN_DONUTS = ItemTags.create(ReikosFarming.id("plain_donuts"));
    /** What goes into an Apple Fritter: apples ({@code c:crops/apple}, and the vanilla apple). */
    public static final TagKey<Item> FRITTER_APPLES = ItemTags.create(ReikosFarming.id("fritter_apples"));
    /** What goes into Corn Fritters: corn kernels, or any mod's corn. */
    public static final TagKey<Item> FRITTER_CORN = ItemTags.create(ReikosFarming.id("fritter_corn"));
    /** What fills a Jelly Donut: whatever fills a Fruit Danish, any jam or jelly. */
    public static final TagKey<Item> DONUT_FILLINGS = ItemTags.create(ReikosFarming.id("donut_fillings"));
    /** Fried goods: they go on Bread Shelves and Bakery Counters, and in the Almanac's baking chapter. */
    public static final TagKey<Item> FRIED_GOODS = ItemTags.create(ReikosFarming.id("fried_goods"));
    /** What heats a Fryer set right on top of it, when lit: what heats a Toaster Rack. */
    public static final TagKey<Block> FRYER_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("fryer_heat_sources"));

    private Frying() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Frying::registerCapabilities);
    }

    /** Hoppers and pipes drop things in the Fryer, pour oil in, and take out what's done. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FRYER_BLOCK_ENTITY.get(), (fryer, side) -> fryer.getItemHandler());
    }
}
