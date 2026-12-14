package io.github.reiko45.reikosfarming.worldbread;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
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
 * Bread from around the world, and the two kitchen things it needs.
 *
 * <ul>
 *   <li>The {@link GriddleBlock Griddle}, a cast-iron plate over a fire: tortillas (flour ones from dough, corn ones from masa),
 *       Irish Soda Farls, American Johnnycakes and English Crumpets. Masa Dough is corn kernels worked with wood ash and water,
 *       as it's done in Mexico. With HarvestCraft's Food Extended, the corn tortillas are its own Tortillas. Tortillas make Tacos,
 *       Burritos and Quesadillas (HarvestCraft's Taco and Quesadilla, with its Food Extended).</li>
 *   <li>The {@link SteamerBlock Bamboo Steamer}, baskets on a pot of boiling water: Chinese Steamed Buns from plain dough, Pork
 *       Buns, Dumplings, and Mexican Tamales of masa and meat.</li>
 *   <li>From the Bakery Oven (and the Stone Hearth Oven): braided Challah, Irish Soda Bread, and cornbread made three new ways
 *       (Honey Cornbread, Jalapeño Cornbread and Corn Muffins).</li>
 * </ul>
 */
public final class WorldBreads {
    // --- The Griddle

    public static final DeferredBlock<GriddleBlock> GRIDDLE = ModRegistries.BLOCKS.register("griddle",
            () -> new GriddleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> GRIDDLE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GRIDDLE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GriddleBlockEntity>> GRIDDLE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("griddle",
                    () -> BlockEntityType.Builder.of(GriddleBlockEntity::new, GRIDDLE.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<GriddleRecipe>> GRIDDLE_COOKING_TYPE =
            ModRegistries.RECIPE_TYPES.register("griddle_cooking", () -> RecipeType.simple(ReikosFarming.id("griddle_cooking")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<GriddleRecipe>> GRIDDLE_COOKING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("griddle_cooking",
                    () -> new SimpleCookingSerializer<>(GriddleRecipe::new, GriddleRecipe.DEFAULT_TIME));

    // --- The Bamboo Steamer

    public static final DeferredBlock<SteamerBlock> BAMBOO_STEAMER = ModRegistries.BLOCKS.register("bamboo_steamer",
            () -> new SteamerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(1.0F)
                    .sound(SoundType.BAMBOO_WOOD)
                    .ignitedByLava()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> BAMBOO_STEAMER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BAMBOO_STEAMER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SteamerBlockEntity>> BAMBOO_STEAMER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bamboo_steamer",
                    () -> BlockEntityType.Builder.of(SteamerBlockEntity::new, BAMBOO_STEAMER.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<SteamingRecipe>> STEAMING_TYPE =
            ModRegistries.RECIPE_TYPES.register("steaming", () -> RecipeType.simple(ReikosFarming.id("steaming")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SteamingRecipe>> STEAMING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("steaming",
                    () -> new SimpleCookingSerializer<>(SteamingRecipe::new, SteamingRecipe.DEFAULT_TIME));

    // --- Tortillas and what they wrap

    /** Corn kernels cooked soft with wood ash and water, then ground: the dough of corn tortillas and tamales. */
    public static final DeferredItem<Item> MASA_DOUGH = ModRegistries.ITEMS.registerSimpleItem("masa_dough");
    /** A soft round of masa, freckled from the griddle. In {@code c:tortilla}. HarvestCraft's Food Extended makes its own. */
    public static final DeferredItem<Item> CORN_TORTILLA = food("corn_tortilla", 2, 0.4F);
    /** A big, thin, soft round of wheat dough, blistered on the griddle. In {@code c:tortilla}. */
    public static final DeferredItem<Item> FLOUR_TORTILLA = food("flour_tortilla", 2, 0.4F);
    /** A corn tortilla folded round meat and vegetables. HarvestCraft's Food Extended makes its own. */
    public static final DeferredItem<Item> TACO = food("taco", 7, 0.7F);
    /** A flour tortilla rolled tight round meat, cheese and vegetables. */
    public static final DeferredItem<Item> BURRITO = food("burrito", 10, 0.8F);
    /** A tortilla folded over melted cheese. HarvestCraft's Food Extended makes its own. */
    public static final DeferredItem<Item> QUESADILLA = food("quesadilla", 6, 0.6F);

    // --- Steamed

    /** A plain, pillowy steamed bun of white dough. */
    public static final DeferredItem<Item> STEAMED_BUN = food("steamed_bun", 4, 0.5F);
    /** Dough wrapped round sweetened pork, pleated shut, ready for the steamer. */
    public static final DeferredItem<Item> RAW_PORK_BUN = ModRegistries.ITEMS.registerSimpleItem("raw_pork_bun");
    /** A soft white bun split open on sweet, sticky pork. */
    public static final DeferredItem<Item> PORK_BUN = food("pork_bun", 7, 0.7F);
    /** Little pleated parcels of dough round meat and vegetables, ready for the steamer. */
    public static final DeferredItem<Item> RAW_DUMPLINGS = ModRegistries.ITEMS.registerSimpleItem("raw_dumplings");
    /** Juicy steamed dumplings. */
    public static final DeferredItem<Item> DUMPLINGS = food("dumplings", 4, 0.6F);
    /** Masa spread round meat and peppers and wrapped in a corn husk, ready for the steamer. */
    public static final DeferredItem<Item> RAW_TAMALE = ModRegistries.ITEMS.registerSimpleItem("raw_tamale");
    /** A steamed parcel of soft masa and spicy meat, unwrapped from its husk. */
    public static final DeferredItem<Item> TAMALE = food("tamale", 7, 0.7F);

    // --- Baked

    /** Three ropes of egg dough sweetened with honey, braided, ready to bake. */
    public static final DeferredItem<Item> CHALLAH_BRAID = ModRegistries.ITEMS.registerSimpleItem("challah_braid");
    /** A glossy, golden braided loaf, soft and a little sweet. In {@code c:bread}. */
    public static final DeferredItem<Item> CHALLAH = food("challah", 7, 0.8F);
    /** Flour and buttermilk, quickly mixed and cut with a cross. */
    public static final DeferredItem<Item> SODA_BREAD_DOUGH = ModRegistries.ITEMS.registerSimpleItem("soda_bread_dough");
    /** A craggy round loaf with a deep cross cut in its top. In {@code c:bread}. */
    public static final DeferredItem<Item> SODA_BREAD = food("soda_bread", 6, 0.7F);
    /** A floury quarter of soda bread cooked on the griddle. */
    public static final DeferredItem<Item> SODA_FARL = food("soda_farl", 3, 0.5F);
    /** Cornbread with butter and honey baked in. */
    public static final DeferredItem<Item> HONEY_CORNBREAD = food("honey_cornbread", 6, 0.7F);
    /** Cornbread with cheese and hot peppers baked in. */
    public static final DeferredItem<Item> JALAPENO_CORNBREAD = food("jalapeno_cornbread", 7, 0.7F);
    /** A domed little cornbread muffin, a touch sweet. */
    public static final DeferredItem<Item> CORN_MUFFIN = food("corn_muffin", 4, 0.5F);
    /** A thin, crisp cornmeal griddle cake. */
    public static final DeferredItem<Item> JOHNNYCAKE = food("johnnycake", 3, 0.4F);
    /** A spongy griddle cake full of holes, for soaking up butter. */
    public static final DeferredItem<Item> CRUMPET = food("crumpet", 3, 0.5F);

    /** The Griddle and the Bamboo Steamer, in the creative tab right after the Toaster Rack. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(GRIDDLE_ITEM, BAMBOO_STEAMER_ITEM);
    /** The breads, in the creative tab after the other styles of bread. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(MASA_DOUGH, CORN_TORTILLA, FLOUR_TORTILLA, TACO, BURRITO,
            QUESADILLA, STEAMED_BUN, RAW_PORK_BUN, PORK_BUN, RAW_DUMPLINGS, DUMPLINGS, RAW_TAMALE, TAMALE, CHALLAH_BRAID, CHALLAH,
            SODA_BREAD_DOUGH, SODA_BREAD, SODA_FARL, HONEY_CORNBREAD, JALAPENO_CORNBREAD, CORN_MUFFIN, JOHNNYCAKE, CRUMPET);
    /** The loaves, in {@code c:bread} for sandwiches and toast. */
    public static final List<DeferredItem<Item>> LOAVES = List.of(CHALLAH, SODA_BREAD);

    // --- Tags

    /** Tortillas, any mod's: {@code c:tortilla}, as HarvestCraft's tacos, burritos and quesadillas take them. */
    public static final TagKey<Item> C_TORTILLA = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "tortilla"));
    /** What fills a Taco or a Burrito: cooked meat or fish. */
    public static final TagKey<Item> TACO_FILLINGS = ItemTags.create(ReikosFarming.id("taco_fillings"));
    /** The pork in a Pork Bun: raw or cooked pork, bacon or ribs. */
    public static final TagKey<Item> PORK_BUN_MEATS = ItemTags.create(ReikosFarming.id("pork_bun_meats"));
    /** What fills Dumplings: ground meat, any raw meat or fish, or mushrooms. */
    public static final TagKey<Item> DUMPLING_FILLINGS = ItemTags.create(ReikosFarming.id("dumpling_fillings"));
    /** What fills a Tamale: any meat, raw or cooked, or cheese. */
    public static final TagKey<Item> TAMALE_FILLINGS = ItemTags.create(ReikosFarming.id("tamale_fillings"));
    /** Corn kernels for Masa Dough. */
    public static final TagKey<Item> MASA_CORN = ItemTags.create(ReikosFarming.id("masa_corn"));
    /** What heats a Griddle set right on top of it, when lit: what heats a Toaster Rack. */
    public static final TagKey<Block> GRIDDLE_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("griddle_heat_sources"));
    /** What boils the cauldron of water under a Bamboo Steamer, when lit: what heats a Toaster Rack. */
    public static final TagKey<Block> STEAMER_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("steamer_heat_sources"));

    private WorldBreads() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(WorldBreads::registerCapabilities);
    }

    /** Hoppers and pipes put things on the Griddle and in the Steamer, and take what's done. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GRIDDLE_BLOCK_ENTITY.get(), (griddle, side) -> griddle.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BAMBOO_STEAMER_BLOCK_ENTITY.get(), (steamer, side) -> steamer.getItemHandler());
    }
}
