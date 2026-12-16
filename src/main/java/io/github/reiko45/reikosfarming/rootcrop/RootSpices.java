package io.github.reiko45.reikosfarming.rootcrop;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Root spices: ginger, turmeric and wasabi, dug from the field, and saffron, picked from a crocus strand by strand.
 *
 * <ul>
 *   <li>Ginger, turmeric and wasabi are planted as a piece of their own root on farmland ({@link RootCrop}, {@link RootCropBlock}).
 *       Ginger and turmeric want warmth; wasabi wants water right beside it and shade over it.</li>
 *   <li>Ginger and turmeric dry on a Drying Rack and grind in a Grain Mill into Ground Ginger and Ground Turmeric. Ground ginger
 *       spices gingerbread, ground turmeric dyes yellow, and with Black Pepper they mix into Curry Powder for Curry and Rice.</li>
 *   <li>Fresh ginger brews Ginger Tea, which settles nausea and warms you, and candies with sugar; turmeric warms milk into
 *       Golden Milk.</li>
 *   <li>A Grater grates wasabi into Wasabi Paste, for Sushi Rolls and Sashimi.</li>
 *   <li>A Saffron Crocus grows from a corm ({@link SaffronCrocusBlock}); each flower gives three Saffron, picked one at a time. Saffron
 *       colours and flavours Saffron Rice, Paella and Saffron Buns.</li>
 * </ul>
 *
 * <p>With HarvestCraft 2 its ginger crop takes the place of this mod's; with Food Extended, Candied Ginger and Curry Powder come out
 * as its own. This mod's spices are in {@code c:spices/...} tags, and Curry Powder in HarvestCraft's {@code c:spices/currypowder},
 * so its curries take it.
 */
public final class RootSpices {
    // --- The roots, planted as themselves

    /** A knobbly hand of ginger root: planted to grow more, and brewed, candied or dried and ground. */
    public static final DeferredItem<PlantingItem> GINGER = root("ginger", RootCrops.GINGER_CROP);
    /** A bright orange finger of turmeric root: planted to grow more, or dried and ground. */
    public static final DeferredItem<PlantingItem> TURMERIC = root("turmeric", RootCrops.TURMERIC_CROP);
    /** A thick green wasabi stem: planted to grow more, or grated into paste. */
    public static final DeferredItem<PlantingItem> WASABI = root("wasabi", RootCrops.WASABI_CROP);

    // --- Saffron

