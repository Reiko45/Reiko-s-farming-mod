package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.arctic.OwlHummockBlock;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mill.MillingRecipe;
import io.github.reiko45.reikosfarming.penguin.Penguins;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.reef.JellyfishEntity;
import io.github.reiko45.reikosfarming.reef.JellyfishLampBlock;
import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.reef.TidePoolBlock;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.seal.Seals;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.smallhunter.SmallHunters;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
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
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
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
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Recipes, tags, loot, spawns and models for the arctic animals ({@link ArcticLife}: walruses, narwhals, belugas, arctic hares and
 * snowy owls) and the life of reefs and tide pools ({@link ReefLife}: octopuses, jellyfish, stingrays, starfish and hermit crabs). Kept
 * apart from the providers so they stay readable; they call its methods. (It's a recipe provider only to share its helpers; it's never
 * run on its own.)
 */
final class ArcticReefData extends RecipeProvider {
    /** What leaves nothing behind (snowy owls and octopuses drop what they're carrying). */
    static final List<Supplier<? extends EntityType<?>>> EMPTY_HANDED = List.of(ArcticLife.WALRUS, ArcticLife.NARWHAL, ArcticLife.BELUGA, ReefLife.STINGRAY,
            ReefLife.STARFISH, ReefLife.HERMIT_CRAB);
    private static final ResourceKey<ConfiguredFeature<?, ?>> TIDE_POOLS = ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("tide_pool"));
    private static final ResourceKey<PlacedFeature> TIDE_POOLS_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("tide_pool"));
    /** Tide pools are tried for in one chunk of shore in this many: most spots turn out too steep, or too near the water. */
    private static final int TIDE_POOL_RARITY = 2;

    private ArcticReefData() {
        super(null, null);
    }

    /** Every one of them, for the loot tables. */
    static Stream<EntityType<?>> types() {
        return Stream.concat(EMPTY_HANDED.stream(), Stream.of(ArcticLife.ARCTIC_HARE, ArcticLife.SNOWY_OWL, ReefLife.OCTOPUS, ReefLife.JELLYFISH)).map(Supplier::get);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // An Alicorn Cup: a tusk tip hollowed out, bound with gold, on a gold foot.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ArcticLife.ALICORN_CUP.get())
                .pattern("NTN")
                .pattern(" G ")
                .define('N', Tags.Items.NUGGETS_GOLD)
                .define('T', ArcticLife.TUSK_TIP.get())
                .define('G', Tags.Items.INGOTS_GOLD)
                .unlockedBy("has_narwhal_tusk_tip", has(ArcticLife.TUSK_TIP.get()))
                .save(output);
        // An Owl Hummock: a mound of earth with moss over it, and a scrape in the top lined with a feather.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ArcticLife.OWL_HUMMOCK_ITEM.get())
                .pattern("MFM")
                .pattern("DDD")
                .define('M', Items.MOSS_CARPET)
                .define('F', Tags.Items.FEATHERS)
                .define('D', ItemTags.DIRT)
                .unlockedBy("has_moss_carpet", has(Items.MOSS_CARPET))
                .unlockedBy("has_feather", has(Tags.Items.FEATHERS))
                .save(output);
        // An Octopus Pot: a big-bellied clay pot, with string round its neck to haul it up by.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ReefLife.OCTOPUS_POT_ITEM.get())
                .pattern("BSB")
                .pattern("B B")
                .pattern("BBB")
                .define('B', Tags.Items.BRICKS_NORMAL)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_brick", has(Tags.Items.BRICKS_NORMAL))
                .save(output);
        // A Jellyfish Lamp: a tall glass between two copper caps.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ReefLife.JELLYFISH_LAMP_ITEM.get())
                .pattern(" C ")
                .pattern("GGG")
                .pattern("CCC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS_CHEAP)
                .unlockedBy("has_jellyfish_bucket", has(ReefLife.JELLYFISH_BUCKET.get()))
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);
        // Tide Pools: a basin of cobbles with sand and weed in it. It fills itself.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ReefLife.TIDE_POOL_ITEM.get(), 4)
                .pattern("CWC")
                .pattern("CSC")
                .pattern("CCC")
                .define('C', Tags.Items.COBBLESTONES_NORMAL)
                .define('W', Ingredient.of(Items.SEAGRASS, Items.KELP))
                .define('S', ItemTags.SAND)
                .unlockedBy("has_seagrass", has(Items.SEAGRASS))
                .unlockedBy("has_kelp", has(Items.KELP))
                .save(output);
        // A Shell Wind Chime: shells on strings, hung from a stick.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ReefLife.SHELL_WIND_CHIME_ITEM.get())
                .pattern(" T ")
                .pattern("SSS")
                .pattern("HHH")
                .define('T', Tags.Items.RODS_WOODEN)
                .define('S', Tags.Items.STRINGS)
                .define('H', ReefLife.SEA_SHELLS)
                .unlockedBy("has_sea_shell", has(ReefLife.SEA_SHELLS))
                .save(output);
        // A Stingray Spine poisons a quiver of arrows.
        ItemStack poisoned = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.POISON).copyWithCount(8);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, poisoned)
                .pattern("AAA")
                .pattern("ASA")
                .pattern("AAA")
                .define('A', Items.ARROW)
                .define('S', ReefLife.STINGRAY_SPINE.get())
                .unlockedBy("has_stingray_spine", has(ReefLife.STINGRAY_SPINE.get()))
                .save(output, ReikosFarming.id("poison_arrows_from_stingray_spine"));
        // Seashells are lime, like oysters': crushed by hand, two to one, or a shell apiece in the Grain Mill.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, SoilAcidity.GARDEN_LIME.get())
                .requires(Ingredient.of(ReefLife.SEA_SHELLS), 2)
                .unlockedBy("has_sea_shell", has(ReefLife.SEA_SHELLS))
                .save(output, ReikosFarming.id("garden_lime_from_sea_shells"));
        output.accept(ReikosFarming.id("milling/garden_lime_from_sea_shells"),
                new MillingRecipe(Ingredient.of(ReefLife.SEA_SHELLS), 1, new ItemStack(SoilAcidity.GARDEN_LIME.get())), null);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Walruses live on shellfish, and don't turn up their noses at a fish.
        tag.apply(ArcticLife.WALRUS_FOOD).addTag(Shellfish.SHELLFISH).addTag(Shores.FISH);
        tag.apply(ArcticLife.HARE_FOOD).add(Items.SWEET_BERRIES, Items.CARROT, Items.SHORT_GRASS, Items.FERN, Items.MOSS_CARPET, Items.DANDELION);
        tag.apply(ArcticLife.OWL_FOOD).add(Items.RABBIT, Items.CHICKEN);
        // An octopus likes anything with a shell to pull open; a stingray, anything with a shell to crush; a hermit crab, anything.
        tag.apply(ReefLife.OCTOPUS_FOOD).addTag(Shellfish.SHELLFISH).add(FishTraps.RAW_CRAYFISH.get());
        tag.apply(ReefLife.STINGRAY_FOOD).addTag(Shellfish.SHELLFISH).add(FishTraps.RAW_CRAYFISH.get());
        tag.apply(ReefLife.HERMIT_CRAB_FOOD).addTag(Shores.FISH).add(Items.APPLE, Items.MELON_SLICE, Items.SWEET_BERRIES, Items.CARROT, Items.POTATO, Items.BREAD,
                Items.KELP, Items.DRIED_KELP, Items.SEAGRASS, Items.COOKED_COD, Items.COOKED_SALMON, Items.ROTTEN_FLESH);
        // The conch isn't among the shells to craft with: it's an instrument.
        tag.apply(ReefLife.SEA_SHELLS).add(ReefLife.TURBAN_SHELL.get(), ReefLife.WHELK_SHELL.get(), ReefLife.MOON_SHELL.get());
        tag.apply(ReefLife.STARFISHES).add(ReefLife.STARFISH_ITEMS.stream().map(item -> (Item) item.get()).toArray(Item[]::new));
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(ArcticLife.WALRUS_DIGS).addTag(BlockTags.SAND).add(Blocks.GRAVEL, Blocks.CLAY, Blocks.MUD, Blocks.DIRT);
        tag.apply(ArcticLife.SNOWFIELD).add(Blocks.GRASS_BLOCK, Blocks.SNOW_BLOCK, Blocks.ICE, Blocks.PACKED_ICE, Blocks.DIRT, Blocks.GRAVEL, Blocks.STONE, Blocks.SAND);
        tag.apply(ReefLife.STINGRAY_DIGS).addTag(BlockTags.SAND).add(Blocks.GRAVEL, Blocks.CLAY, Blocks.MUD);
        // Not suspicious sand, that may have something in it.
        tag.apply(ReefLife.TIDE_POOLS_IN).add(Blocks.SAND, Blocks.SANDSTONE, Blocks.STONE, Blocks.GRAVEL, Blocks.ANDESITE, Blocks.DIORITE, Blocks.GRANITE);
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(ReefLife.OCTOPUS_POT.get(), ReefLife.JELLYFISH_LAMP.get(), ReefLife.TIDE_POOL.get());
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(ArcticLife.OWL_HUMMOCK.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(ReefLife.SHELL_WIND_CHIME.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // Narwhals and belugas come up to breathe on their own time, never because they're drowning.
        for (var swimmer : List.of(ArcticLife.NARWHAL, ArcticLife.BELUGA, ReefLife.OCTOPUS, ReefLife.JELLYFISH, ReefLife.STINGRAY, ReefLife.STARFISH)) {
            tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(swimmer.get());
            tag.apply(EntityTypeTags.AQUATIC).add(swimmer.get());
        }
        tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(ReefLife.HERMIT_CRAB.get());
        tag.apply(EntityTypeTags.ARTHROPOD).add(ReefLife.HERMIT_CRAB.get());
        // The cold's nothing to any of the arctic animals, and a hare's feet are as good as snowshoes.
        tag.apply(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES).add(ArcticLife.WALRUS.get(), ArcticLife.NARWHAL.get(), ArcticLife.BELUGA.get(),
                ArcticLife.ARCTIC_HARE.get(), ArcticLife.SNOWY_OWL.get());
        tag.apply(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS).add(ArcticLife.ARCTIC_HARE.get(), ArcticLife.SNOWY_OWL.get());

        // Hares run from whatever hunts rabbits, and what hunts rabbits hunts them.
        tag.apply(ArcticLife.HARE_THREATS).add(EntityType.WOLF, EntityType.FOX, EntityType.POLAR_BEAR, FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(),
                HerdingDogs.CORGI.get(), Bears.BLACK_BEAR.get(), Bears.GRIZZLY_BEAR.get(), Predators.COYOTE.get(), Predators.BOBCAT.get(),
                CragAnimals.SNOW_LEOPARD.get(), SmallHunters.WEASEL.get(), SmallHunters.WOLVERINE.get());
        tag.apply(Predators.PREY).add(ArcticLife.ARCTIC_HARE.get());
        tag.apply(CragAnimals.SNOW_LEOPARD_PREY).add(ArcticLife.ARCTIC_HARE.get());
        tag.apply(SmallHunters.WEASEL_PREY).add(ArcticLife.ARCTIC_HARE.get());
        tag.apply(ArcticLife.OWL_PREY).add(Mice.ENTITY.get());

        // No stinging what's made of iron or snow, nor what lives on jellyfish, nor through blubber or a shell.
        tag.apply(ReefLife.STING_PROOF).add(EntityType.TURTLE, EntityType.IRON_GOLEM, EntityType.SNOW_GOLEM, EntityType.GUARDIAN, EntityType.ELDER_GUARDIAN,
                FarmGolems.ENTITY.get(), Seals.ENTITY.get(), Penguins.ENTITY.get(), ArcticLife.WALRUS.get(), ReefLife.STARFISH.get(), ReefLife.HERMIT_CRAB.get());
        SeaLife.SPECIES.forEach(species -> tag.apply(ReefLife.STING_PROOF).add(species.type().get()));
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // The frozen north: walruses on the ice and the snowy beaches, narwhals under it, belugas there and in the cold seas too.
        tag.apply(ArcticLife.WALRUSES_SPAWN_IN).add(Biomes.SNOWY_BEACH, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
        tag.apply(ArcticLife.HARES_SPAWN_IN).add(Biomes.SNOWY_PLAINS, Biomes.SNOWY_SLOPES, Biomes.SNOWY_TAIGA, Biomes.ICE_SPIKES);
        tag.apply(ArcticLife.OWLS_SPAWN_IN).add(Biomes.SNOWY_PLAINS, Biomes.SNOWY_SLOPES, Biomes.ICE_SPIKES);
        tag.apply(ArcticLife.NARWHALS.biomes()).add(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
        tag.apply(ArcticLife.BELUGAS.biomes()).add(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN);
        // What kind of jellyfish and stingrays there are goes by how warm the water is.
        tag.apply(ReefLife.WARM_WATERS).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.MANGROVE_SWAMP);
        tag.apply(ReefLife.COLD_WATERS).add(Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN, Biomes.SNOWY_BEACH);
        tag.apply(ReefLife.OCTOPUSES.biomes()).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN);
        tag.apply(ReefLife.STINGRAYS.biomes()).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.OCEAN);
        tag.apply(ReefLife.JELLYFISH_SPAWN_IN).addTag(BiomeTags.IS_OCEAN);
        tag.apply(ReefLife.STARFISH_SPAWN_IN).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.OCEAN, Biomes.COLD_OCEAN, Biomes.BEACH, Biomes.STONY_SHORE);
        tag.apply(ReefLife.HERMIT_CRABS_SPAWN_IN).add(Biomes.BEACH, Biomes.STONY_SHORE, Biomes.MANGROVE_SWAMP);
        tag.apply(ReefLife.TIDAL).addTag(BiomeTags.IS_OCEAN).addTag(BiomeTags.IS_BEACH).add(Biomes.STONY_SHORE, Biomes.MANGROVE_SWAMP);
        tag.apply(ReefLife.HAS_TIDE_POOLS).add(Biomes.STONY_SHORE, Biomes.BEACH);
    }

    // --- The wild

    static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(TIDE_POOLS, new ConfiguredFeature<>(ReefLife.TIDE_POOL_FEATURE.get(), NoneFeatureConfiguration.INSTANCE));
    }

    static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        context.register(TIDE_POOLS_PLACED, new PlacedFeature(context.lookup(Registries.CONFIGURED_FEATURE).getOrThrow(TIDE_POOLS),
                List.of(RarityFilter.onAverageOnceEvery(TIDE_POOL_RARITY), InSquarePlacement.spread(), PlacementUtils.HEIGHTMAP_WORLD_SURFACE, BiomeFilter.biome())));
    }

    /** How often each of them turns up in the wild, and how many together; and the tide pools. */
    static void spawns(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes) {
        spawn(context, biomes, ArcticLife.WALRUSES_SPAWN_IN, ArcticLife.WALRUS, 4, 3, 6);
        spawn(context, biomes, ArcticLife.HARES_SPAWN_IN, ArcticLife.ARCTIC_HARE, 6, 2, 4);
        spawn(context, biomes, ArcticLife.OWLS_SPAWN_IN, ArcticLife.SNOWY_OWL, 2, 1, 2);
        spawn(context, biomes, ArcticLife.NARWHALS.biomes(), ArcticLife.NARWHAL, 3, 2, 4);
        spawn(context, biomes, ArcticLife.BELUGAS.biomes(), ArcticLife.BELUGA, 2, 2, 4);
        spawn(context, biomes, ReefLife.OCTOPUSES.biomes(), ReefLife.OCTOPUS, 3, 1, 1);
        spawn(context, biomes, ReefLife.JELLYFISH_SPAWN_IN, ReefLife.JELLYFISH, 4, 2, 5);
        spawn(context, biomes, ReefLife.STINGRAYS.biomes(), ReefLife.STINGRAY, 3, 1, 2);
        spawn(context, biomes, ReefLife.STARFISH_SPAWN_IN, ReefLife.STARFISH, 4, 1, 3);
        spawn(context, biomes, ReefLife.HERMIT_CRABS_SPAWN_IN, ReefLife.HERMIT_CRAB, 5, 1, 3);
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("tide_pools")), new BiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(ReefLife.HAS_TIDE_POOLS), HolderSet.direct(context.lookup(Registries.PLACED_FEATURE).getOrThrow(TIDE_POOLS_PLACED)),
                GenerationStep.Decoration.LOCAL_MODIFICATIONS));
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(type.getId().getPath() + "_spawns")),
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where), new MobSpawnSettings.SpawnerData(type.get(), weight, fewest, most)));
    }

    // --- Loot and values

    /** One pool that gives one of a list of things, each more or less likely. */
    private static final class Finds {
        private final LootPool.Builder pool = LootPool.lootPool();

        Finds() {
            this(1, 1);
        }

        Finds(int fewest, int most) {
            pool.setRolls(fewest == most ? ConstantValue.exactly(fewest) : UniformGenerator.between(fewest, most));
        }

        Finds add(int weight, ItemLike item) {
            pool.add(LootItem.lootTableItem(item).setWeight(weight));
            return this;
        }

        Finds add(int weight, ItemLike item, int most) {
            pool.add(LootItem.lootTableItem(item).setWeight(weight).apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, most))));
            return this;
        }

        LootTable.Builder table() {
            return LootTable.lootTable().withPool(pool);
        }
    }

    /** What the animals dig up and bring home. */
    record GiftLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            // A walrus lets go of a mussel or an oyster, or an empty shell.
            output.accept(ArcticLife.WALRUS_DIG_LOOT, new Finds().add(34, Shellfish.MUSSEL.get(), 3).add(26, Shellfish.OYSTER.get(), 2)
                    .add(12, ReefLife.WHELK_SHELL.get()).add(12, ReefLife.MOON_SHELL.get()).add(8, Items.CLAY_BALL, 3).add(3, Shellfish.PEARL.get()).table());
            // What's under the snow: last summer's berries and seeds, roots, bones and sticks.
            output.accept(ArcticLife.HARE_DIG_LOOT, new Finds().add(22, Items.SWEET_BERRIES, 3).add(14, Items.WHEAT_SEEDS, 2).add(10, Items.BEETROOT_SEEDS)
                    .add(10, Items.CARROT).add(10, Items.POTATO).add(10, Items.STICK, 2).add(8, Items.BONE).add(8, Items.FLINT).add(4, Items.GOLD_NUGGET, 2)
                    .add(1, Items.EMERALD).table());
            // Octopuses collect shells, bottles and anything that shines.
            output.accept(ReefLife.OCTOPUS_FIND_LOOT, new Finds().add(16, ReefLife.TURBAN_SHELL.get()).add(14, ReefLife.MOON_SHELL.get())
                    .add(12, ReefLife.WHELK_SHELL.get()).add(12, Shellfish.OYSTER.get()).add(8, Items.GLASS_BOTTLE).add(8, Items.IRON_NUGGET, 4)
                    .add(7, Items.GOLD_NUGGET, 3).add(6, Items.PRISMARINE_SHARD, 2).add(4, Items.PRISMARINE_CRYSTALS).add(4, ReefLife.CONCH.get())
                    .add(3, Shellfish.PEARL.get()).add(2, Items.EMERALD).add(2, Items.NAUTILUS_SHELL).table());
            output.accept(ReefLife.STINGRAY_DIG_LOOT, new Finds().add(24, ReefLife.MOON_SHELL.get()).add(24, ReefLife.WHELK_SHELL.get())
                    .add(16, ReefLife.TURBAN_SHELL.get()).add(12, Shellfish.MUSSEL.get(), 2).add(10, Items.CLAY_BALL, 3).add(6, Shellfish.OYSTER.get())
                    .add(4, ReefLife.CONCH.get()).table());
            // What's in the sand of a beach, more or less buried.
            output.accept(ReefLife.HERMIT_CRAB_DIG_LOOT, new Finds().add(16, ReefLife.MOON_SHELL.get()).add(14, ReefLife.TURBAN_SHELL.get())
                    .add(12, Items.STICK, 2).add(10, Items.KELP).add(8, Items.BONE).add(8, Items.FLINT).add(8, Items.IRON_NUGGET, 3).add(6, Items.GLASS_BOTTLE)
                    .add(5, Items.GOLD_NUGGET, 2).add(2, Items.EMERALD).table());
        }
    }

    /** What the tide leaves in a Tide Pool. */
    record TideLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            Finds finds = new Finds(1, 2).add(14, ReefLife.TURBAN_SHELL.get()).add(14, ReefLife.WHELK_SHELL.get()).add(14, ReefLife.MOON_SHELL.get())
                    .add(12, Shellfish.MUSSEL.get(), 3).add(10, Items.KELP, 2).add(8, Items.STICK, 2).add(6, Items.SEA_PICKLE).add(6, Items.GLASS_BOTTLE)
                    .add(4, ReefLife.CONCH.get()).add(1, Items.NAUTILUS_SHELL);
            ReefLife.STARFISH_ITEMS.forEach(starfish -> finds.add(2, starfish.get()));
            output.accept(ReefLife.TIDE_POOL_LOOT, finds.table());
        }
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void marketValues(BiConsumer<Item, Integer> item) {
        item.accept(ArcticLife.TUSK_TIP.get(), 350);
        for (var shell : List.of(ReefLife.TURBAN_SHELL, ReefLife.WHELK_SHELL, ReefLife.MOON_SHELL)) {
            item.accept(shell.get(), 6);
        }
        item.accept(ReefLife.CONCH.get(), 60);
        item.accept(ReefLife.STINGRAY_SPINE.get(), 25);
        ReefLife.STARFISH_ITEMS.forEach(starfish -> item.accept(starfish.get(), 10));
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            hummock();
            pot();
            lamp();
            tidePool();
            // The Shell Wind Chime is drawn swinging; in the pack it's a picture of one.
            provider.simpleBlock(ReefLife.SHELL_WIND_CHIME.get(), provider.models().getBuilder("shell_wind_chime").texture("particle", provider.modLoc("block/tide_pool_floor")));
            var items = provider.itemModels();
            List<Item> flat = new ArrayList<>(List.of(ReefLife.SHELL_WIND_CHIME_ITEM.get(), ArcticLife.TUSK_TIP.get(), ArcticLife.ALICORN_CUP.get(),
                    ArcticLife.ALICORN_CUP_OF_WATER.get(), ReefLife.TURBAN_SHELL.get(), ReefLife.WHELK_SHELL.get(), ReefLife.MOON_SHELL.get(), ReefLife.CONCH.get(),
                    ReefLife.STINGRAY_SPINE.get()));
            ReefLife.STARFISH_ITEMS.forEach(starfish -> flat.add(starfish.get()));
            flat.forEach(items::basicItem);
            Stream.concat(ArcticLife.SPAWN_EGGS.stream(), ReefLife.SPAWN_EGGS.stream()).forEach(egg ->
                    items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
            jellyfishBucket();
        }

        private ResourceLocation block(String name) {
            return provider.modLoc("block/" + name);
        }

        private BlockModelBuilder start(String name, String particle) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block"))).texture("particle", block(particle));
        }

        /** A box with each face cut from its texture where it lies in the block, and hidden where it's against a neighbouring block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture, String top) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture(top).uvs(x1, z1, x2, z2);
                    case DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
                boolean edge = switch (side) {
                    case UP -> y2 == 16;
                    case DOWN -> y1 == 0;
                    case NORTH -> z1 == 0;
                    case SOUTH -> z2 == 16;
                    case WEST -> x1 == 0;
                    case EAST -> x2 == 16;
                };
                if (edge) {
                    face.cullface(side);
                }
            }).end();
        }

        /** The four sides of a hollow box, {@code thick} thick: {@code texture} outside, {@code inside} within, {@code top} on the edge. */
        private static void ring(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, float thick, String texture, String inside, String top) {
            for (Direction out : Direction.Plane.HORIZONTAL) {
                boolean across = out.getAxis() == Direction.Axis.Z;
                boolean far = out.getAxisDirection() == Direction.AxisDirection.POSITIVE;
                float fromX = across ? x1 : far ? x2 - thick : x1;
                float toX = across ? x2 : far ? x2 : x1 + thick;
                float fromZ = !across ? z1 + thick : far ? z2 - thick : z1;
                float toZ = !across ? z2 - thick : far ? z2 : z1 + thick;
                model.element().from(fromX, y1, fromZ).to(toX, y2, toZ).allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture(top).uvs(fromX, fromZ, toX, toZ);
                        case DOWN -> face.texture(texture).uvs(fromX, fromZ, toX, toZ);
                        case NORTH, SOUTH -> face.texture(side == out.getOpposite() ? inside : texture).uvs(fromX, 16 - y2, toX, 16 - y1);
                        default -> face.texture(side == out.getOpposite() ? inside : texture).uvs(fromZ, 16 - y2, toZ, 16 - y1);
                    }
                }).end();
            }
        }

        /** Something thin and leafy: two pictures crossed, {@code size} wide and high, standing at {@code x}, {@code y}, {@code z}. */
        private static void crossed(BlockModelBuilder model, float x, float y, float z, float size, String texture) {
            for (float angle : new float[] {45.0F, -45.0F}) {
                model.element().from(x - size / 2, y, z).to(x + size / 2, y + size, z).rotation().origin(x, y, z).axis(Direction.Axis.Y).angle(angle).end().shade(false)
                        .face(Direction.NORTH).texture(texture).uvs(0, 0, 16, 16).end()
                        .face(Direction.SOUTH).texture(texture).uvs(0, 0, 16, 16).end().end();
            }
        }

        /** The Owl Hummock: a mound of tundra, mossy and red with bearberry, a scrape in the top of it, and up to three eggs in that. */
        private void hummock() {
            BlockModelBuilder[] models = new BlockModelBuilder[OwlHummockBlock.MAX_EGGS + 1];
            for (int eggs = 0; eggs < models.length; eggs++) {
                BlockModelBuilder model = start("owl_hummock" + (eggs == 0 ? "" : "_" + eggs), "owl_hummock_top")
                        .texture("side", block("owl_hummock_side"))
                        .texture("top", block("owl_hummock_top"))
                        .texture("scrape", block("owl_hummock_scrape"))
                        .texture("egg", block("snowy_owl_egg"));
                box(model, 0, 0, 0, 16, 3, 16, "#side", "#top");
                box(model, 1, 3, 1, 15, 5, 15, "#side", "#top");
                box(model, 4, 5, 4, 12, 5.5F, 12, "#scrape", "#scrape");
                ring(model, 2, 5, 2, 14, 7, 14, 2.5F, "#side", "#scrape", "#top");
                for (int egg = 0; egg < eggs; egg++) {
                    float x = egg == 0 ? 5.5F : egg == 1 ? 8.5F : 6.75F;
                    float z = egg == 2 ? 8.5F : 5.75F;
                    model.element().from(x, 5.5F, z).to(x + 2, 7.75F, z + 2).allFaces((side, face) -> face.texture("#egg").uvs(4, 4, 8, 8)).end();
                    model.element().from(x + 0.4F, 7.75F, z + 0.4F).to(x + 1.6F, 8.25F, z + 1.6F).allFaces((side, face) -> face.texture("#egg").uvs(4, 4, 7, 7)).end();
                }
                models[eggs] = model;
            }
            provider.getVariantBuilder(ArcticLife.OWL_HUMMOCK.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(OwlHummockBlock.EGGS)]).build());
            provider.simpleBlockItem(ArcticLife.OWL_HUMMOCK.get(), models[0]);
        }

        /** The Octopus Pot: round in the belly and narrow in the neck, with barnacles on it, a rope round it, and the dark inside. */
        private void pot() {
            BlockModelBuilder model = start("octopus_pot", "octopus_pot")
                    .texture("clay", block("octopus_pot"))
                    .texture("rim", block("octopus_pot_rim"))
                    .texture("inside", block("octopus_pot_inside"))
                    .texture("rope", block("octopus_pot_rope"));
            box(model, 3, 0, 3, 13, 2, 13, "#clay", "#clay");
            box(model, 2, 2, 2, 14, 4, 14, "#clay", "#inside");
            ring(model, 1, 4, 1, 15, 8.5F, 15, 3, "#clay", "#inside", "#clay");
            ring(model, 2, 8.5F, 2, 14, 10, 14, 2, "#clay", "#inside", "#clay");
            ring(model, 3, 10, 3, 13, 12.75F, 13, 1, "#clay", "#inside", "#rim");
            ring(model, 2.5F, 12.75F, 2.5F, 13.5F, 14, 13.5F, 1.5F, "#rim", "#inside", "#rim");
            ring(model, 2.6F, 10.6F, 2.6F, 13.4F, 11.8F, 13.4F, 0.5F, "#rope", "#rope", "#rope");
            // The end of the rope, hanging down.
            box(model, 13.4F, 7.5F, 7, 14.2F, 11.8F, 8, "#rope", "#rope");
            provider.simpleBlock(ReefLife.OCTOPUS_POT.get(), model);
            provider.simpleBlockItem(ReefLife.OCTOPUS_POT.get(), model);
        }

        /** The Jellyfish Lamp: a tall glass of sea water between two copper caps. Whoever's in it is drawn moving; in the pack, still. */
        private void lamp() {
            BlockModelBuilder empty = lampModel("jellyfish_lamp", null);
            provider.simpleBlock(ReefLife.JELLYFISH_LAMP.get(), empty);
            ItemModelBuilder item = provider.itemModels().withExistingParent("jellyfish_lamp", block("jellyfish_lamp"));
            for (JellyfishEntity.Kind kind : JellyfishEntity.Kind.values()) {
                item.override().predicate(provider.modLoc("jellyfish"), (kind.ordinal() + 1) / 10.0F)
                        .model(lampModel("jellyfish_lamp_" + kind.getSerializedName(), kind)).end();
            }
        }

        private BlockModelBuilder lampModel(String name, JellyfishEntity.Kind guest) {
            BlockModelBuilder model = start(name, "jellyfish_lamp_cap").renderType("translucent")
                    .texture("cap", block("jellyfish_lamp_cap"))
                    .texture("glass", block("jellyfish_lamp_glass"))
                    .texture("water", block("jellyfish_lamp_water"));
            box(model, 3, 0, 3, 13, 1.5F, 13, "#cap", "#cap");
            box(model, 3.5F, 1.5F, 3.5F, 12.5F, 3, 12.5F, "#cap", "#cap");
            box(model, 3.5F, 13, 3.5F, 12.5F, 14, 12.5F, "#cap", "#cap");
            box(model, 4.5F, 14, 4.5F, 11.5F, 15, 11.5F, "#cap", "#cap");
            box(model, 6.5F, 15, 6.5F, 9.5F, 16, 9.5F, "#cap", "#cap");
            if (guest != null) {
                model.texture("guest", block("jellyfish_lamp_" + guest.getSerializedName()));
                // Solid, since flat sheets standing crosswise come out nearly black in the pack: a bell, and a skirt of tentacles.
                model.element().from(5.25F, 7.75F, 5.25F).to(10.75F, 11.75F, 10.75F).allFaces((side, face) -> {
                    if (side.getAxis().isVertical()) {
                        face.uvs(5, 3, 11, 6).texture("#guest");
                    } else {
                        face.uvs(4, 2, 12, 7).texture("#guest");
                    }
                }).end();
                model.element().from(5.75F, 3.25F, 5.75F).to(10.25F, 7.75F, 10.25F).face(Direction.NORTH).end().face(Direction.SOUTH).end()
                        .face(Direction.WEST).end().face(Direction.EAST).end()
                        .faces((side, face) -> face.uvs(4, 7, 12, 13).texture("#guest")).end();
            }
            if (guest == null) {
                box(model, 4.5F, 3, 4.5F, 11.5F, 12.25F, 11.5F, "#water", "#water");
                box(model, 4, 3, 4, 12, 13, 12, "#glass", "#glass");
            } else {
                // Only the far side of the water, seen from inside: anything in front of so small a jellyfish would hide it.
                for (Direction out : Direction.Plane.HORIZONTAL) {
                    float x = 8 + 4 * out.getStepX();
                    float z = 8 + 4 * out.getStepZ();
                    float wide = out.getAxis() == Direction.Axis.Z ? 4 : 0;
                    float deep = out.getAxis() == Direction.Axis.X ? 4 : 0;
                    model.element().from(x - wide, 3, z - deep).to(x + wide, 13, z + deep).face(out.getOpposite()).uvs(4, 3, 12, 13).texture("#water").end().end();
                }
            }
            model.transforms()
                    .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).scale(0.8F).end()
                    .transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.35F).end()
                    .transform(ItemDisplayContext.FIXED).scale(0.6F).end()
                    .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5F, 0).scale(0.45F).end()
                    .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).scale(0.5F).end()
                    .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).scale(0.5F).end().end();
            return model;
        }

        /**
         * The Tide Pool: a floor of sand and pebbles, no two alike, with a wall of wet rock on each side that hasn't another pool on it, and
         * a post at each corner that has a wall by it.
         */
        private void tidePool() {
            BlockModelBuilder bare = poolModel("tide_pool_floor");
            floor(bare);
            BlockModelBuilder anemones = poolModel("tide_pool_floor_anemones");
            floor(anemones);
            crossed(anemones, 5, 4, 6, 5, "#pink");
            crossed(anemones, 10.5F, 4, 9.5F, 6, "#green");
            crossed(anemones, 6.5F, 4, 11, 4, "#green");
            BlockModelBuilder mussels = poolModel("tide_pool_floor_mussels");
            floor(mussels);
            box(mussels, 4, 4, 5, 9, 6, 9, "#rock", "#rock");
            box(mussels, 4.5F, 6, 5.5F, 8, 6.75F, 8.5F, "#mussels", "#mussels");
            box(mussels, 9, 4, 6, 10.5F, 5, 8.5F, "#mussels", "#mussels");
            crossed(mussels, 11, 4, 11, 5, "#pink");
            BlockModelBuilder weed = poolModel("tide_pool_floor_weed");
            floor(weed);
            crossed(weed, 8, 4, 8, 10, "#weed");
            box(weed, 10, 4, 4, 13, 5.5F, 7, "#rock", "#rock");

            var pool = provider.getMultipartBuilder(ReefLife.TIDE_POOL.get());
            var floors = pool.part();
            List<BlockModelBuilder> choices = List.of(bare, anemones, mussels, weed);
            for (int i = 0; i < choices.size(); i++) {
                for (int turn = 0; turn < 4; turn++) {
                    floors = floors.modelFile(choices.get(i)).rotationY(turn * 90).weight(i == 0 ? 3 : 2);
                    if (i < choices.size() - 1 || turn < 3) {
                        floors = floors.nextModel();
                    }
                }
            }
            floors.addModel().end();
            BooleanProperty[] sides = {TidePoolBlock.NORTH, TidePoolBlock.EAST, TidePoolBlock.SOUTH, TidePoolBlock.WEST};
            for (int i = 0; i < 4; i++) {
                Direction side = Direction.from2DDataValue(i + 2);
                BlockModelBuilder wall = poolModel("tide_pool_wall_" + side.getName());
                wall(wall, side);
                pool.part().modelFile(wall).addModel().condition(sides[i], false).end();
                Direction next = side.getClockWise();
                BlockModelBuilder post = poolModel("tide_pool_corner_" + side.getName());
                post(post, side, next);
                pool.part().modelFile(post).addModel().useOr().condition(sides[i], false).condition(sides[(i + 1) % 4], false).end();
            }
            // In the pack: one on its own, full.
            BlockModelBuilder whole = poolModel("tide_pool_inventory").renderType("translucent").texture("water", block("jellyfish_lamp_water"));
            floor(whole);
            crossed(whole, 5, 4, 6, 6, "#pink");
            crossed(whole, 10.5F, 4, 9.5F, 7, "#green");
            for (Direction side : Direction.Plane.HORIZONTAL) {
                wall(whole, side);
                post(whole, side, side.getClockWise());
            }
            whole.element().from(2, 13.5F, 2).to(14, 13.5F, 14).face(Direction.UP).texture("#water").uvs(2, 2, 14, 14).end().end();
            provider.simpleBlockItem(ReefLife.TIDE_POOL.get(), whole);
        }

        private BlockModelBuilder poolModel(String name) {
            return start(name, "tide_pool_rock").renderType("cutout")
                    .texture("rock", block("tide_pool_rock"))
                    .texture("floor", block("tide_pool_floor"))
                    .texture("mussels", block("tide_pool_mussels"))
                    .texture("pink", block("tide_pool_anemone_pink"))
                    .texture("green", block("tide_pool_anemone_green"))
                    .texture("weed", block("tide_pool_weed"));
        }

        private static void floor(BlockModelBuilder model) {
            box(model, 0, 0, 0, 16, 4, 16, "#rock", "#floor");
        }

        /** The wall on the {@code side}, two thick, with a ledge along its foot and mussels on it. */
        private static void wall(BlockModelBuilder model, Direction side) {
            slab(model, side, 2, 4, 0, 14, 16, 2, "#rock");
            slab(model, side, 3, 4, 2, 9, 7.5F, 3.5F, "#rock");
            slab(model, side, 9, 4, 2, 13, 5.5F, 3, "#rock");
            slab(model, side, 8.5F, 9, 2, 13, 12.5F, 2.6F, "#mussels");
        }

        /** A box against the {@code side}: {@code a1} to {@code a2} along it, and {@code d1} to {@code d2} in from it. */
        private static void slab(BlockModelBuilder model, Direction side, float a1, float y1, float d1, float a2, float y2, float d2, String texture) {
            switch (side) {
                case NORTH -> box(model, a1, y1, d1, a2, y2, d2, texture, texture);
                case SOUTH -> box(model, 16 - a2, y1, 16 - d2, 16 - a1, y2, 16 - d1, texture, texture);
                case EAST -> box(model, 16 - d2, y1, a1, 16 - d1, y2, a2, texture, texture);
                default -> box(model, d1, y1, 16 - a2, d2, y2, 16 - a1, texture, texture);
            }
        }

        /** The corner post between two sides. */
        private static void post(BlockModelBuilder model, Direction one, Direction other) {
            float x = one == Direction.EAST || other == Direction.EAST ? 14 : 0;
            float z = one == Direction.SOUTH || other == Direction.SOUTH ? 14 : 0;
            box(model, x, 4, z, x + 2, 16, z + 2, "#rock", "#rock");
        }

        /** The Bucket of Jellyfish, with a picture for each kind. */
        private void jellyfishBucket() {
            var items = provider.itemModels();
            ItemModelBuilder bucket = items.withExistingParent("jellyfish_bucket", provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("item/jellyfish_bucket_moon"));
            for (JellyfishEntity.Kind kind : JellyfishEntity.Kind.values()) {
                String name = "jellyfish_bucket_" + kind.getSerializedName();
                bucket.override().predicate(provider.modLoc("jellyfish"), (kind.ordinal() + 1) / 10.0F)
                        .model(items.withExistingParent(name, provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("item/" + name))).end();
            }
        }
    }
}
