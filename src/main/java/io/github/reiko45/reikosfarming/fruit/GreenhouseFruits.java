package io.github.reiko45.reikosfarming.fruit;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coldframe.ColdFrameBlock;
import io.github.reiko45.reikosfarming.coldframe.Frost;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.Greenhouse;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tea.CuttingItem;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Greenhouse fruit: strawberries, melons and cantaloupes on a Trellis, and lemons, limes, oranges, grapefruit and bananas in
 * Citrus Pots. All of them grow indoors all year round, and do poorly out in the open:
 *
 * <ul>
 *   <li>Indoors (under Greenhouse Glass, under a roof, or in a shut Cold Frame) they grow at their full pace, with the
 *       greenhouse's extra growth on top.</li>
 *   <li>Out in the open they grow at {@code greenhouseFruitOutdoorGrowth} of that pace (half), and not at all in a biome cold
 *       enough to snow.</li>
 * </ul>
 *
 * <p>Strawberry Plants ({@link StrawberryPlantBlock}) grow from runners, found wild in woods and meadows, and spread on their
 * own. Melon seeds and cantaloupe seeds plant a vine on a Trellis ({@code VineKind.MELON} and {@code CANTALOUPE}). A Citrus
 * Pot ({@link CitrusPotBlock}) takes a seedling or a fruit, or a Banana Sucker, which makes it a Potted Banana Plant
 * ({@link BananaPlantBlock}): bananas without HarvestCraft Trees. Wandering traders sell runners, cantaloupe seeds, seedlings and
 * suckers, and suckers turn up in jungle grass ({@link WildBananaModifier}). A Citrus Pot grows an olive tree too. Where
 * HarvestCraft 2 has the same fruit (its strawberries, cantaloupes, citrus, olives and bananas), the plants give its fruit instead.
 */
public final class GreenhouseFruits {
    // --- Strawberries