    public static final DeferredBlock<SaffronCrocusBlock> SAFFRON_CROCUS = ModRegistries.BLOCKS.register("saffron_crocus",
            () -> new SaffronCrocusBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));
    /** A small brown corm, planted to grow a Saffron Crocus. */
    public static final DeferredItem<PlantingItem> SAFFRON_CORM = ModRegistries.ITEMS.register("saffron_corm",
            () -> new PlantingItem(SAFFRON_CROCUS.get(), new Item.Properties()));
    /** A few deep red threads picked from a crocus flower: the dearest spice there is. */
    public static final DeferredItem<Item> SAFFRON = ModRegistries.ITEMS.registerSimpleItem("saffron");

    // --- Dried and ground

    public static final DeferredItem<Item> DRIED_GINGER = ModRegistries.ITEMS.registerSimpleItem("dried_ginger");
    public static final DeferredItem<Item> DRIED_TURMERIC = ModRegistries.ITEMS.registerSimpleItem("dried_turmeric");
    /** Dried ginger ground in a Grain Mill. */
    public static final DeferredItem<Item> GROUND_GINGER = ModRegistries.ITEMS.registerSimpleItem("ground_ginger");
    /** Dried turmeric ground in a Grain Mill: a golden yellow powder. */
    public static final DeferredItem<Item> GROUND_TURMERIC = ModRegistries.ITEMS.registerSimpleItem("ground_turmeric");
    /** Ground turmeric, ginger and black pepper. HarvestCraft's Food Extended mixes its own instead. */
    public static final DeferredItem<Item> CURRY_POWDER = ModRegistries.ITEMS.registerSimpleItem("curry_powder");

    // --- Wasabi

    public static final DeferredItem<GraterItem> GRATER = ModRegistries.ITEMS.register("grater",
            () -> new GraterItem(new Item.Properties().durability(GraterItem.DURABILITY)));
    /** Wasabi grated fine into a sharp green paste. */
    public static final DeferredItem<Item> WASABI_PASTE = ModRegistries.ITEMS.registerSimpleItem("wasabi_paste");

    // --- What they make

    /** Ginger simmered in syrup and rolled in sugar. HarvestCraft's Food Extended candies its own instead. */
    public static final DeferredItem<Item> CANDIED_GINGER = ModRegistries.ITEMS.register("candied_ginger",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).fast().build())));
    /** Fresh ginger steeped in hot water: settles nausea and hunger, and warms you through. */
    public static final DeferredItem<SoothingDrinkItem> GINGER_TEA = ModRegistries.ITEMS.register("ginger_tea",
            () -> new SoothingDrinkItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F)
                    .alwaysEdible().build())));
    /** Warm milk with turmeric and honey: a golden, soothing cup that mends you a little. */
    public static final DeferredItem<DrinkItem> GOLDEN_MILK = ModRegistries.ITEMS.register("golden_milk",
            () -> new DrinkItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F)
                    .alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 1.0F).build())));
    /** A bowl of rice with a thick curry and meat: hearty, and warming. */
    public static final DeferredItem<Item> CURRY_AND_RICE = bowlFood("curry_and_rice", 12, 1.0F);
    /** Rice and raw fish rolled in kelp, with a dab of wasabi. */
    public static final DeferredItem<Item> SUSHI_ROLL = ModRegistries.ITEMS.register("sushi_roll",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).fast().build())));
    /** Slices of raw fish with wasabi and soy sauce. */
    public static final DeferredItem<Item> SASHIMI = ModRegistries.ITEMS.register("sashimi",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.7F).build())));
    /** Rice cooked golden with saffron. */
    public static final DeferredItem<Item> SAFFRON_RICE = bowlFood("saffron_rice", 7, 0.7F);
    /** A pan of saffron rice with shellfish or chicken. */
    public static final DeferredItem<Item> PAELLA = bowlFood("paella", 13, 1.1F);
    /** Soft, sweet, golden buns baked with saffron, curled like an S. */
    public static final DeferredItem<Item> SAFFRON_BUN = ModRegistries.ITEMS.register("saffron_bun",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));

    /** The roots and the crocus, at the end of the creative tab with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(GINGER, TURMERIC, WASABI, SAFFRON_CORM, SAFFRON);
    /** What's made of them, right after the spice garden's goods. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(DRIED_GINGER, GROUND_GINGER, DRIED_TURMERIC, GROUND_TURMERIC,
            CURRY_POWDER, GRATER, WASABI_PASTE, CANDIED_GINGER, GINGER_TEA, GOLDEN_MILK, CURRY_AND_RICE, SUSHI_ROLL, SASHIMI, SAFFRON_RICE,
            PAELLA, SAFFRON_BUN);

    // --- Tags

    /** Ground ginger. */
    public static final TagKey<Item> SPICES_GINGER = common("spices/ginger");
    /** Ground turmeric. */
    public static final TagKey<Item> SPICES_TURMERIC = common("spices/turmeric");
    /** Saffron. */
    public static final TagKey<Item> SPICES_SAFFRON = common("spices/saffron");
    /** HarvestCraft's tag for curry powder, which its curries ask for. This mod's Curry Powder joins it. */
    public static final TagKey<Item> SPICES_CURRY_POWDER = common("spices/currypowder");
    /** What goes in a paella with the rice: shellfish, chicken or rabbit. */
    public static final TagKey<Item> PAELLA_MEATS = ItemTags.create(ReikosFarming.id("paella_meats"));
    /** Biomes whose grass now and then drops a saffron corm: {@code reikosfarming:wild_saffron_biomes}. */
    public static final TagKey<Biome> WILD_SAFFRON_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("wild_saffron_biomes"));

    private RootSpices() {
    }

    private static DeferredItem<PlantingItem> root(String name, DeferredBlock<RootCropBlock> crop) {
        return ModRegistries.ITEMS.register(name, () -> new PlantingItem(crop.get(), new Item.Properties()));
    }

    private static DeferredItem<Item> bowlFood(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(16)
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).usingConvertsTo(Items.BOWL).build())));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }

    /** Whether HarvestCraft's Food Extended makes its own Candied Ginger and Curry Powder in place of this mod's. */
    public static boolean foodExtendedReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
    }
}
