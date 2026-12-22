package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.gardenbug.CricketCageBlock;
import io.github.reiko45.reikosfarming.gardenbug.GardenBugs;
import io.github.reiko45.reikosfarming.growlight.GrowLights;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import io.github.reiko45.reikosfarming.kangaroo.Kangaroos;
import io.github.reiko45.reikosfarming.koala.Koalas;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.marsupial.Marsupials;
import io.github.reiko45.reikosfarming.platypus.Platypuses;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.wombat.WombatCubesBlock;
import io.github.reiko45.reikosfarming.wombat.Wombats;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.data.worldgen.placement.VegetationPlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.WeightedPlacedFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FancyFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.trunkplacers.FancyTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.Strippable;

/**
 * Recipes, tags, trees, loot and models for kangaroos, koalas and their eucalyptus trees, wombats, platypuses, and the garden's bugs
 * with their Bug Hotel and Cricket Cage. Kept apart from the providers so they stay readable; they call its methods. (It's a recipe
 * provider only to share its helpers; it's never run on its own.)
 */
final class AustralianBugData extends RecipeProvider {
    /** Eucalyptus trees, one or a few together, now and then in the savanna. */
    static final ResourceKey<ConfiguredFeature<?, ?>> WILD_TREES = ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_eucalyptus"));
    static final ResourceKey<PlacedFeature> TALL_TREE_CHECKED = placed("eucalyptus_checked");
    static final ResourceKey<PlacedFeature> SPREADING_TREE_CHECKED = placed("spreading_eucalyptus_checked");
    static final ResourceKey<PlacedFeature> WILD_TREES_PLACED = placed("wild_eucalyptus");
    /** About one chunk of savanna in this many has a stand of them. */
    private static final int WILD_TREES_RARITY = 5;