    public static final DeferredBlock<StrawberryPlantBlock> STRAWBERRY_PLANT = ModRegistries.BLOCKS.register("strawberry_plant",
            () -> new StrawberryPlantBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));
    /** Plants a Strawberry Plant. Snipped off a flowering plant with shears, found wild, or bought from a wandering trader. */
    public static final DeferredItem<CuttingItem> STRAWBERRY_RUNNER = ModRegistries.ITEMS.register("strawberry_runner",
            () -> new CuttingItem(STRAWBERRY_PLANT.get(), new Item.Properties()));
    public static final DeferredItem<Item> STRAWBERRY = ModRegistries.ITEMS.register("strawberry",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())));

    // --- Cantaloupes (melons on a trellis use vanilla's melon seeds and slices)

    public static final DeferredItem<Item> CANTALOUPE = ModRegistries.ITEMS.register("cantaloupe",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build())));
    /** Plants a cantaloupe vine on a Trellis. */
    public static final DeferredItem<Item> CANTALOUPE_SEEDS = ModRegistries.ITEMS.register("cantaloupe_seeds",
            () -> new TrellisSeedsItem(new Item.Properties()));

    // --- Citrus

    public static final DeferredBlock<CitrusPotBlock> CITRUS_POT = ModRegistries.BLOCKS.register("citrus_pot",
            () -> new CitrusPotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(0.6F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()
                    .randomTicks()));
    public static final DeferredItem<BlockItem> CITRUS_POT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CITRUS_POT);
    public static final Map<CitrusKind, DeferredItem<CitrusSeedlingItem>> SEEDLINGS = new EnumMap<>(CitrusKind.class);
    public static final Map<CitrusKind, DeferredItem<Item>> FRUITS = new EnumMap<>(CitrusKind.class);

    static {
        for (CitrusKind kind : CitrusKind.TREES) {
            String name = kind.getSerializedName();
            SEEDLINGS.put(kind, ModRegistries.ITEMS.register(name + "_seedling", () -> new CitrusSeedlingItem(new Item.Properties())));
            // Lemons and limes are sour: a little food. Oranges and grapefruit are a proper bite. Olives off the tree are bitter,
            // barely food at all: they're for tapenade and oil.
            boolean sour = kind == CitrusKind.LEMON || kind == CitrusKind.LIME;
            int nutrition = kind == CitrusKind.OLIVE ? 1 : sour ? 2 : 4;
            float saturation = kind == CitrusKind.OLIVE ? 0.1F : sour ? 0.2F : 0.3F;
            FRUITS.put(kind, ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(nutrition).saturationModifier(saturation).build()))));
        }
    }

    // --- Bananas

    /** A dwarf banana in a Citrus Pot: what a Banana Sucker turns an empty pot into. It has no item: it breaks into the pot and a sucker. */
    public static final DeferredBlock<BananaPlantBlock> POTTED_BANANA_PLANT = ModRegistries.BLOCKS.register("potted_banana_plant",
            () -> new BananaPlantBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(0.6F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()
                    .randomTicks()));
    /** A young shoot off a banana plant's root: it pots up in a Citrus Pot. Found in jungle grass, or bought from a wandering trader. */
    public static final DeferredItem<BananaSuckerItem> BANANA_SUCKER = ModRegistries.ITEMS.register("banana_sucker",
            () -> new BananaSuckerItem(new Item.Properties()));
    public static final DeferredItem<Item> BANANA = ModRegistries.ITEMS.register("banana",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).build())));
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildBananaModifier>> WILD_BANANA_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_bananas", () -> WildBananaModifier.CODEC);

    // --- Tags

    /** Plants that grow indoors all year and poorly outdoors: Strawberry Plants and Citrus Pots (trellis melons are by their vine). */
    public static final TagKey<Block> GREENHOUSE_FRUIT = BlockTags.create(ReikosFarming.id("greenhouse_fruit"));
    /** What plants a melon vine on a Trellis: melon seeds. */
    public static final TagKey<Item> PLANTS_MELONS = ItemTags.create(ReikosFarming.id("plants_melons"));
    /** What plants a cantaloupe vine on a Trellis: this mod's cantaloupe seeds and HarvestCraft's ({@code c:seeds/cantaloupe}). */
    public static final TagKey<Item> PLANTS_CANTALOUPES = ItemTags.create(ReikosFarming.id("plants_cantaloupes"));
    /** Biomes where wild Strawberry Plants grow: woods, flower forests and meadows. */
    public static final TagKey<Biome> HAS_WILD_STRAWBERRIES = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_strawberries"));

    /** Emeralds a wandering trader asks for a runner or a packet of cantaloupe seeds. */
    public static final int RUNNER_PRICE = 2;
    /** Emeralds a wandering trader asks for a citrus seedling. */
    public static final int SEEDLING_PRICE = 4;

    /** The Citrus Pot, in the creative tab after the Cold Frame. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CITRUS_POT_ITEM);
    /** The runners, seeds, seedlings and fruit, at the end with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = crops();

    private GreenhouseFruits() {
    }

    private static List<DeferredItem<? extends Item>> crops() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>(List.of(STRAWBERRY_RUNNER, STRAWBERRY, CANTALOUPE_SEEDS, CANTALOUPE));
        for (CitrusKind kind : CitrusKind.TREES) {
            items.add(SEEDLINGS.get(kind));
            items.add(FRUITS.get(kind));
        }
        items.add(BANANA_SUCKER);
        items.add(BANANA);
        return List.copyOf(items);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        // After the greenhouse, bees and fertilizer have had their say, like frost.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, GreenhouseFruits::onCropGrow);
        NeoForge.EVENT_BUS.addListener(GreenhouseFruits::onWandererTrades);
    }

    // --- HarvestCraft's fruit takes over

    /** Whether HarvestCraft 2 Crops' strawberries and cantaloupes take the place of this mod's. */
    public static boolean harvestCraftCropsReplace() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What a ripe Strawberry Plant gives: HarvestCraft's strawberries when it's installed, otherwise this mod's. */
    public static Item strawberries() {
        return harvestCraftCropsReplace() ? harvestCraftItem("strawberryitem", STRAWBERRY.get()) : STRAWBERRY.get();
    }

    /** What a ripe cantaloupe vine gives: HarvestCraft's cantaloupes when it's installed, otherwise this mod's. */
    public static Item cantaloupes() {
        return harvestCraftCropsReplace() ? harvestCraftItem("cantaloupeitem", CANTALOUPE.get()) : CANTALOUPE.get();
    }

    private static Item harvestCraftItem(String path, Item fallback) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, path));
        return item == Items.AIR ? fallback : item;
    }

    // --- Indoors all year, poorly outdoors

    /** Whether {@code state} is greenhouse fruit: a Strawberry Plant, a Citrus Pot, or a melon or cantaloupe vine. */
    public static boolean isGreenhouseFruit(BlockState state) {
        return state.is(GREENHOUSE_FRUIT)
                || state.getBlock() instanceof GrapeTrellisBlock && state.getValue(GrapeTrellisBlock.VINE).isGreenhouseFruit();
    }

    /**
     * Whether the plant at {@code pos} is indoors: under Greenhouse Glass, under a roof, in a shut Cold Frame, or under a lit Grow
     * Light, which keeps it as warm.
     */
    public static boolean isIndoors(Level level, BlockPos pos) {
        return Greenhouse.isUnderGlass(level, pos) || !level.canSeeSky(pos) || ColdFrameBlock.isShut(level.getBlockState(pos.below()))
                || io.github.reiko45.reikosfarming.growlight.GrowLightNetwork.isLitOver(level, pos);
    }

    /** How a greenhouse fruit at {@code pos} is getting on. */
    public enum Outlook {
        /** Indoors: full pace, all year. */
        INDOORS,
        /** Out in the open: slower. */
        OUTDOORS,
        /** Out in the open where it snows: not at all. */
        TOO_COLD
    }

    public static Outlook outlook(Level level, BlockPos pos) {
        if (isIndoors(level, pos)) {
            return Outlook.INDOORS;
        }
        return Frost.isCold(level, pos) ? Outlook.TOO_COLD : Outlook.OUTDOORS;
    }

    /** Fired when a plant is about to roll whether it grows this tick: greenhouse fruit outdoors may not. */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !isGreenhouseFruit(event.getState())) {
            return;
        }
        Outlook outlook = outlook(level, event.getPos());
        if (outlook == Outlook.TOO_COLD
                || outlook == Outlook.OUTDOORS && level.getRandom().nextDouble() >= Config.GREENHOUSE_FRUIT_OUTDOOR_GROWTH.get()) {
            event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
        }
    }

    /** What an empty hand is told about a greenhouse fruit that isn't ripe: its stage, and how it's getting on where it is. */
    public static Component status(ServerLevel level, BlockPos pos, int stage, int stages, boolean light) {
        String key = "message.reikosfarming.greenhouse_fruit.";
        if (!light) {
            return Component.translatable(key + "too_dark", stage, stages);
        }
        return Component.translatable(key + outlook(level, pos).name().toLowerCase(java.util.Locale.ROOT), stage, stages);
    }

    /**
     * Wandering traders sell Strawberry Runners, cantaloupe seeds, a citrus seedling (one of the four, picked with the trade) and
     * Banana Suckers.
     */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(SEEDLING_PRICE, new ItemStack(BANANA_SUCKER.get()), 6, 1));
        event.getGenericTrades().add(new BasicItemListing(RUNNER_PRICE, new ItemStack(STRAWBERRY_RUNNER.get(), 2), 8, 1));
        event.getGenericTrades().add(new BasicItemListing(RUNNER_PRICE, new ItemStack(CANTALOUPE_SEEDS.get(), 2), 8, 1));
        event.getGenericTrades().add((trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, SEEDLING_PRICE),
                new ItemStack(CitrusKind.TREES[random.nextInt(CitrusKind.TREES.length)].seedling()), 6, 1, 0.05F));
    }
}
