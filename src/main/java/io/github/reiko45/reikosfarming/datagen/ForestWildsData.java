package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.asianforest.AsianForests;
import io.github.reiko45.reikosfarming.asianforest.GharialNestBlock;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigreptile.BigReptiles;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.den.MouthedDenBlock;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.hotspring.HotSprings;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.planter.HerbKind;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.raptor.Raptors;
import io.github.reiko45.reikosfarming.river.RiverLife;
import io.github.reiko45.reikosfarming.rootcrop.RootCrop;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.southwilds.SouthWilds;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.steppe.Steppes;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.warmfish.WarmWaterFish;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Recipes, tags, loot, models and spawns for the animals of the Asian forests ({@link AsianForests}) with their hot springs
 * ({@link HotSprings}), and those of the South American wilds ({@link SouthWilds}). Kept apart from the providers so they stay readable; they
 * call the methods here. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class ForestWildsData extends RecipeProvider {
    /** A hot spring turns up in about one chunk in this many of the snow, less wherever the ground isn't level enough. */
    private static final int HOT_SPRING_RARITY = 16;

    private static final ResourceKey<ConfiguredFeature<?, ?>> HOT_SPRING = ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("hot_spring"));
    private static final ResourceKey<PlacedFeature> HOT_SPRING_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("hot_spring"));

    /** The animals that aren't game: they leave nothing. A peccary's as good to eat as a wild boar. */
    static final List<DeferredHolder<EntityType<?>, ? extends EntityType<?>>> EMPTY_HANDED = List.of(AsianForests.GIBBON, AsianForests.SUN_BEAR,
            AsianForests.GHARIAL, AsianForests.SNOW_MONKEY, SouthWilds.COATI, SouthWilds.MARA, SouthWilds.GIANT_OTTER);

    private ForestWildsData() {
        super(null, null);
    }

    static Stream<EntityType<?>> animals() {
        return Stream.concat(EMPTY_HANDED.stream().map(DeferredHolder::get), Stream.of(SouthWilds.PECCARY.get()));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Hot Spring Vent of your own: something hot, with the crust of a spring round it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, HotSprings.VENT_ITEM.get())
                .pattern(" S ")
                .pattern("SMS")
                .pattern(" S ")
                .define('S', HotSprings.SINTER_ITEM.get())
                .define('M', Items.MAGMA_BLOCK)
                .unlockedBy("has_spring_sinter", has(HotSprings.SINTER_ITEM.get()))
                .save(output);
        Item sinter = HotSprings.SINTER_ITEM.get();
        stairBuilder(HotSprings.SINTER_STAIRS_ITEM.get(), Ingredient.of(sinter)).unlockedBy("has_spring_sinter", has(sinter)).save(output);
        slab(output, RecipeCategory.BUILDING_BLOCKS, HotSprings.SINTER_SLAB_ITEM.get(), sinter);
        cut(output, HotSprings.SINTER_STAIRS_ITEM.get(), 1);
        cut(output, HotSprings.SINTER_SLAB_ITEM.get(), 2);
        // A Mara Den: maras like to dig it where the grass is short, and leave the tufts lying about.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SouthWilds.MARA_DEN_ITEM.get())
                .pattern("DDD")
                .pattern("DGD")
                .define('D', ItemTags.DIRT)
                .define('G', Items.SHORT_GRASS)
                .unlockedBy("has_short_grass", has(Items.SHORT_GRASS))
                .save(output);
    }

    private static void cut(RecipeOutput output, Item result, int count) {
        Item sinter = HotSprings.SINTER_ITEM.get();
        SingleItemRecipeBuilder.stonecutting(Ingredient.of(sinter), RecipeCategory.BUILDING_BLOCKS, result, count)
                .unlockedBy("has_spring_sinter", has(sinter))
                .save(output, ReikosFarming.id(getConversionRecipeName(result, sinter) + "_stonecutting"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        tag.apply(HotSprings.EGGS).addTag(Tags.Items.EGGS);
        tag.apply(AsianForests.GIBBON_FOOD).addTag(Jungles.FRUIT);
        // Any honey, on the comb or off it.
        tag.apply(AsianForests.SUN_BEAR_HONEY).addTag(Meadows.HONEY_BOTTLES).add(Items.HONEY_BOTTLE, Items.HONEYCOMB, Items.HONEYCOMB_BLOCK);
        tag.apply(AsianForests.SUN_BEAR_FOOD).addTag(AsianForests.SUN_BEAR_HONEY).addTag(Jungles.FRUIT).add(Rainforest.TERMITES.get(), Soils.EARTHWORM.get());
        tag.apply(AsianForests.GHARIAL_FOOD).addTag(Shores.FISH);
        // Roots with the earth on: the ones grown here, and any other mod's by their common names.
        var roots = tag.apply(AsianForests.SNOW_MONKEY_WASHES).addTag(Tags.Items.CROPS_POTATO).addTag(Tags.Items.CROPS_CARROT).addTag(Tags.Items.CROPS_BEETROOT);
        for (RootCrop root : RootCrop.values()) {
            roots.addTag(root.cropTag());
        }
        for (String root : List.of("sweetpotato", "sweet_potato", "radish", "turnip", "rutabaga", "parsnip", "cassava", "taro", "jicama", "kohlrabi")) {
            roots.addOptionalTag(common("crops/" + root));
        }
        tag.apply(AsianForests.SNOW_MONKEY_FOOD).addTag(AsianForests.SNOW_MONKEY_WASHES).addTag(Jungles.FRUIT).addTag(Squirrels.FOOD);
        tag.apply(SouthWilds.COATI_FOOD).addTag(Jungles.FRUIT).add(Soils.EARTHWORM.get(), Rainforest.TERMITES.get(), Items.EGG);
        tag.apply(SouthWilds.COATI_RUBS).addTag(HerbKind.MINT.cropTag());
        tag.apply(SouthWilds.PECCARY_FOOD).addTag(Tags.Items.CROPS_POTATO).addTag(Tags.Items.CROPS_CARROT).addTag(Tags.Items.CROPS_BEETROOT).addTag(Squirrels.FOOD)
                .add(Items.CACTUS, Items.APPLE, Items.MELON_SLICE);
        tag.apply(SouthWilds.MARA_FOOD).add(Items.WHEAT, Items.SHORT_GRASS, Items.TALL_GRASS, Items.FERN, Items.DANDELION, Items.CARROT,
                Steppes.FEATHER_GRASS_ITEM.get());
        tag.apply(SouthWilds.GIANT_OTTER_FOOD).addTag(Shores.FISH).add(FishTraps.RAW_CRAYFISH.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(HotSprings.ONSEN_EGG.get());
        tag.apply(ItemTags.STAIRS).add(HotSprings.SINTER_STAIRS_ITEM.get());
        tag.apply(ItemTags.SLABS).add(HotSprings.SINTER_SLAB_ITEM.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Leaves and branches, and whatever a gibbon would take for one in somebody's garden.
        tag.apply(AsianForests.GIBBON_HOLDS).addTag(BlockTags.LEAVES).addTag(BlockTags.LOGS).addTag(BlockTags.WOODEN_FENCES).addTag(BlockTags.WOODEN_SLABS)
                .add(Blocks.CHAIN, Blocks.IRON_BARS, Blocks.BAMBOO_BLOCK, Blocks.STRIPPED_BAMBOO_BLOCK);
        tag.apply(AsianForests.GHARIAL_NEST_GROUND).addTag(BlockTags.SAND).add(Blocks.GRAVEL, Blocks.CLAY, Blocks.MUD);
        tag.apply(SouthWilds.MARA_GRAZES).add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN);
        tag.apply(SouthWilds.MARA_DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL, Blocks.SAND, Blocks.RED_SAND);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(AsianForests.GHARIAL_NEST.get(), SouthWilds.MARA_DEN.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(HotSprings.VENT.get(), HotSprings.SINTER.get(), HotSprings.SINTER_STAIRS.get(), HotSprings.SINTER_SLAB.get());
        tag.apply(BlockTags.STAIRS).add(HotSprings.SINTER_STAIRS.get());
        tag.apply(BlockTags.SLABS).add(HotSprings.SINTER_SLAB.get());
        // A vent warms whoever's beside it, and a pond with fish from warm waters in it.
        tag.apply(Knitting.WARMING_BLOCKS).add(HotSprings.VENT.get());
        tag.apply(WarmWaterFish.POND_HEATERS).add(HotSprings.VENT.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> gibbon = AsianForests.GIBBON.get();
        EntityType<?> sunBear = AsianForests.SUN_BEAR.get();
        EntityType<?> gharial = AsianForests.GHARIAL.get();
        EntityType<?> snowMonkey = AsianForests.SNOW_MONKEY.get();
        EntityType<?> coati = SouthWilds.COATI.get();
        EntityType<?> peccary = SouthWilds.PECCARY.get();
        EntityType<?> mara = SouthWilds.MARA.get();
        EntityType<?> giantOtter = SouthWilds.GIANT_OTTER.get();
        EntityType<?>[] cats = {BigCats.LION.get(), BigCats.TIGER.get(), BigCats.LEOPARD.get(), BigCats.COUGAR.get(), Rainforest.JAGUAR.get()};

        // Peccaries and maras are what the cats of the Americas live on; crocodiles and dragons aren't particular.
        tag.apply(BigCats.PREY).add(peccary, mara);
        tag.apply(Rainforest.JAGUAR_PREY).add(coati);
        tag.apply(Predators.YOUNG_PREY).add(peccary, mara);
        tag.apply(Plains.CROCODILE_PREY).add(peccary, mara);
        tag.apply(BigReptiles.KOMODO_DRAGON_PREY).add(peccary, mara);
        // A sun bear goes up a tree from tigers, coatis from whatever climbs less well than they do, and mara pups down their den.
        tag.apply(AsianForests.SUN_BEAR_THREATS).add(cats).add(EntityType.WOLF, Bears.GRIZZLY_BEAR.get(), Bears.BLACK_BEAR.get(), BigReptiles.KOMODO_DRAGON.get());
        tag.apply(SouthWilds.COATI_THREATS).add(cats).add(EntityType.WOLF, EntityType.OCELOT, FarmDogs.ENTITY.get(), Predators.COYOTE.get(), Predators.BOBCAT.get(),
                Raptors.EAGLE.get(), Alligators.ENTITY.get());
        tag.apply(SouthWilds.MARA_THREATS).add(cats).add(EntityType.WOLF, EntityType.FOX, Predators.COYOTE.get(), Predators.BOBCAT.get(), Raptors.EAGLE.get(),
                EntityType.SPIDER).addTag(EntityTypeTags.UNDEAD);
        // Whatever's dangerous in the water is none of it welcome.
        tag.apply(SouthWilds.GIANT_OTTERS_MOB).add(Alligators.ENTITY.get(), Plains.CROCODILE.get(), RiverLife.PIRANHA.get(), RiverLife.ELECTRIC_EEL.get(),
                EntityType.DROWNED);
        tag.apply(RiverLife.PIRANHAS_LEAVE).add(gharial, giantOtter);
        tag.apply(RiverLife.EELS_FEAR).add(gharial, giantOtter);
        tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(gharial);
        tag.apply(Bears.SPRAY_REPELS).add(sunBear, gharial, snowMonkey, peccary, giantOtter);
        tag.apply(Composting.MAKES_MANURE).add(sunBear, peccary);
        // Gloves were made of it: there's no softer pigskin than a peccary's.
        tag.apply(Tanning.HIDE_ANIMALS).add(peccary);
        tag.apply(RangeGame.SALT_LICK_VISITORS).add(peccary, mara);
        // Small enough for a Wicker Carrier.
        tag.apply(MiniAnimals.CARRIABLE).add(gibbon, snowMonkey, coati, mara);
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Gibbons need branches that meet; sun bears go anywhere there are trees and bees; gharials keep to rivers with sand along them.
        tag.apply(AsianForests.GIBBONS_SPAWN_IN).add(Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE);
        tag.apply(AsianForests.SUN_BEARS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE);
        tag.apply(AsianForests.GHARIALS_SPAWN_IN).add(Biomes.RIVER, Biomes.MANGROVE_SWAMP, Biomes.BAMBOO_JUNGLE);
        // Where there's snow in the winter, and cherry blossom in the spring.
        tag.apply(AsianForests.SNOW_MONKEYS_SPAWN_IN).add(Biomes.SNOWY_TAIGA, Biomes.GROVE, Biomes.CHERRY_GROVE);
        tag.apply(HotSprings.FOUND_IN).add(Biomes.SNOWY_TAIGA, Biomes.GROVE, Biomes.SNOWY_SLOPES, Biomes.SNOWY_PLAINS, Biomes.CHERRY_GROVE);
        tag.apply(SouthWilds.COATIS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).add(Biomes.WOODED_BADLANDS);
        tag.apply(SouthWilds.PECCARIES_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).add(Biomes.DESERT, Biomes.BADLANDS, Biomes.WOODED_BADLANDS);
        tag.apply(SouthWilds.MARAS_SPAWN_IN).add(Biomes.PLAINS, Biomes.WINDSWEPT_SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_HILLS);
        tag.apply(SouthWilds.GIANT_OTTERS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).add(Biomes.MANGROVE_SWAMP, Biomes.RIVER);
    }

    // --- Loot and values

    private static LootPool.Builder one(LootPool.Builder pool, int weight, ItemLike item, int most) {
        return pool.add(LootItem.lootTableItem(item).setWeight(weight).apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, most))));
    }

    /** What a gibbon brings down from the treetops, and what a coati digs up. */
    record GiftLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            LootPool.Builder fruit = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
            one(fruit, 24, Items.COCOA_BEANS, 3);
            one(fruit, 18, Items.APPLE, 1);
            one(fruit, 16, Items.GLOW_BERRIES, 3);
            one(fruit, 16, Items.SWEET_BERRIES, 3);
            one(fruit, 12, Items.MELON_SLICE, 2);
            one(fruit, 6, Rainforest.BROMELIAD_ITEM.get(), 1);
            one(fruit, 5, Items.JUNGLE_SAPLING, 1);
            one(fruit, 2, Items.CHORUS_FRUIT, 1);
            one(fruit, 1, Items.GOLDEN_APPLE, 1);
            output.accept(AsianForests.GIBBON_FRUIT_LOOT, LootTable.lootTable().withPool(fruit));

            LootPool.Builder earth = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
            one(earth, 22, Soils.EARTHWORM.get(), 3);
            one(earth, 14, Rainforest.TERMITES.get(), 2);
            one(earth, 12, Items.POTATO, 2);
            one(earth, 12, Items.BONE, 1);
            one(earth, 8, Items.CLAY_BALL, 3);
            one(earth, 8, Items.FLINT, 1);
            one(earth, 6, Items.GOLD_NUGGET, 4);
            one(earth, 5, Items.TURTLE_EGG, 1);
            one(earth, 3, Items.EMERALD, 1);
            one(earth, 2, Items.ARCHER_POTTERY_SHERD, 1);
            one(earth, 1, Items.SNIFFER_EGG, 1);
            output.accept(SouthWilds.COATI_DIG_LOOT, LootTable.lootTable().withPool(earth));
        }
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(HotSprings.ONSEN_EGG.get(), 14);
    }

    // --- The wild: hot springs and spawns

    static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(HOT_SPRING, new ConfiguredFeature<>(HotSprings.SPRING_FEATURE.get(), FeatureConfiguration.NONE));
    }

    static void placed(BootstrapContext<PlacedFeature> context, HolderGetter<ConfiguredFeature<?, ?>> configured) {
        context.register(HOT_SPRING_PLACED, new PlacedFeature(configured.getOrThrow(HOT_SPRING), List.of(
                RarityFilter.onAverageOnceEvery(HOT_SPRING_RARITY), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.WORLD_SURFACE_WG), BiomeFilter.biome())));
    }

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, HolderGetter<PlacedFeature> placed) {
        context.register(SafariData.modifier("hot_springs"), new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(HotSprings.FOUND_IN),
                HolderSet.direct(placed.getOrThrow(HOT_SPRING_PLACED)), GenerationStep.Decoration.LAKES));
        SafariData.spawns(context, biomes, "gibbon_spawns", AsianForests.GIBBONS_SPAWN_IN, AsianForests.GIBBON.get(), 7, 2, 4);
        SafariData.spawns(context, biomes, "sun_bear_spawns", AsianForests.SUN_BEARS_SPAWN_IN, AsianForests.SUN_BEAR.get(), 4, 1, 1);
        SafariData.spawns(context, biomes, "gharial_spawns", AsianForests.GHARIALS_SPAWN_IN, AsianForests.GHARIAL.get(), 9, 1, 3);
        SafariData.spawns(context, biomes, "snow_monkey_spawns", AsianForests.SNOW_MONKEYS_SPAWN_IN, AsianForests.SNOW_MONKEY.get(), 6, 4, 6);
        SafariData.spawns(context, biomes, "coati_spawns", SouthWilds.COATIS_SPAWN_IN, SouthWilds.COATI.get(), 6, 3, 6);
        SafariData.spawns(context, biomes, "peccary_spawns", SouthWilds.PECCARIES_SPAWN_IN, SouthWilds.PECCARY.get(), 5, 4, 6);
        SafariData.spawns(context, biomes, "mara_spawns", SouthWilds.MARAS_SPAWN_IN, SouthWilds.MARA.get(), 4, 2, 4);
        SafariData.spawns(context, biomes, "giant_otter_spawns", SouthWilds.GIANT_OTTERS_SPAWN_IN, SouthWilds.GIANT_OTTER.get(), 6, 3, 5);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        ResourceLocation sinter = provider.modLoc("block/spring_sinter");
        provider.simpleBlockWithItem(HotSprings.SINTER.get(), provider.cubeAll(HotSprings.SINTER.get()));
        provider.stairsBlock(HotSprings.SINTER_STAIRS.get(), sinter);
        provider.slabBlock(HotSprings.SINTER_SLAB.get(), sinter, sinter);
        provider.simpleBlockItem(HotSprings.SINTER_STAIRS.get(), new ModelFile.UncheckedModelFile(provider.modLoc("block/spring_sinter_stairs")));
        provider.simpleBlockItem(HotSprings.SINTER_SLAB.get(), new ModelFile.UncheckedModelFile(provider.modLoc("block/spring_sinter_slab")));
        provider.simpleBlockWithItem(HotSprings.VENT.get(), vent(provider));
        items.basicItem(HotSprings.ONSEN_EGG.get());

        ModelFile laid = nest(provider, "gharial_nest", 0);
        ModelFile sunk = nest(provider, "gharial_nest_sunk", 1);
        ModelFile open = nest(provider, "gharial_nest_hatching", 2);
        provider.getVariantBuilder(AsianForests.GHARIAL_NEST.get()).forAllStates(state -> ConfiguredModel.allYRotations(switch (state.getValue(GharialNestBlock.HATCH)) {
            case 0 -> laid;
            case 1 -> sunk;
            default -> open;
        }, 0, false));

        ModelFile den = den(provider);
        provider.getVariantBuilder(SouthWilds.MARA_DEN.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(den)
                .rotationY(((int) state.getValue(MouthedDenBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.simpleBlockItem(SouthWilds.MARA_DEN.get(), den);

        Stream.concat(AsianForests.SPAWN_EGGS.stream(), SouthWilds.SPAWN_EGGS.stream()).forEach(egg ->
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
    }

    /** The Hot Spring Vent: terraces of crust stepping up to a throat with the water glowing blue in it. */
    private static ModelFile vent(BlockStateProvider provider) {
        BlockModelBuilder model = provider.models().getBuilder("hot_spring_vent")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/spring_sinter"))
                .texture("side", provider.modLoc("block/hot_spring_vent_side"))
                .texture("top", provider.modLoc("block/hot_spring_vent_top"))
                .texture("throat", provider.modLoc("block/hot_spring_vent_throat"))
                .texture("bottom", provider.modLoc("block/spring_sinter"));
        model.element().from(0, 0, 0).to(16, 13, 16).allFaces((face, side) -> side.texture(face == Direction.UP ? "#top" : face == Direction.DOWN ? "#bottom" : "#side")
                .uvs(0, face.getAxis() == Direction.Axis.Y ? 0 : 3, 16, 16).cullface(face == Direction.UP ? null : face)).end();
        // The rim of the throat, uneven all the way round.
        BearPredatorData.heap(model, 3, 13, 3, 13, 15, 5, "#side", "#top");
        BearPredatorData.heap(model, 3, 13, 11, 13, 14.5F, 13, "#side", "#top");
        BearPredatorData.heap(model, 3, 13, 5, 5, 14.5F, 11, "#side", "#top");
        BearPredatorData.heap(model, 11, 13, 5, 13, 16, 11, "#side", "#top");
        model.element().from(5, 13, 5).to(11, 13.1F, 11).face(Direction.UP).texture("#throat").uvs(0, 0, 16, 16).emissivity(8, 0).end().end();
        return model;
    }

    /** Eggs under a heap of sand: smooth at first, sunk in the middle, then broken open with the hatchlings on their way out. */
    private static ModelFile nest(BlockStateProvider provider, String name, int stage) {
        BlockModelBuilder model = provider.models().getBuilder(name).renderType("cutout")
                .texture("particle", provider.mcLoc("block/sand"))
                .texture("sand", provider.modLoc("block/gharial_nest"))
                .texture("egg", provider.modLoc("block/gharial_nest_egg"));
        BearPredatorData.heap(model, 1, 0, 1, 15, 1.5F, 15, "#sand", "#sand");
        BearPredatorData.heap(model, 2.5F, 1.5F, 2.5F, 13.5F, 3, 13.5F, "#sand", "#sand");
        if (stage == 0) {
            BearPredatorData.heap(model, 4, 3, 4, 12, 4.4F, 12.5F, "#sand", "#sand");
            BearPredatorData.heap(model, 5.5F, 4.4F, 5.5F, 10, 5, 10.5F, "#sand", "#sand");
            return model;
        }
        // Sunk in the middle: a ring of sand with the eggs down in it.
        BearPredatorData.heap(model, 4, 3, 4, 12, 4.2F, 5.5F, "#sand", "#sand");
        BearPredatorData.heap(model, 4, 3, 10.5F, 12, 4, 12, "#sand", "#sand");
        BearPredatorData.heap(model, 4, 3, 5.5F, 5.5F, 4.4F, 10.5F, "#sand", "#sand");
        BearPredatorData.heap(model, 10.5F, 3, 5.5F, 12, 3.8F, 10.5F, "#sand", "#sand");
        egg(model, 6, 5.8F, stage == 1 ? 1.6F : 2.6F);
        egg(model, 8.2F, 7.4F, stage == 1 ? 1.4F : 2.4F);
        if (stage == 2) {
            egg(model, 5.8F, 8.2F, 2.2F);
            egg(model, 8.0F, 5.6F, 2.8F);
        }
        return model;
    }

    private static void egg(BlockModelBuilder model, float x, float z, float y) {
        model.element().from(x, y, z).to(x + 2, y + 1.9F, z + 2.6F).allFaces((face, side) -> side.texture("#egg").uvs(0, 0, 8, 8)).end();
    }

    /** The Mara Den, facing north: a low bank with a hole in it just big enough for a pup, and a doorstep of trodden earth. */
    private static ModelFile den(BlockStateProvider provider) {
        BlockModelBuilder model = provider.models().getBuilder("mara_den")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/mara_den_earth"))
                .texture("earth", provider.modLoc("block/mara_den_earth"))
                .texture("top", provider.modLoc("block/mara_den_top"))
                .texture("mouth", provider.modLoc("block/mara_den_mouth"));
        BearPredatorData.heap(model, 0, 0, 5, 16, 3, 16, "#earth", "#top");
        BearPredatorData.heap(model, 1, 3, 5, 15, 6, 15, "#earth", "#top");
        BearPredatorData.heap(model, 3, 6, 5.5F, 13, 8, 12, "#earth", "#top");
        BearPredatorData.heap(model, 0, 0, 2, 4, 5, 5, "#earth", "#top");
        BearPredatorData.heap(model, 12, 0, 1, 16, 4, 5, "#earth", "#top");
        BearPredatorData.heap(model, 3, 7, 3.6F, 13, 8.4F, 5.5F, "#earth", "#top");
        model.element().from(4, 0, 4.8F).to(12, 7, 5).face(Direction.NORTH).texture("#mouth").uvs(0, 0, 16, 16).end().end();
        BearPredatorData.heap(model, 2, 0, -2, 14, 0.8F, 5, "#earth", "#earth");
        BearPredatorData.heap(model, 4, 0, -5, 11, 0.5F, -2, "#earth", "#earth");
        AustralianBugData.smaller(model, 0.85F);
        return model;
    }
}
