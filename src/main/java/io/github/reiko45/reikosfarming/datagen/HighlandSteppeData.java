package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.felt.Felting;
import io.github.reiko45.reikosfarming.ferment.FermentingRecipe;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.highland.DustBathBlock;
import io.github.reiko45.reikosfarming.highland.Highlands;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.leather.Leatherwork;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.mole.Moles;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.smithy.Smithy;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.stable.Stables;
import io.github.reiko45.reikosfarming.steppe.BustardNestBlock;
import io.github.reiko45.reikosfarming.steppe.Steppes;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.List;
import java.util.Optional;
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
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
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
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Recipes, tags, loot, models, spawns and wild plants for the animals of the high mountains ({@link Highlands}) and the steppe
 * ({@link Steppes}). Kept apart from the providers so they stay readable; they call the methods here. (It's a recipe provider only to share
 * its helpers; it's never run on its own.)
 */
final class HighlandSteppeData extends RecipeProvider {
    /** How much yarn one wisp of Vicuña Fiber spins into. */
    static final int YARN_PER_FIBER = 2;
    /** How long a bottle of Mare's Milk takes to sour into Kumis by itself, and with some of the last batch in it, in ticks. */
    static final int WILD_KUMIS_TIME = 4800;
    static final int CULTURED_KUMIS_TIME = 1200;
    /** A patch of Feather Grass turns up in about one chunk in this many of the plains. */
    private static final int FEATHER_GRASS_RARITY = 5;

    private static final ResourceKey<ConfiguredFeature<?, ?>> FEATHER_GRASS =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_feather_grass"));
    private static final ResourceKey<PlacedFeature> FEATHER_GRASS_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_feather_grass"));

    /** The blocks that drop themselves, whatever's in them. */
    static final List<DeferredBlock<? extends Block>> DROP_THEMSELVES = List.of(Highlands.CHACCU_ROPE, Highlands.DUST_BATH, Steppes.FEATHER_GRASS,
            Steppes.BUSTARD_NEST);
    /** The animals that aren't game: they leave nothing. */
    static final List<DeferredHolder<EntityType<?>, ? extends EntityType<?>>> EMPTY_HANDED = List.of(Highlands.CONDOR, Highlands.CHINCHILLA,
            Highlands.SPECTACLED_BEAR, Steppes.MARBLED_POLECAT, Steppes.GREAT_BUSTARD);

    private HighlandSteppeData() {
        super(null, null);
    }

    static Stream<EntityType<?>> animals() {
        return Stream.concat(EMPTY_HANDED.stream().map(DeferredHolder::get),
                Stream.of(Highlands.VICUNA.get(), Steppes.SAIGA.get(), Steppes.WILD_HORSE.get()));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Condor Glider: four plumes on a bamboo frame, lashed together.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, Highlands.CONDOR_GLIDER.get())
                .pattern("PBP")
                .pattern("PBP")
                .pattern(" R ")
                .define('P', Highlands.CONDOR_PLUME.get())
                .define('B', Items.BAMBOO)
                .define('R', Textiles.ROPE_ITEM.get())
                .unlockedBy("has_condor_plume", has(Highlands.CONDOR_PLUME.get()))
                .save(output);
        // A Chaccu Rope: a rope with a bright rag in it, strung between sticks.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Highlands.CHACCU_ROPE_ITEM.get(), 6)
                .pattern("RDR")
                .pattern("S S")
                .define('R', Textiles.ROPE_ITEM.get())
                .define('D', Tags.Items.DYES)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_rope", has(Textiles.ROPE_ITEM.get()))
                .save(output);
        // A Dust Bath: a wide clay bowl, with a handful of dust in it to begin with.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Highlands.DUST_BATH_ITEM.get())
                .pattern("BDB")
                .pattern("BBB")
                .define('B', Items.BRICK)
                .define('D', Highlands.DUST)
                .unlockedBy("has_brick", has(Items.BRICK))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Highlands.FUR_EARMUFFS.get())
                .pattern("FLF")
                .pattern("F F")
                .define('F', Highlands.CHINCHILLA_FUR.get())
                .define('L', Tags.Items.LEATHERS)
                .unlockedBy("has_chinchilla_fur", has(Highlands.CHINCHILLA_FUR.get()))
                .save(output);
        // Vicuña Fiber is too fine for anything but yarn.
        output.accept(ReikosFarming.id("spinning/vicuna_yarn"), new SpinningRecipe(Ingredient.of(Highlands.VICUNA_FIBER.get()), 1,
                SpinningRecipe.DEFAULT_SPINS, new ItemStack(Knitting.VICUNA_YARN.get(), YARN_PER_FIBER)), null);
        // A Bustard Nest: feather grass trodden round into a ring, with a few ears of wheat to line it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Steppes.BUSTARD_NEST_ITEM.get())
                .pattern("GWG")
                .pattern("GGG")
                .define('G', Steppes.FEATHER_GRASS_ITEM.get())
                .define('W', Items.WHEAT)
                .unlockedBy("has_feather_grass", has(Steppes.FEATHER_GRASS_ITEM.get()))
                .save(output);
        // Kumis: mare's milk sours in the Fermentation Crock as camel's does, four times as fast with some of the last batch kept back.
        Ingredient milk = Ingredient.of(Steppes.MARE_MILK.get());
        output.accept(ReikosFarming.id("fermenting/kumis"), new FermentingRecipe(milk, Optional.empty(), false, WILD_KUMIS_TIME,
                new ItemStack(Steppes.KUMIS.get())), null);
        output.accept(ReikosFarming.id("fermenting/kumis_from_kumis"), new FermentingRecipe(milk,
                Optional.of(Ingredient.of(Steppes.KUMIS_CULTURES)), false, CULTURED_KUMIS_TIME, new ItemStack(Steppes.KUMIS.get()), true), null);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        Item grass = Steppes.FEATHER_GRASS_ITEM.get();
        // A condor isn't particular how long it's been lying there.
        tag.apply(Highlands.CONDOR_FOOD).addTag(Tags.Items.FOODS_RAW_MEAT).add(Items.ROTTEN_FLESH);
        tag.apply(Highlands.VICUNA_FOOD).add(Items.WHEAT, Items.SHORT_GRASS, Items.TALL_GRASS, Items.FERN, grass);
        tag.apply(Highlands.CHINCHILLA_FOOD).add(Items.WHEAT, Items.APPLE, Items.CARROT, Items.DANDELION, Items.SWEET_BERRIES, grass);
        // Fruit, and in the wild it pulls bromeliads apart for the hearts.
        tag.apply(Highlands.SPECTACLED_BEAR_FOOD).addTag(Jungles.FRUIT).add(Items.HONEYCOMB, Rainforest.BROMELIAD_ITEM.get());
        tag.apply(Highlands.DUST).addTag(Tags.Items.SANDS).add(Woodlot.WOOD_ASH.get());
        tag.apply(Steppes.SAIGA_FOOD).add(Items.WHEAT, Items.SHORT_GRASS, Items.TALL_GRASS, Items.FERN, grass);
        tag.apply(Steppes.POLECAT_FOOD).addTag(Tags.Items.FOODS_RAW_MEAT).addTag(Tags.Items.EGGS);
        tag.apply(Steppes.BUSTARD_FOOD).addTag(Tags.Items.SEEDS).add(Items.WHEAT, Soils.EARTHWORM.get());
        tag.apply(ItemTags.HORSE_FOOD).add(grass);
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Highlands.VICUNA_FIBER.get(), Highlands.CHINCHILLA_FUR.get());
        tag.apply(ItemTags.HEAD_ARMOR).add(Highlands.FUR_EARMUFFS.get());
        tag.apply(ItemTags.DURABILITY_ENCHANTABLE).add(Highlands.CONDOR_GLIDER.get());

        // Mare's milk goes wherever other milk does, but the churn (there's next to no fat in it) and the yogurt crock.
        Item milk = Steppes.MARE_MILK.get();
        TagKey<Item> mareMilk = ItemTags.create(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "milk/maremilk"));
        tag.apply(mareMilk).add(milk);
        tag.apply(Tags.Items.DRINKS_MILK).add(milk);
        tag.apply(Tags.Items.DRINKS).add(milk, Steppes.KUMIS.get());
        tag.apply(ModTags.Items.MILK).addTag(mareMilk);
        tag.apply(Liqueurs.CREAM_FLAVORS).add(milk);
        tag.apply(Cocktails.MILK).add(milk);
        tag.apply(Candy.CANDY_MILK).addTag(mareMilk);
        tag.apply(Steppes.KUMIS_CULTURES).add(Steppes.KUMIS.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Highlands.DUST_BATH.get());
        tag.apply(BlockTags.MINEABLE_WITH_HOE).add(Steppes.BUSTARD_NEST.get());
        tag.apply(BlockTags.SWORD_EFFICIENT).add(Steppes.FEATHER_GRASS.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> vicuna = Highlands.VICUNA.get();
        EntityType<?> chinchilla = Highlands.CHINCHILLA.get();
        EntityType<?> bear = Highlands.SPECTACLED_BEAR.get();
        EntityType<?> saiga = Steppes.SAIGA.get();
        EntityType<?> horse = Steppes.WILD_HORSE.get();
        EntityType<?> polecat = Steppes.MARBLED_POLECAT.get();

        // A vicuña or a wild horse that's been won over is farm stock: fed at troughs, herded by the dog, cared for and grazing paddocks.
        for (EntityType<?> type : List.of(vicuna, horse)) {
            tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(type);
            tag.apply(FarmDogs.HERDS).add(type);
            tag.apply(AnimalCare.CARED_FOR).add(type);
            tag.apply(RotationalGrazing.GRAZERS).add(type);
            tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(type);
        }
        tag.apply(Shearing.SHEARS).add(vicuna);
        // A wild horse is kept like any other once it lets itself be: stalled, shod, harnessed, and padded under its saddle.
        tag.apply(Stables.STABLED).add(horse);
        tag.apply(Smithy.SHOEABLE).add(horse);
        tag.apply(Leatherwork.HARNESS_ANIMALS).add(horse);
        tag.apply(Felting.SADDLE_PAD_ANIMALS).add(horse);
        // Saigas and vicuñas would cross a desert for salt.
        tag.apply(RangeGame.SALT_LICK_VISITORS).add(vicuna, saiga, horse);
        tag.apply(Tanning.HIDE_ANIMALS).add(vicuna, saiga, horse);
        tag.apply(Ticks.GETS_TICKS).add(saiga, horse);
        // (A vicuña's dung all goes on the one heap, so it isn't in this one.)
        tag.apply(Composting.MAKES_MANURE).add(saiga, horse, bear);
        tag.apply(MiniAnimals.CARRIABLE).add(chinchilla, polecat);
        tag.apply(Bears.SPRAY_REPELS).add(bear);

        // Birds that scratch about: they come to a Dust Bath by day.
        tag.apply(Highlands.DUST_BATHERS).add(EntityType.CHICKEN, Turkeys.ENTITY.get(), Quails.ENTITY.get(), GuineaFowl.ENTITY.get(), Peafowl.ENTITY.get(),
                GameBirds.PHEASANT.get(), GameBirds.PARTRIDGE.get());
        tag.apply(Highlands.SPECTACLED_BEAR_THREATS).add(EntityType.WOLF, EntityType.POLAR_BEAR, BigCats.COUGAR.get(), BigCats.LEOPARD.get(), BigCats.TIGER.get(),
                BigCats.LION.get(), Rainforest.JAGUAR.get(), Bears.GRIZZLY_BEAR.get(), Predators.COYOTE.get());
        // Marbled polecats go down the holes after whatever lives there.
        tag.apply(Steppes.POLECAT_PREY).add(Mice.ENTITY.get(), Moles.ENTITY.get(), EntityType.SILVERFISH, EntityType.ENDERMITE);

        // Cougars and the other cats hunt the herds; snow leopards don't come down to them. Coyotes and bobcats go for the young.
        tag.apply(BigCats.PREY).add(vicuna, saiga, horse);
        tag.apply(Predators.YOUNG_PREY).add(vicuna, saiga, horse);
        tag.apply(Predators.PREY).add(chinchilla);
        // What sends the vicuñas running: the same as the other animals of the mountains, and the cougar, their old enemy.
        tag.apply(CragAnimals.THREATS).add(BigCats.COUGAR.get());
        // Chinchillas and polecats keep out of the way of anything that would dig them out.
        tag.apply(NightCritters.THREATS).add(CragAnimals.SNOW_LEOPARD.get(), Badgers.ENTITY.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Condors need the wind off a mountainside, vicuñas and chinchillas the bare high ground, spectacled bears the cloud forest under it.
        tag.apply(Highlands.CONDORS_SPAWN_IN).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.STONY_PEAKS, Biomes.MEADOW,
                Biomes.WINDSWEPT_SAVANNA);
        tag.apply(Highlands.VICUNAS_SPAWN_IN).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.MEADOW, Biomes.WINDSWEPT_SAVANNA);
        tag.apply(Highlands.CHINCHILLAS_SPAWN_IN).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.STONY_PEAKS);
        tag.apply(Highlands.SPECTACLED_BEARS_SPAWN_IN).add(Biomes.WINDSWEPT_FOREST, Biomes.SPARSE_JUNGLE, Biomes.OLD_GROWTH_BIRCH_FOREST);
        // The steppe is the plains, with snow on them or without.
        tag.apply(Steppes.SAIGAS_SPAWN_IN).add(Biomes.PLAINS, Biomes.SNOWY_PLAINS);
        tag.apply(Steppes.WILD_HORSES_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SNOWY_PLAINS);
        tag.apply(Steppes.MARBLED_POLECATS_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SAVANNA);
        tag.apply(Steppes.GREAT_BUSTARDS_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
        tag.apply(Steppes.HAS_FEATHER_GRASS).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SAVANNA);
    }

    // --- Loot

    /** What a spectacled bear shakes out of a tree besides what its leaves drop. */
    record ShakeLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(Highlands.BEAR_SHAKE_LOOT, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.APPLE).setWeight(30)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                    .add(LootItem.lootTableItem(Items.SWEET_BERRIES).setWeight(14)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .add(LootItem.lootTableItem(Items.GLOW_BERRIES).setWeight(8)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                    .add(LootItem.lootTableItem(Items.COCOA_BEANS).setWeight(6)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                    .add(LootItem.lootTableItem(Items.STICK).setWeight(10)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                    .add(LootItem.lootTableItem(Items.HONEYCOMB).setWeight(4))
                    .add(LootItem.lootTableItem(Rainforest.BROMELIAD_ITEM.get()).setWeight(4))));
        }
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        compostables.add(Highlands.VICUNA_FIBER, new Compostable(0.3F), false);
        compostables.add(Steppes.FEATHER_GRASS_ITEM, new Compostable(0.3F), false);
        compostables.add(Steppes.BUSTARD_NEST_ITEM, new Compostable(0.85F), false);
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void market(BiConsumer<Item, Integer> worth) {
        // Nothing that's woven is worth more than vicuña; it was kept for kings.
        worth.accept(Highlands.VICUNA_FIBER.get(), 60);
        worth.accept(Knitting.VICUNA_YARN.get(), 35);
        worth.accept(Highlands.CHINCHILLA_FUR.get(), 25);
        worth.accept(Highlands.FUR_EARMUFFS.get(), 120);
        worth.accept(Highlands.CONDOR_PLUME.get(), 30);
        worth.accept(Steppes.FEATHER_GRASS_ITEM.get(), 3);
        worth.accept(Steppes.MARE_MILK.get(), 12);
        worth.accept(Steppes.KUMIS.get(), 20);
    }

    // --- The wild: feather grass and spawns

    static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(FEATHER_GRASS, new ConfiguredFeature<>(Feature.RANDOM_PATCH, FeatureUtils.simplePatchConfiguration(Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(Steppes.FEATHER_GRASS.get())),
                List.of(Blocks.GRASS_BLOCK), 40)));
    }

    static void placed(BootstrapContext<PlacedFeature> context, HolderGetter<ConfiguredFeature<?, ?>> configured) {
        context.register(FEATHER_GRASS_PLACED, new PlacedFeature(configured.getOrThrow(FEATHER_GRASS), List.of(
                RarityFilter.onAverageOnceEvery(FEATHER_GRASS_RARITY), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), BiomeFilter.biome())));
    }

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, HolderGetter<PlacedFeature> placed) {
        context.register(modifier("wild_feather_grass"), new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(Steppes.HAS_FEATHER_GRASS),
                HolderSet.direct(placed.getOrThrow(FEATHER_GRASS_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
        spawn(context, biomes, Highlands.CONDORS_SPAWN_IN, Highlands.CONDOR, 3, 1, 2);
        spawn(context, biomes, Highlands.VICUNAS_SPAWN_IN, Highlands.VICUNA, 6, 4, 6);
        spawn(context, biomes, Highlands.CHINCHILLAS_SPAWN_IN, Highlands.CHINCHILLA, 4, 2, 4);
        spawn(context, biomes, Highlands.SPECTACLED_BEARS_SPAWN_IN, Highlands.SPECTACLED_BEAR, 3, 1, 1);
        spawn(context, biomes, Steppes.SAIGAS_SPAWN_IN, Steppes.SAIGA, 4, 5, 8);
        spawn(context, biomes, Steppes.WILD_HORSES_SPAWN_IN, Steppes.WILD_HORSE, 2, 3, 5);
        spawn(context, biomes, Steppes.MARBLED_POLECATS_SPAWN_IN, Steppes.MARBLED_POLECAT, 2, 1, 1);
        spawn(context, biomes, Steppes.GREAT_BUSTARDS_SPAWN_IN, Steppes.GREAT_BUSTARD, 3, 2, 4);
    }

    private static ResourceKey<BiomeModifier> modifier(String name) {
        return ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(name));
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
        context.register(modifier(type.getId().getPath() + "_spawns"),
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where), new MobSpawnSettings.SpawnerData(type.get(), weight, fewest, most)));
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
            chaccuRope();
            dustBath();
            bustardNest();
            BlockModelBuilder grass = provider.models().cross("feather_grass", provider.modLoc("block/feather_grass")).renderType("cutout");
            provider.simpleBlock(Steppes.FEATHER_GRASS.get(), grass);
            var items = provider.itemModels();
            items.withExistingParent("feather_grass", provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("block/feather_grass"));
            for (var item : List.of(Highlands.CHACCU_ROPE_ITEM, Highlands.CONDOR_PLUME, Highlands.VICUNA_FIBER, Knitting.VICUNA_YARN, Highlands.CHINCHILLA_FUR,
                    Highlands.FUR_EARMUFFS, Steppes.MARE_MILK, Steppes.KUMIS)) {
                items.basicItem(item.get());
            }
            // Up over your head you only hold the bar: the wings are drawn above it.
            // The wings over the bearer's head have a bar of their own, so others don't see the one that they see themselves.
            items.withExistingParent("condor_glider_bar", provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("item/condor_glider_bar"))
                    .transforms().transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale(0.001F).end()
                    .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).scale(0.001F).end().end();
            items.basicItem(Highlands.CONDOR_GLIDER.get()).override().predicate(ReikosFarming.id("open"), 1.0F)
                    .model(items.getExistingFile(provider.modLoc("item/condor_glider_bar"))).end();
            Stream.concat(Highlands.SPAWN_EGGS.stream(), Steppes.SPAWN_EGGS.stream()).forEach(egg ->
                    items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
        }

        private BlockModelBuilder start(String name, String... textures) {
            BlockModelBuilder model = provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
            for (int i = 0; i < textures.length; i += 2) {
                model.texture(textures[i], provider.modLoc("block/" + textures[i + 1]));
            }
            return model.texture("particle", provider.modLoc("block/" + textures[1]));
        }

        /** A box with each face cut from its texture where it lies in the block: its sides, and its top and bottom. */
        private static BlockModelBuilder.ElementBuilder box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String sides,
                String top) {
            return model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(top).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(sides).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(sides).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            });
        }

        /** The Chaccu Rope: a stick with a knot round it, and on each side it's tied to, two sagging cords with rags fluttering under them. */
        private void chaccuRope() {
            BlockModelBuilder post = start("chaccu_rope_post", "stake", "chaccu_rope_stake", "cord", "chaccu_rope_cord");
            box(post, 7.3F, 0, 7.3F, 8.7F, 15.5F, 8.7F, "#stake", "#stake");
            box(post, 7.0F, 12.4F, 7.0F, 9.0F, 13.6F, 9.0F, "#cord", "#cord");
            box(post, 7.0F, 6.4F, 7.0F, 9.0F, 7.6F, 9.0F, "#cord", "#cord");
            BlockModelBuilder side = start("chaccu_rope_side", "cord", "chaccu_rope_cord", "ribbons", "chaccu_rope_ribbons").renderType("cutout");
            for (float up : new float[] {12.7F, 6.7F}) {
                // It hangs lowest halfway to the next stick, at the edge of the block.
                box(side, 7.7F, up, 4.8F, 8.3F, up + 0.6F, 7.0F, "#cord", "#cord");
                box(side, 7.7F, up - 0.5F, 2.2F, 8.3F, up + 0.1F, 5.0F, "#cord", "#cord");
                box(side, 7.7F, up - 0.8F, 0, 8.3F, up - 0.2F, 2.4F, "#cord", "#cord");
                // One cord's rags are cut from one half of the picture and the other's from the other, so they don't match.
                float from = up > 10 ? 0 : 8;
                side.element().from(8, up - 6.6F, 0).to(8, up - 0.1F, 7).shade(false)
                        .face(Direction.EAST).texture("#ribbons").uvs(from, 0, from + 7, 6.5F).end()
                        .face(Direction.WEST).texture("#ribbons").uvs(from + 7, 0, from, 6.5F).end().end();
            }
            var multipart = provider.getMultipartBuilder(Highlands.CHACCU_ROPE.get()).part().modelFile(post).addModel().end();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                multipart.part().modelFile(side).rotationY(((int) direction.toYRot() + 180) % 360).addModel()
                        .condition(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), true).end();
            }
        }

        /** The Dust Bath: a round clay dish, painted round the outside, with more dust in it or less. */
        private void dustBath() {
            BlockModelBuilder[] models = new BlockModelBuilder[DustBathBlock.FULL + 1];
            for (int dust = 0; dust < models.length; dust++) {
                BlockModelBuilder model = start("dust_bath_" + dust, "side", "dust_bath_side", "rim", "dust_bath_rim", "inside", "dust_bath_inside", "dust", "dust_bath_dust");
                wall(model, 3, 1, 13, 3, Direction.NORTH);
                wall(model, 3, 13, 13, 15, Direction.SOUTH);
                wall(model, 1, 3, 3, 13, Direction.WEST);
                wall(model, 13, 3, 15, 13, Direction.EAST);
                // The corners are cut off, so it looks round.
                for (int corner = 0; corner < 4; corner++) {
                    float x = corner % 2 == 0 ? 2 : 12;
                    float z = corner < 2 ? 2 : 12;
                    model.element().from(x, 0, z).to(x + 2, 4.9F, z + 2).allFaces((side, face) -> {
                        if (side.getAxis().isVertical()) {
                            face.texture("#rim").uvs(x, z, x + 2, z + 2);
                        } else {
                            // Painted on the two sides that face out, plain clay on the two over the dust.
                            boolean out = side.getAxis() == Direction.Axis.Z ? z < 8 == (side == Direction.NORTH) : x < 8 == (side == Direction.WEST);
                            float along = side.getAxis() == Direction.Axis.Z ? x : z;
                            face.texture(out ? "#side" : "#inside").uvs(along, 8, along + 2, 14);
                        }
                    });
                }
                box(model, 3, 0.1F, 3, 13, 1, 13, "#inside", "#inside");
                if (dust > 0) {
                    float top = 1 + dust * 0.75F;
                    box(model, 3.05F, 1, 3.05F, 12.95F, top, 12.95F, "#dust", "#dust");
                    // Heaped up a little where nobody has rolled yet.
                    box(model, 5, top, 4.5F, 11, top + 0.5F, 9.5F, "#dust", "#dust").shade(false);
                    box(model, 6.5F, top + 0.5F, 5.5F, 9.5F, top + 0.9F, 8.5F, "#dust", "#dust").shade(false);
                }
                models[dust] = model;
            }
            provider.getVariantBuilder(Highlands.DUST_BATH.get()).forAllStates(state ->
                    ConfiguredModel.builder().modelFile(models[state.getValue(DustBathBlock.DUST)]).build());
            provider.simpleBlockItem(Highlands.DUST_BATH.get(), models[DustBathBlock.FULL]);
        }

        /** One side of the dish, that looks out on {@code out}: painted there, dark on the inside. */
        private static void wall(BlockModelBuilder model, float x1, float z1, float x2, float z2, Direction out) {
            model.element().from(x1, 0, z1).to(x2, 5, z2).allFaces((side, face) -> {
                if (side.getAxis().isVertical()) {
                    face.texture("#rim").uvs(x1, z1, x2, z2);
                } else {
                    boolean alongX = side.getAxis() == Direction.Axis.Z;
                    face.texture(side == out.getOpposite() ? "#inside" : "#side").uvs(alongX ? x1 : z1, 8, alongX ? x2 : z2, 14);
                }
            });
        }

        /** The Bustard Nest: a scrape with a ring of trodden feather grass round it, ends sticking out every way, and up to three great blotched eggs. */
        private void bustardNest() {
            BlockModelBuilder[] models = new BlockModelBuilder[BustardNestBlock.EGGS.getPossibleValues().size()];
            for (int eggs = 0; eggs < models.length; eggs++) {
                BlockModelBuilder model = start("bustard_nest" + (eggs == 0 ? "" : "_" + eggs), "side", "bustard_nest_side", "floor", "bustard_nest_floor", "egg", "bustard_egg");
                box(model, 2.5F, 0, 2.5F, 13.5F, 0.9F, 13.5F, "#side", "#floor");
                box(model, 4, 0, 1, 12, 2.9F, 3.6F, "#side", "#side");
                box(model, 3.5F, 0, 12.4F, 12.5F, 3.2F, 15, "#side", "#side");
                box(model, 1, 0, 4, 3.6F, 3.1F, 12, "#side", "#side");
                box(model, 12.4F, 0, 3.5F, 15, 2.8F, 12.5F, "#side", "#side");
                box(model, 2, 0.05F, 2, 4.6F, 2.6F, 4.6F, "#side", "#side");
                box(model, 11.4F, 0.05F, 2, 14, 2.5F, 4.6F, "#side", "#side");
                box(model, 2, 0.05F, 11.4F, 4.6F, 2.7F, 14, "#side", "#side");
                box(model, 11.4F, 0.05F, 11.4F, 14, 2.6F, 14, "#side", "#side");
                // Loose stalks.
                for (float[] stalk : new float[][] {{1.5F, 2.7F, 2.2F, 8.5F, 22.5F}, {7, 3.0F, 13.4F, 15.4F, -22.5F}, {5, 2.7F, 1.6F, 12.8F, -22.5F}, {0.8F, 3.0F, 12.9F, 7.4F, 22.5F}}) {
                    box(model, stalk[0], stalk[1], stalk[2], stalk[3], stalk[1] + 0.4F, stalk[2] + 0.5F, "#side", "#side")
                            .rotation().origin(8, stalk[1], stalk[2]).axis(Direction.Axis.Y).angle(stalk[4]).end();
                }
                for (float[] stalk : new float[][] {{2.0F, 2.9F, 1.8F, 9.0F, -22.5F}, {13.2F, 2.6F, 6.0F, 14.6F, 22.5F}}) {
                    box(model, stalk[0], stalk[1], stalk[2], stalk[0] + 0.5F, stalk[1] + 0.4F, stalk[3], "#side", "#side")
                            .rotation().origin(stalk[0], stalk[1], 8).axis(Direction.Axis.Y).angle(stalk[4]).end();
                }
                float[][] spots = {{6.2F, 6.0F, 22.5F}, {9.6F, 7.2F, -22.5F}, {7.2F, 9.8F, 45.0F}};
                for (int egg = 0; egg < eggs; egg++) {
                    egg(model, spots[egg][0], spots[egg][1], spots[egg][2]);
                }
                models[eggs] = model;
            }
            provider.getVariantBuilder(Steppes.BUSTARD_NEST.get()).forAllStates(state ->
                    ConfiguredModel.builder().modelFile(models[state.getValue(BustardNestBlock.EGGS)]).build());
            provider.simpleBlockItem(Steppes.BUSTARD_NEST.get(), models[0]);
        }

        /** One egg lying on its side at {@code x}, {@code z}: a long one, thicker in the middle. */
        private static void egg(BlockModelBuilder model, float x, float z, float angle) {
            box(model, x - 1.1F, 0.9F, z - 1.5F, x + 1.1F, 2.9F, z + 1.3F, "#egg", "#egg")
                    .rotation().origin(x, 0.9F, z).axis(Direction.Axis.Y).angle(angle).end();
            box(model, x - 0.75F, 1.2F, z - 2.0F, x + 0.75F, 2.55F, z + 1.7F, "#egg", "#egg")
                    .rotation().origin(x, 0.9F, z).axis(Direction.Axis.Y).angle(angle).end();
        }
    }
}