    private AustralianBugData() {
        super(null, null);
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id(name));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        meat(output);
        wood(output);
        // Sprigs press into oil in the Oil Press.
        ModRecipeProvider.pressOil(output, "eucalyptus_oil", Ingredient.of(EucalyptusTrees.SPRIG.get()), 3, EucalyptusTrees.OIL.get(), 1);
        // Eucalyptus Oil keeps bugs and mildew off plants too: with water it makes Crop Spray, no copper needed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.CROP_SPRAY.get())
                .requires(DataComponentIngredient.of(false, DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER), Items.POTION))
                .requires(EucalyptusTrees.OIL.get())
                .unlockedBy("has_eucalyptus_oil", has(EucalyptusTrees.OIL.get()))
                .save(output, ReikosFarming.id("crop_spray_from_eucalyptus_oil"));
        // A Wombat Burrow: a hump of earth round a good dark hole, with roots to eat left in it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Wombats.BURROW_ITEM.get())
                .pattern("DDD")
                .pattern("DFD")
                .define('D', ItemTags.DIRT)
                .define('F', Wombats.FOOD)
                .unlockedBy("has_wombat_food", has(Wombats.FOOD))
                .save(output);
        // A Platypus Burrow: river mud and clay under a bit of moss.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Platypuses.BURROW_ITEM.get())
                .pattern("MMM")
                .pattern("DCD")
                .define('M', Items.MOSS_CARPET)
                .define('D', Items.MUD)
                .define('C', Items.CLAY_BALL)
                .unlockedBy("has_mud", has(Items.MUD))
                .save(output);
        // A Bug Hotel: a wooden box with a roof, stuffed with bamboo ends, straw and a bit of log.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GardenBugs.BUG_HOTEL_ITEM.get())
                .pattern("SSS")
                .pattern("BWL")
                .pattern("PPP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('B', Items.BAMBOO)
                .define('W', Items.WHEAT)
                .define('L', ItemTags.LOGS)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_ladybug", inventoryTrigger(net.minecraft.advancements.critereon.ItemPredicate.Builder.item()
                        .of(GardenBugs.LADYBUGS.items().stream().map(item -> (Item) item.get()).toArray(Item[]::new))))
                .unlockedBy("has_bamboo", has(Items.BAMBOO))
                .save(output);
        // A Cricket Cage: split bamboo round a cricket, on a string.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GardenBugs.CRICKET_CAGE_ITEM.get())
                .pattern(" S ")
                .pattern("BCB")
                .pattern("BBB")
                .define('S', Tags.Items.STRINGS)
                .define('B', Items.BAMBOO)
                .define('C', GardenBugs.CRICKET_ITEMS)
                .unlockedBy("has_cricket", has(GardenBugs.CRICKET_ITEMS))
                .save(output);
    }

    private static void meat(RecipeOutput output) {
        Item raw = Kangaroos.RAW.get();
        Item cooked = Kangaroos.STEAK.get();
        Ingredient ingredient = Ingredient.of(raw);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200)
                .unlockedBy("has_raw_kangaroo", has(raw))
                .save(output);
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100)
                .unlockedBy("has_raw_kangaroo", has(raw))
                .save(output, ReikosFarming.id("kangaroo_steak_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600)
                .unlockedBy("has_raw_kangaroo", has(raw))
                .save(output, ReikosFarming.id("kangaroo_steak_from_campfire_cooking"));
    }

    /** Eucalyptus wood is worked like any other. */
    private static void wood(RecipeOutput output) {
        planksFromLogs(output, EucalyptusTrees.PLANKS, EucalyptusTrees.LOG_ITEMS, 4);
        woodFromLogs(output, EucalyptusTrees.WOOD, EucalyptusTrees.LOG);
        woodFromLogs(output, EucalyptusTrees.STRIPPED_WOOD, EucalyptusTrees.STRIPPED_LOG);
        Ingredient planks = Ingredient.of(EucalyptusTrees.PLANKS);
        stairBuilder(EucalyptusTrees.STAIRS, planks).group("wooden_stairs").unlockedBy("has_planks", has(EucalyptusTrees.PLANKS)).save(output);
        slabBuilder(RecipeCategory.BUILDING_BLOCKS, EucalyptusTrees.SLAB, planks).group("wooden_slab").unlockedBy("has_planks", has(EucalyptusTrees.PLANKS))
                .save(output);
        fenceBuilder(EucalyptusTrees.FENCE, planks).group("wooden_fence").unlockedBy("has_planks", has(EucalyptusTrees.PLANKS)).save(output);
        fenceGateBuilder(EucalyptusTrees.FENCE_GATE, planks).group("wooden_fence_gate").unlockedBy("has_planks", has(EucalyptusTrees.PLANKS)).save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // The meat, raw and cooked, under the names other mods look for it by.
        Item raw = Kangaroos.RAW.get();
        Item cooked = Kangaroos.STEAK.get();
        tag.apply(ItemTags.MEAT).add(raw, cooked);
        tag.apply(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(cooked);
        tag.apply(common("rawmeats")).add(raw);
        // Kangaroos and wombats graze, and like something out of the garden; koalas eat eucalyptus and nothing else; a platypus eats
        // worms, crayfish and any insect that falls in.
        tag.apply(Kangaroos.FOOD).add(Items.SHORT_GRASS, Items.TALL_GRASS, Items.FERN, Items.WHEAT, Items.CARROT, Items.APPLE, Items.SWEET_BERRIES);
        tag.apply(Koalas.FOOD).add(EucalyptusTrees.SPRIG.get());
        tag.apply(Wombats.FOOD).add(Items.CARROT, Items.POTATO, Items.BEETROOT, Items.SHORT_GRASS, Items.TALL_GRASS, Items.HANGING_ROOTS);
        tag.apply(GardenBugs.CRICKET_ITEMS).add(GardenBugs.CRICKETS.items().stream().map(item -> (Item) item.get()).toArray(Item[]::new));
        tag.apply(Platypuses.FOOD).add(Soils.EARTHWORM.get(), FishTraps.RAW_CRAYFISH.get()).addTag(GardenBugs.CRICKET_ITEMS);
        // The wood, everywhere wood goes.
        tag.apply(EucalyptusTrees.LOG_ITEMS).add(EucalyptusTrees.LOG_ITEM.get(), EucalyptusTrees.WOOD_ITEM.get(), EucalyptusTrees.STRIPPED_LOG_ITEM.get(),
                EucalyptusTrees.STRIPPED_WOOD_ITEM.get());
        tag.apply(ItemTags.LOGS_THAT_BURN).addTag(EucalyptusTrees.LOG_ITEMS);
        tag.apply(ItemTags.PLANKS).add(EucalyptusTrees.PLANKS_ITEM.get());
        tag.apply(ItemTags.WOODEN_STAIRS).add(EucalyptusTrees.STAIRS_ITEM.get());
        tag.apply(ItemTags.WOODEN_SLABS).add(EucalyptusTrees.SLAB_ITEM.get());
        tag.apply(ItemTags.WOODEN_FENCES).add(EucalyptusTrees.FENCE_ITEM.get());
        tag.apply(ItemTags.FENCE_GATES).add(EucalyptusTrees.FENCE_GATE_ITEM.get());
        tag.apply(Tags.Items.FENCES_WOODEN).add(EucalyptusTrees.FENCE_ITEM.get());
        tag.apply(Tags.Items.FENCE_GATES_WOODEN).add(EucalyptusTrees.FENCE_GATE_ITEM.get());
        tag.apply(ItemTags.LEAVES).add(EucalyptusTrees.LEAVES_ITEM.get());
        tag.apply(ItemTags.SAPLINGS).add(EucalyptusTrees.SAPLING_ITEM.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(EucalyptusTrees.LOGS).add(EucalyptusTrees.LOG.get(), EucalyptusTrees.WOOD.get(), EucalyptusTrees.STRIPPED_LOG.get(),
                EucalyptusTrees.STRIPPED_WOOD.get());
        tag.apply(BlockTags.LOGS_THAT_BURN).addTag(EucalyptusTrees.LOGS);
        tag.apply(BlockTags.OVERWORLD_NATURAL_LOGS).add(EucalyptusTrees.LOG.get());
        tag.apply(BlockTags.PLANKS).add(EucalyptusTrees.PLANKS.get());
        tag.apply(BlockTags.WOODEN_STAIRS).add(EucalyptusTrees.STAIRS.get());
        tag.apply(BlockTags.WOODEN_SLABS).add(EucalyptusTrees.SLAB.get());
        tag.apply(BlockTags.WOODEN_FENCES).add(EucalyptusTrees.FENCE.get());
        tag.apply(BlockTags.FENCE_GATES).add(EucalyptusTrees.FENCE_GATE.get());
        tag.apply(Tags.Blocks.FENCES_WOODEN).add(EucalyptusTrees.FENCE.get());
        tag.apply(Tags.Blocks.FENCE_GATES_WOODEN).add(EucalyptusTrees.FENCE_GATE.get());
        tag.apply(BlockTags.LEAVES).add(EucalyptusTrees.LEAVES.get());
        tag.apply(BlockTags.SAPLINGS).add(EucalyptusTrees.SAPLING.get());
        tag.apply(BlockTags.FLOWER_POTS).add(EucalyptusTrees.POTTED_SAPLING.get());
        tag.apply(BlockTags.MINEABLE_WITH_HOE).add(EucalyptusTrees.LEAVES.get());

        // Koalas live in gum trees.
        tag.apply(Koalas.TREES).addTag(EucalyptusTrees.LOGS);
        // Kangaroos are at home on the red sand and terracotta as well as on grass.
        tag.apply(Kangaroos.SPAWNABLE_ON).add(Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.SAND, Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA,
                Blocks.PODZOL);
        // What wombats dig in, and platypuses: earth, and the sand, clay and mud of a bank.
        tag.apply(Wombats.DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.RED_SAND);
        tag.apply(Platypuses.DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.MUD, Blocks.CLAY, Blocks.SAND,
                Blocks.GRAVEL, Blocks.MOSS_BLOCK);
        // The lights a platypus's fur glows under: Grow Lights, and soul light.
        tag.apply(Platypuses.GLOWS_BY).add(GrowLights.GROW_LIGHT.get(), Blocks.SOUL_TORCH, Blocks.SOUL_WALL_TORCH, Blocks.SOUL_LANTERN, Blocks.SOUL_CAMPFIRE,
                Blocks.SOUL_FIRE);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Wombats.BURROW.get(), Platypuses.BURROW.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(GardenBugs.BUG_HOTEL.get(), GardenBugs.CRICKET_CAGE.get());

        // Where the garden's bugs sit: ladybugs on crops, flowers and grass; mantises on anything tall or bushy among them; dragonflies
        // on what stands in or by the water; crickets sing in grass.
        tag.apply(GardenBugs.CRICKET_PLANTS).add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN);
        tag.apply(GardenBugs.LADYBUG_PLANTS).addTag(BlockTags.CROPS).addTag(GardenInsects.BUTTERFLY_FLOWERS).addTag(GardenBugs.CRICKET_PLANTS);
        tag.apply(GardenBugs.MANTIS_PLANTS).addTag(BlockTags.CROPS).addTag(GardenInsects.BUTTERFLY_FLOWERS)
                .add(Blocks.TALL_GRASS, Blocks.LARGE_FERN, Blocks.FERN, Blocks.SWEET_BERRY_BUSH, Blocks.AZALEA, Blocks.FLOWERING_AZALEA, Blocks.SUGAR_CANE);
        tag.apply(GardenBugs.DRAGONFLY_PERCHES).add(Blocks.LILY_PAD, Blocks.SUGAR_CANE, Blocks.TALL_GRASS, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.LARGE_FERN,
                Blocks.BLUE_ORCHID, Blocks.SMALL_DRIPLEAF, Blocks.BIG_DRIPLEAF);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // What sends kangaroos and wombats running.
        tag.apply(Marsupials.THREATS).add(EntityType.WOLF, EntityType.FOX, EntityType.POLAR_BEAR, FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(),
                HerdingDogs.CORGI.get(), Bears.BLACK_BEAR.get(), Bears.GRIZZLY_BEAR.get(), Predators.COYOTE.get(), Alligators.ENTITY.get());
        // An ordinary fence is nothing to a kangaroo.
        tag.apply(GameFences.LEAPERS).add(Kangaroos.ENTITY.get());
        tag.apply(Tanning.HIDE_ANIMALS).add(Kangaroos.ENTITY.get());
        for (GardenBugs.Family family : GardenBugs.FAMILIES) {
            tag.apply(EntityTypeTags.ARTHROPOD).add(family.type().get());
        }
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Kangaroos live on the savanna and the red desert; koalas and gum trees in the savanna; wombats in its hills, and cooler
        // hills too; platypuses along rivers and in swamps.
        tag.apply(Kangaroos.SPAWNS_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA, Biomes.BADLANDS, Biomes.WOODED_BADLANDS,
                Biomes.DESERT);
        tag.apply(Kangaroos.RED_LIVE_IN).addTag(BiomeTags.IS_BADLANDS).add(Biomes.DESERT);
        tag.apply(EucalyptusTrees.GROW_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        tag.apply(Koalas.SPAWNS_IN).addTag(EucalyptusTrees.GROW_IN);
        tag.apply(Wombats.SPAWNS_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA, Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_FOREST);
        tag.apply(Platypuses.SPAWNS_IN).add(Biomes.RIVER, Biomes.SWAMP);
        tag.apply(GardenBugs.ORCHID_MANTISES_LIVE_IN).addTag(BiomeTags.IS_JUNGLE).add(Biomes.CHERRY_GROVE);
    }

    // --- Trees

    static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        var log = BlockStateProvider.simple(EucalyptusTrees.LOG.get());
        var leaves = BlockStateProvider.simple(EucalyptusTrees.LEAVES.get());
        // Tall and straight, bare most of the way up, with a round crown; or spreading, with a crown on every limb.
        context.register(EucalyptusTrees.TALL_TREE, new ConfiguredFeature<>(Feature.TREE, new TreeConfiguration.TreeConfigurationBuilder(log,
                new StraightTrunkPlacer(8, 3, 0), leaves, new BlobFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0), 3),
                new TwoLayersFeatureSize(1, 0, 1)).ignoreVines().build()));
        context.register(EucalyptusTrees.SPREADING_TREE, new ConfiguredFeature<>(Feature.TREE, new TreeConfiguration.TreeConfigurationBuilder(log,
                new FancyTrunkPlacer(8, 6, 0), leaves, new FancyFoliagePlacer(ConstantInt.of(2), ConstantInt.of(4), 4),
                new TwoLayersFeatureSize(0, 0, 0, OptionalInt.of(4))).ignoreVines().build()));
        var placed = context.lookup(Registries.PLACED_FEATURE);
        context.register(WILD_TREES, new ConfiguredFeature<>(Feature.RANDOM_SELECTOR, new RandomFeatureConfiguration(
                List.of(new WeightedPlacedFeature(placed.getOrThrow(SPREADING_TREE_CHECKED), 0.35F)), placed.getOrThrow(TALL_TREE_CHECKED))));
    }

    static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        var configured = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(TALL_TREE_CHECKED, new PlacedFeature(configured.getOrThrow(EucalyptusTrees.TALL_TREE),
                List.of(PlacementUtils.filteredByBlockSurvival(EucalyptusTrees.SAPLING.get()))));
        context.register(SPREADING_TREE_CHECKED, new PlacedFeature(configured.getOrThrow(EucalyptusTrees.SPREADING_TREE),
                List.of(PlacementUtils.filteredByBlockSurvival(EucalyptusTrees.SAPLING.get()))));
        // Four or five together, so that koalas feel at home.
        Holder<ConfiguredFeature<?, ?>> wild = configured.getOrThrow(WILD_TREES);
        context.register(WILD_TREES_PLACED, new PlacedFeature(wild, java.util.stream.Stream.concat(
                java.util.stream.Stream.of(RarityFilter.onAverageOnceEvery(WILD_TREES_RARITY)),
                VegetationPlacements.treePlacement(PlacementUtils.countExtra(4, 0.5F, 1)).stream()).toList()));
    }

    // --- Loot and values

    /** What a platypus turns up on the bottom: worms and crayfish mostly, stones, and now and then something shiny. */
    record ForageLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(Platypuses.FORAGE_LOOT, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Soils.EARTHWORM.get()).setWeight(30)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                    .add(LootItem.lootTableItem(FishTraps.RAW_CRAYFISH.get()).setWeight(22))
                    .add(LootItem.lootTableItem(Items.CLAY_BALL).setWeight(18)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .add(LootItem.lootTableItem(Items.FLINT).setWeight(10))
                    .add(LootItem.lootTableItem(Items.SEAGRASS).setWeight(8))
                    .add(LootItem.lootTableItem(Items.IRON_NUGGET).setWeight(6))
                    .add(LootItem.lootTableItem(Items.GOLD_NUGGET).setWeight(5))
                    .add(LootItem.lootTableItem(Items.EMERALD).setWeight(1))));
        }
    }

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables, DataMapProvider.Builder<FurnaceFuel, Item> fuels,
            DataMapProvider.Builder<Strippable, Block> strippables) {
        // Sprigs, leaves and saplings like any tree's; Wombat Cubes are as good as they look. Oil burns like the other pressed oils.
        compostables.add(EucalyptusTrees.SPRIG, new Compostable(0.3F), false);
        compostables.add(EucalyptusTrees.LEAVES_ITEM, new Compostable(0.3F), false);
        compostables.add(EucalyptusTrees.SAPLING_ITEM, new Compostable(0.3F), false);
        compostables.add(Wombats.CUBES_ITEM, new Compostable(0.65F), false);
        fuels.add(EucalyptusTrees.OIL, new FurnaceFuel(800), false);
        strippables.add(EucalyptusTrees.LOG, new Strippable(EucalyptusTrees.STRIPPED_LOG.get()), false);
        strippables.add(EucalyptusTrees.WOOD, new Strippable(EucalyptusTrees.STRIPPED_WOOD.get()), false);
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void marketValues(BiConsumer<Item, Integer> item) {
        item.accept(EucalyptusTrees.SPRIG.get(), 3);
        item.accept(EucalyptusTrees.OIL.get(), 25);
        item.accept(Wombats.CUBES_ITEM.get(), 6);
        GardenBugs.FAMILIES.forEach(family -> family.items().forEach(bug -> item.accept(bug.get(), 8)));
    }

    // --- Models

    static void models(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        private final net.neoforged.neoforge.client.model.generators.BlockStateProvider provider;

        Models(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            eucalyptus();
            wombatBurrow();
            platypusBurrow();
            wombatCubes();
            bugHotel();
            cricketCage();
            var items = provider.itemModels();
            for (var eggs : List.of(Kangaroos.SPAWN_EGGS, Koalas.SPAWN_EGGS, Wombats.SPAWN_EGGS, Platypuses.SPAWN_EGGS, GardenBugs.SPAWN_EGGS)) {
                eggs.forEach(egg -> items.withExistingParent(egg.getId().getPath(), provider.mcLoc("item/template_spawn_egg")));
            }
            items.basicItem(Kangaroos.RAW.get());
            items.basicItem(Kangaroos.STEAK.get());
            items.basicItem(EucalyptusTrees.SPRIG.get());
            items.basicItem(EucalyptusTrees.OIL.get());
            items.basicItem(Wombats.CUBES_ITEM.get());
            GardenBugs.FAMILIES.forEach(family -> family.items().forEach(bug -> items.basicItem(bug.get())));
        }

        private ResourceLocation block(String name) {
            return provider.modLoc("block/" + name);
        }

        private void eucalyptus() {
            var models = provider.models();
            provider.logBlock(EucalyptusTrees.LOG.get());
            provider.logBlock(EucalyptusTrees.STRIPPED_LOG.get());
            provider.axisBlock(EucalyptusTrees.WOOD.get(), block("eucalyptus_log"), block("eucalyptus_log"));
            provider.axisBlock(EucalyptusTrees.STRIPPED_WOOD.get(), block("stripped_eucalyptus_log"), block("stripped_eucalyptus_log"));
            for (var block : List.of(EucalyptusTrees.LOG, EucalyptusTrees.WOOD, EucalyptusTrees.STRIPPED_LOG, EucalyptusTrees.STRIPPED_WOOD)) {
                provider.simpleBlockItem(block.get(), models.getExistingFile(block(block.getId().getPath())));
            }
            ResourceLocation planks = block("eucalyptus_planks");
            provider.simpleBlockWithItem(EucalyptusTrees.PLANKS.get(), models.cubeAll("eucalyptus_planks", planks));
            provider.stairsBlock(EucalyptusTrees.STAIRS.get(), planks);
            provider.slabBlock(EucalyptusTrees.SLAB.get(), planks, planks);
            provider.fenceBlock(EucalyptusTrees.FENCE.get(), planks);
            provider.fenceGateBlock(EucalyptusTrees.FENCE_GATE.get(), planks);
            provider.simpleBlockItem(EucalyptusTrees.STAIRS.get(), models.getExistingFile(block("eucalyptus_stairs")));
            provider.simpleBlockItem(EucalyptusTrees.SLAB.get(), models.getExistingFile(block("eucalyptus_slab")));
            provider.simpleBlockItem(EucalyptusTrees.FENCE.get(), models.fenceInventory("eucalyptus_fence_inventory", planks));
            provider.simpleBlockItem(EucalyptusTrees.FENCE_GATE.get(), models.getExistingFile(block("eucalyptus_fence_gate")));
            provider.simpleBlockWithItem(EucalyptusTrees.LEAVES.get(), models.cubeAll("eucalyptus_leaves", block("eucalyptus_leaves")).renderType("cutout_mipped"));
            provider.simpleBlock(EucalyptusTrees.SAPLING.get(), models.cross("eucalyptus_sapling", block("eucalyptus_sapling")).renderType("cutout"));
            provider.simpleBlock(EucalyptusTrees.POTTED_SAPLING.get(), models.withExistingParent("potted_eucalyptus_sapling", provider.mcLoc("block/flower_pot_cross"))
                    .texture("plant", block("eucalyptus_sapling")).renderType("cutout"));
            provider.itemModels().withExistingParent("eucalyptus_sapling", provider.mcLoc("item/generated")).texture("layer0", block("eucalyptus_sapling"));
        }

        /** A block model with the textures {@code named} (name, then texture, in pairs), the first of them for its particles. */
        private BlockModelBuilder model(String name, String... named) {
            BlockModelBuilder model = provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", ResourceLocation.parse(named[1]));
            for (int i = 0; i < named.length; i += 2) {
                model.texture(named[i], ResourceLocation.parse(named[i + 1]));
            }
            return model;
        }

        private void facing(Block block, ModelFile model) {
            provider.getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(((int) state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(block, model);
        }

        /** Drawn a bit smaller than a whole block, to fit a slot or a hand. */
        private static void smaller(BlockModelBuilder model, float by) {
            model.transforms()
                    .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, 0.5F, 0).scale(0.625F * by).end()
                    .transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.25F * by).end()
                    .transform(ItemDisplayContext.FIXED).scale(0.5F * by).end()
                    .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5F, 0).scale(0.375F * by).end()
                    .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).scale(0.4F * by).end()
                    .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).scale(0.4F * by).end()
                    .end();
        }

        /**
         * The Wombat Burrow, facing north: a wide hump of red-brown earth under dry grass, a black hole in the front of it as wide as a
         * wombat, and the earth it threw out spread in front.
         */
        private void wombatBurrow() {
            BlockModelBuilder model = model("wombat_burrow", "earth", "reikosfarming:block/wombat_burrow_earth", "top", "reikosfarming:block/wombat_burrow_top",
                    "mouth", "reikosfarming:block/wombat_burrow_mouth", "root", "minecraft:block/oak_log");
            BearPredatorData.heap(model, -2, 0, 4, 18, 7, 18, "#earth", "#top");
            BearPredatorData.heap(model, 0, 7, 4, 16, 10, 16, "#earth", "#top");
            BearPredatorData.heap(model, 2, 10, 5, 14, 13, 15, "#earth", "#top");
            // The shoulders each side of the hole, and the lip over it.
            BearPredatorData.heap(model, -1, 0, 0, 3, 7, 4, "#earth", "#top");
            BearPredatorData.heap(model, 13, 0, 0, 17, 7, 4, "#earth", "#top");
            BearPredatorData.heap(model, 1, 8, 2, 15, 11, 5, "#earth", "#top");
            face(model, 3, 0, 3.8F, 13, 8, 4, "#mouth");
            // What it dug out.
            BearPredatorData.heap(model, 2, 0, -3, 14, 1, 4, "#earth", "#earth");
            BearPredatorData.heap(model, 4, 1, -2, 9, 2, 1, "#earth", "#earth");
            model.element().from(5, 6.2F, 2.4F).to(5.8F, 8.4F, 3.2F).allFaces((side, face) -> face.texture("#root")).end();
            model.element().from(10.4F, 5.4F, 2.2F).to(11.2F, 8.4F, 3).allFaces((side, face) -> face.texture("#root")).end();
            smaller(model, 0.8F);
            facing(Wombats.BURROW.get(), model);
        }

        /** The Platypus Burrow, facing north: a low hump of river mud with moss on it, a small round hole, and reeds growing round. */
        private void platypusBurrow() {
            BlockModelBuilder model = model("platypus_burrow", "earth", "reikosfarming:block/platypus_burrow_mud", "top", "reikosfarming:block/platypus_burrow_top",
                    "mouth", "reikosfarming:block/platypus_burrow_mouth", "reed", "minecraft:block/sugar_cane");
            BearPredatorData.heap(model, 0, 0, 4, 16, 4, 17, "#earth", "#top");
            BearPredatorData.heap(model, 1, 4, 4, 15, 7, 15, "#earth", "#top");
            BearPredatorData.heap(model, 3, 7, 5, 13, 9, 13, "#earth", "#top");
            BearPredatorData.heap(model, 1, 0, 1, 5, 5, 4, "#earth", "#top");
            BearPredatorData.heap(model, 11, 0, 1, 15, 5, 4, "#earth", "#top");
            BearPredatorData.heap(model, 4, 5, 2, 12, 7, 4, "#earth", "#top");
            face(model, 5, 0, 3.8F, 11, 5, 4, "#mouth");
            // A wet slide down to the water.
            BearPredatorData.heap(model, 5, 0, -2, 11, 0.6F, 4, "#earth", "#earth");
            // Reeds, crossed, at the back corners.
            reed(model, 2, 13);
            reed(model, 14, 12);
            model.renderType("cutout");
            smaller(model, 0.85F);
            facing(Platypuses.BURROW.get(), model);
        }

        /** The flat, dark back of a hole. */
        private static void face(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).face(Direction.NORTH).texture(texture).uvs(0, 0, 16, 16).end().end();
        }

        private static void reed(BlockModelBuilder model, float x, float z) {
            model.element().from(x - 4, 2, z).to(x + 4, 14, z).rotation().angle(45).axis(Direction.Axis.Y).origin(x, 8, z).end()
                    .face(Direction.NORTH).texture("#reed").uvs(4, 2, 12, 16).end()
                    .face(Direction.SOUTH).texture("#reed").uvs(4, 2, 12, 16).end().end();
            model.element().from(x, 2, z - 4).to(x, 14, z + 4).rotation().angle(45).axis(Direction.Axis.Y).origin(x, 8, z).end()
                    .face(Direction.EAST).texture("#reed").uvs(4, 2, 12, 16).end()
                    .face(Direction.WEST).texture("#reed").uvs(4, 2, 12, 16).end().end();
        }

        /** Wombat Cubes: one in the middle, then two and three side by side, and a fourth on top. Turned any way round. */
        private void wombatCubes() {
            float[][][] piles = {{{6, 0, 6}}, {{3, 0, 6}, {8, 0, 5}}, {{3, 0, 3.5F}, {8.5F, 0, 4}, {6, 0, 8.5F}},
                    {{3, 0, 3.5F}, {8.5F, 0, 4}, {6, 0, 8.5F}, {6, 4, 5.5F}}};
            BlockModelBuilder[] models = new BlockModelBuilder[WombatCubesBlock.MAX_CUBES];
            for (int i = 0; i < models.length; i++) {
                models[i] = model("wombat_cubes_" + (i + 1), "cube", "reikosfarming:block/wombat_cubes");
                int n = 0;
                for (float[] at : piles[i]) {
                    int u = n++ * 4;
                    models[i].element().from(at[0], at[1], at[2]).to(at[0] + 4, at[1] + 4, at[2] + 4)
                            .rotation().angle(n % 2 == 0 ? 22.5F : -22.5F).axis(Direction.Axis.Y).origin(at[0] + 2, at[1], at[2] + 2).end()
                            .allFaces((side, face) -> face.texture("#cube").uvs(u, side.ordinal() % 4 * 4, u + 4, side.ordinal() % 4 * 4 + 4)).end();
                }
            }
            provider.getVariantBuilder(Wombats.CUBES.get()).forAllStates(state -> ConfiguredModel.allYRotations(
                    models[state.getValue(WombatCubesBlock.CUBES) - 1], 0, false));
        }

        /** The Bug Hotel, facing north: a little house on short legs, its front in four rooms, each stuffed with something else. */
        private void bugHotel() {
            BlockModelBuilder model = model("bug_hotel", "wood", "minecraft:block/spruce_planks", "front", "reikosfarming:block/bug_hotel_front",
                    "roof", "reikosfarming:block/bug_hotel_roof", "post", "minecraft:block/stripped_oak_log");
            // The box, its front set back a little inside its frame.
            model.element().from(1, 1, 5).to(15, 11, 12).allFaces((side, face) -> {
                if (side == Direction.NORTH) {
                    face.texture("#front").uvs(0, 0, 16, 16);
                } else {
                    face.texture("#wood");
                }
            }).end();
            // The frame, and the shelf and post that make four rooms.
            bar(model, 0.5F, 0, 4, 2, 11, 12.5F, "#post");
            bar(model, 14, 0, 4, 15.5F, 11, 12.5F, "#post");
            bar(model, 2, 0.5F, 4, 14, 1.5F, 12, "#wood");
            bar(model, 2, 5.5F, 4.2F, 14, 6.5F, 5, "#wood");
            bar(model, 7.5F, 1.5F, 4.3F, 8.5F, 11, 5, "#wood");
            // Ends of bamboo and twigs, sticking out.
            for (float[] cane : new float[][] {{3, 7.4F}, {5.2F, 8.8F}, {3.2F, 9.6F}, {6, 7.2F}}) {
                bar(model, cane[0], cane[1], 4.1F, cane[0] + 0.8F, cane[1] + 0.8F, 5, "#post");
            }
            // The roof: eaves, then the slope in steps, up to a ridge.
            bar(model, -0.5F, 11, 2.5F, 16.5F, 12, 13.5F, "#roof");
            bar(model, 1.5F, 12, 2.7F, 14.5F, 13, 13.3F, "#roof");
            bar(model, 3.5F, 13, 2.9F, 12.5F, 14, 13.1F, "#roof");
            bar(model, 5.5F, 14, 3.1F, 10.5F, 15, 12.9F, "#roof");
            facing(GardenBugs.BUG_HOTEL.get(), model);
        }

        private static void bar(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            BearPredatorData.heap(model, x1, y1, z1, x2, y2, z2, texture, texture);
        }

        private void cricketCage() {
            ModelFile standing = cage("cricket_cage", 0);
            ModelFile hanging = cage("cricket_cage_hanging", 3);
            provider.getVariantBuilder(GardenBugs.CRICKET_CAGE.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(state.getValue(CricketCageBlock.HANGING) ? hanging : standing).build());
            provider.simpleBlockItem(GardenBugs.CRICKET_CAGE.get(), standing);
        }

        /** A little cage of split bamboo with a cricket in it, {@code up} from the floor; hung up, by a cord from what's above it. */
        private BlockModelBuilder cage(String name, float up) {
            BlockModelBuilder model = model(name, "cane", "reikosfarming:block/cricket_cage", "cricket", "reikosfarming:block/cricket_cage_cricket",
                    "cord", "minecraft:block/brown_wool");
            bar(model, 4, up, 4, 12, up + 1, 12, "#cane");
            bar(model, 4, up + 8, 4, 12, up + 9, 12, "#cane");
            bar(model, 5, up + 9, 5, 11, up + 10, 11, "#cane");
            for (float at = 4.2F; at < 12; at += 1.7F) {
                for (float[] post : new float[][] {{at, 4.2F}, {at, 11}, {4.2F, at}, {11, at}}) {
                    bar(model, post[0], up + 1, post[1], post[0] + 0.8F, up + 8, post[1] + 0.8F, "#cane");
                }
            }
            // The cricket: its body, its head, its folded legs and its feelers.
            bar(model, 7, up + 1.8F, 6.4F, 9, up + 3.6F, 10, "#cricket");
            bar(model, 7.1F, up + 2, 5.2F, 8.9F, up + 3.8F, 6.4F, "#cricket");
            bar(model, 6.2F, up + 1, 7.8F, 6.9F, up + 4.6F, 8.6F, "#cricket");
            bar(model, 9.1F, up + 1, 7.8F, 9.8F, up + 4.6F, 8.6F, "#cricket");
            bar(model, 7.3F, up + 3.8F, 5.4F, 7.6F, up + 6, 5.7F, "#cricket");
            bar(model, 8.4F, up + 3.8F, 5.4F, 8.7F, up + 6, 5.7F, "#cricket");
            if (up > 0) {
                bar(model, 7.5F, up + 10, 7.5F, 8.5F, 16, 8.5F, "#cord");
            } else {
                bar(model, 7, up + 10, 7.6F, 7.6F, up + 11.4F, 8.4F, "#cord");
                bar(model, 8.4F, up + 10, 7.6F, 9, up + 11.4F, 8.4F, "#cord");
                bar(model, 7, up + 11.4F, 7.6F, 9, up + 12, 8.4F, "#cord");
                smaller(model, 1.35F);
            }
            return model;
        }
    }
}
