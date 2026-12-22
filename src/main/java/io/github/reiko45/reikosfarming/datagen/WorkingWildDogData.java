package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigreptile.BigReptiles;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.chipmunk.Chipmunks;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.ScentOf;
import io.github.reiko45.reikosfarming.dog.WorkingDogs;
import io.github.reiko45.reikosfarming.downunder.DownUnder;
import io.github.reiko45.reikosfarming.elk.ElkMoose;
import io.github.reiko45.reikosfarming.forest.ForestGrazers;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.marsupial.Marsupials;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.nocturnal.Nocturnals;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.porcupine.Porcupines;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogs;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.smallhunter.SmallHunters;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.steppe.Steppes;
import io.github.reiko45.reikosfarming.swan.Swans;
import io.github.reiko45.reikosfarming.wilddog.WildDogs;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Recipes, tags, scents, models, spawns and wild plants for the working dogs ({@link WorkingDogs}) and the wild dogs ({@link WildDogs}). Kept
 * apart from the providers so they stay readable; they call the methods here. (It's a recipe provider only to share its helpers; it's never
 * run on its own.)
 */
final class WorkingWildDogData extends RecipeProvider {
    /** A patch of Wolf Apple Bushes turns up in about one chunk in this many. */
    private static final int WOLF_APPLE_RARITY = 24;

    private static final ResourceKey<ConfiguredFeature<?, ?>> WOLF_APPLES = ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_wolf_apples"));
    private static final ResourceKey<PlacedFeature> WOLF_APPLES_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_wolf_apples"));

    /** All of them, and none of them leaves anything behind. */
    static final List<DeferredHolder<EntityType<?>, ? extends EntityType<?>>> ANIMALS = List.of(WorkingDogs.GREAT_PYRENEES, WorkingDogs.JACK_RUSSELL,
            WorkingDogs.BLOODHOUND, WildDogs.AFRICAN_WILD_DOG, WildDogs.DHOLE, WildDogs.JACKAL, WildDogs.MANED_WOLF);

    private WorkingWildDogData() {
        super(null, null);
    }

    static Stream<EntityType<?>> animals() {
        return ANIMALS.stream().map(DeferredHolder::get);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Scent Rag: any scrap of woollen cloth will do, with a string to hang it on your belt by.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, WorkingDogs.SCENT_RAG.get())
                .requires(ItemTags.WOOL_CARPETS)
                .requires(Items.STRING)
                .unlockedBy("has_wool", has(ItemTags.WOOL))
                .save(output);
        // A Dog Whistle: a little iron pipe on a string.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, WorkingDogs.DOG_WHISTLE.get())
                .pattern("NN")
                .pattern(" S")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('S', Items.STRING)
                .unlockedBy("has_iron_nugget", has(Tags.Items.NUGGETS_IRON))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, WildDogs.WOLF_APPLE_SEEDS.get(), 2)
                .requires(WildDogs.WOLF_APPLE.get())
                .unlockedBy("has_wolf_apple", has(WildDogs.WOLF_APPLE.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        Item apple = WildDogs.WOLF_APPLE.get();
        // Fruit like any other: for Fruit Tables and the animals that come to them, and for jam.
        tag.apply(Jungles.FRUIT).add(apple);
        tag.apply(Canning.JAM_FRUITS).add(apple);
        tag.apply(Tags.Items.FOODS_FRUIT).add(apple);
        tag.apply(Tags.Items.SEEDS).add(WildDogs.WOLF_APPLE_SEEDS.get());
        tag.apply(WildDogs.MANED_WOLF_FRUIT).addTag(Jungles.FRUIT);
        tag.apply(WildDogs.JACKAL_SCRAPS).addTag(Tags.Items.FOODS_RAW_MEAT).addTag(Tags.Items.FOODS_COOKED_MEAT).addTag(Tags.Items.FOODS_RAW_FISH)
                .add(Items.ROTTEN_FLESH, Items.BONE);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block> harvestable,
            IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block> waterable) {
        // It's picked and looked after the ways a juniper bush is.
        Block bush = WildDogs.WOLF_APPLE_BUSH.get();
        harvestable.add(bush);
        waterable.add(bush);
        tag.apply(BlockTags.BEE_GROWABLES).add(bush);
        tag.apply(BlockTags.SWORD_EFFICIENT).add(bush);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?>[] dogs = {WorkingDogs.GREAT_PYRENEES.get(), WorkingDogs.JACK_RUSSELL.get(), WorkingDogs.BLOODHOUND.get()};
        EntityType<?> wildDog = WildDogs.AFRICAN_WILD_DOG.get();
        EntityType<?> dhole = WildDogs.DHOLE.get();
        EntityType<?> jackal = WildDogs.JACKAL.get();
        EntityType<?> manedWolf = WildDogs.MANED_WOLF.get();
        EntityType<?>[] cats = {BigCats.LION.get(), BigCats.TIGER.get(), BigCats.LEOPARD.get(), BigCats.COUGAR.get(), Rainforest.JAGUAR.get()};

        // --- The working dogs

        // Whatever the farm raises is a guardian dog's to look after.
        tag.apply(WorkingDogs.GUARDED).addTag(AnimalCare.CARED_FOR).addTag(FarmDogs.HERDS);
        // What it won't have near them: anything that lives on meat. It lets maned wolves be; they only want the mice.
        tag.apply(WorkingDogs.GUARDIAN_SEES_OFF).addTag(Predators.LIVESTOCK_PREDATORS).add(cats).add(EntityType.WOLF, EntityType.POLAR_BEAR, Plains.HYENA.get(),
                Plains.CHEETAH.get(), Bears.BLACK_BEAR.get(), Bears.GRIZZLY_BEAR.get(), SmallHunters.WOLVERINE.get(), BigReptiles.KOMODO_DRAGON.get(),
                NightCritters.RACCOON.get());
        tag.apply(WorkingDogs.STANDS_UP_TO_DOGS).add(cats).add(EntityType.WOLF, EntityType.POLAR_BEAR, Plains.HYENA.get(), Bears.BLACK_BEAR.get(),
                Bears.GRIZZLY_BEAR.get(), SmallHunters.WOLVERINE.get(), BigReptiles.KOMODO_DRAGON.get());
        tag.apply(WorkingDogs.TERRIER_CATCHES).add(Mice.ENTITY.get(), EntityType.SILVERFISH, EntityType.ENDERMITE);
        // (Not a skunk: it has learned its lesson. Nor a weasel, that's after the mice too.)
        tag.apply(WorkingDogs.BLOODHOUND_ROUTS).add(NightCritters.RACCOON.get(), NightCritters.OPOSSUM.get(), Predators.COYOTE.get(), Predators.BOBCAT.get(),
                EntityType.FOX, WildBoars.ENTITY.get(), Badgers.ENTITY.get(), Jungles.MONKEY.get(), jackal);
        // Whatever keeps clear of a Farm Dog keeps clear of these.
        for (var threats : List.of(ArcticLife.HARE_THREATS, Beavers.THREATS, BigReptiles.THREATS, Chipmunks.THREATS, GameBirds.FLUSHES, Hedgehogs.THREATS,
                Jungles.THREATS, CragAnimals.MARMOT_THREATS, Marsupials.THREATS, DesertAnimals.MEERKAT_THREATS, NightCritters.THREATS, Otters.THREATS,
                Porcupines.THREATS, PrairieDogs.THREATS, Predators.THREATS, SmallHunters.RED_PANDA_THREATS, DesertAnimals.ROADRUNNER_THREATS, Shores.THREATS,
                Squirrels.THREATS, DesertAnimals.TORTOISE_THREATS)) {
            tag.apply(threats).add(dogs);
        }

        // --- The wild dogs

        // What it takes three of them to pull down.
        tag.apply(WildDogs.TAKES_A_PACK).add(Plains.WILDEBEEST.get(), Plains.WARTHOG.get(), Savanna.ZEBRA.get(), WildBoars.ENTITY.get(), ElkMoose.ELK.get(),
                ElkMoose.MOOSE.get(), Rainforest.TAPIR.get(), ForestGrazers.OKAPI.get(), ForestGrazers.BONGO.get(), Steppes.WILD_HORSE.get(), EntityType.COW,
                EntityType.HORSE);
        tag.apply(WildDogs.DHOLES_ROB).add(BigCats.TIGER.get(), BigCats.LEOPARD.get());
        tag.apply(WildDogs.MANED_WOLF_PREY).add(Mice.ENTITY.get(), EntityType.RABBIT, EntityType.SILVERFISH, EntityType.ENDERMITE);
        // Guard animals, the Farm Dog, geese and guinea fowl deal with them as they do with coyotes.
        for (var intruders : List.of(Predators.LIVESTOCK_PREDATORS, FarmDogs.CHASES, GuineaFowl.INTRUDERS, Geese.INTRUDERS, Swans.POND_PREDATORS)) {
            tag.apply(intruders).add(wildDog, dhole, jackal);
        }
        tag.apply(Bears.SPRAY_REPELS).add(wildDog, dhole, jackal, manedWolf);
        tag.apply(BigCats.SCENT_POST_DETERS).add(jackal, manedWolf);
        // Everything smaller keeps out of their way. (Not out of a maned wolf's, unless it's a mouse.)
        for (var threats : List.of(NightCritters.THREATS, Beavers.THREATS, Otters.THREATS, Hedgehogs.THREATS, Squirrels.THREATS, GameBirds.FLUSHES,
                PrairieDogs.THREATS, Porcupines.THREATS, DesertAnimals.MEERKAT_THREATS, DesertAnimals.TORTOISE_THREATS, Nocturnals.THREATS,
                Plains.WARTHOG_THREATS, Jungles.THREATS)) {
            tag.apply(threats).add(wildDog, dhole, jackal);
        }
        for (var threats : List.of(Predators.THREATS, MuskOxen.PREDATORS, CragAnimals.THREATS, SmallHunters.RED_PANDA_THREATS)) {
            tag.apply(threats).add(wildDog, dhole);
        }
        tag.apply(DownUnder.DINGO_SEES_OFF).add(jackal);
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Guardian dogs come from the high sheep pastures, terriers from the farmyards, and hounds from the big woods.
        tag.apply(WorkingDogs.GREAT_PYRENEES_SPAWN_IN).add(Biomes.MEADOW, Biomes.GROVE, Biomes.SNOWY_PLAINS);
        tag.apply(WorkingDogs.JACK_RUSSELLS_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.BIRCH_FOREST);
        tag.apply(WorkingDogs.BLOODHOUNDS_SPAWN_IN).add(Biomes.FOREST, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA);
        tag.apply(WildDogs.AFRICAN_WILD_DOGS_SPAWN_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        tag.apply(WildDogs.DHOLES_SPAWN_IN).add(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
        tag.apply(WildDogs.JACKALS_SPAWN_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.DESERT);
        // The cerrado: tall dry grass with a few crooked trees in it.
        tag.apply(WildDogs.MANED_WOLVES_SPAWN_IN).add(Biomes.SAVANNA, Biomes.WINDSWEPT_SAVANNA, Biomes.SPARSE_JUNGLE);
        tag.apply(WildDogs.GOLDEN_JACKAL_COUNTRY).add(Biomes.DESERT);
        tag.apply(WildDogs.HAS_WOLF_APPLES).add(Biomes.SAVANNA, Biomes.WINDSWEPT_SAVANNA, Biomes.SPARSE_JUNGLE);
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables, DataMapProvider.Builder<ScentOf, Item> scents) {
        compostables.add(WildDogs.WOLF_APPLE, new Compostable(0.65F), false);
        compostables.add(WildDogs.WOLF_APPLE_SEEDS, new Compostable(0.3F), false);

        // What a Bloodhound makes of the things animals leave behind.
        scents.add(ItemTags.WOOL, ScentOf.of(EntityType.SHEEP), false);
        smells(scents, EntityType.SHEEP, "mutton", "reikosfarming:sheep_milk_bottle", "reikosfarming:sheep_milk_bucket");
        smells(scents, EntityType.COW, "beef", "leather", "reikosfarming:milk_bottle");
        smells(scents, EntityType.CHICKEN, "feather", "chicken", "egg", "reikosfarming:blue_egg", "reikosfarming:brown_egg");
        smells(scents, EntityType.PIG, "porkchop");
        smells(scents, EntityType.RABBIT, "rabbit", "rabbit_hide", "rabbit_foot", "reikosfarming:rabbit_fur");
        smells(scents, EntityType.GOAT, "goat_horn", "reikosfarming:goat_milk_bottle", "reikosfarming:goat_milk_bucket");
        smells(scents, EntityType.HORSE, "saddle", "leather_horse_armor", "iron_horse_armor", "golden_horse_armor", "diamond_horse_armor");
        smells(scents, EntityType.WOLF, "wolf_armor");
        smells(scents, EntityType.ARMADILLO, "armadillo_scute");
        smells(scents, EntityType.TURTLE, "turtle_scute");
        smells(scents, EntityType.BEE, "honeycomb");
        smells(scents, EntityType.LLAMA, "reikosfarming:llama_fiber");
        smells(scents, EntityType.CAMEL, "reikosfarming:camel_milk_bottle", "reikosfarming:camel_milk_bucket");
        String[] ours = {"duck:duck_egg", "turkey:turkey_egg", "goose:goose_egg", "goose:goose_down", "quail:quail_egg", "guinea_fowl:guinea_egg", "peafowl:peacock_feather",
            "peafowl:white_peacock_feather", "pigeon:pigeon_egg", "pheasant:pheasant_egg", "pheasant:pheasant_tail_feather", "partridge:partridge_egg", "alpaca:alpaca_fiber",
            "water_buffalo:buffalo_milk_bottle", "water_buffalo:buffalo_milk_bucket", "ostrich:ostrich_egg", "ostrich:ostrich_plume", "emu:emu_egg", "rhea:rhea_egg",
            "rhea:rhea_feather", "fallow_deer:shed_antler", "alligator:alligator_egg", "alligator:raw_alligator_hide", "bison:bison_wool", "yak:yak_fiber",
            "yak:yak_milk_bottle", "yak:yak_milk_bucket", "reindeer:reindeer_antler", "reindeer:reindeer_milk_bottle", "reindeer:reindeer_milk_bucket", "elk:elk_antler",
            "moose:moose_antler", "mule_deer:mule_deer_antler", "pronghorn:pronghorn_horn", "brown_bat:bat_guano", "wild_boar:boar_bristles", "wild_boar:boar_tusk",
            "squirrel:acorn", "penguin:penguin_guano", "porcupine:porcupine_quill", "bighorn_sheep:bighorn_horn", "mountain_goat:mountain_goat_wool",
            "flamingo:flamingo_feather", "garden_snake:shed_snakeskin", "cassowary:cassowary_plume", "cassowary:cassowary_egg", "kiwi:kiwi_egg",
            "secretary_bird:secretary_quill", "condor:condor_plume", "vicuna:vicuna_fiber", "chinchilla:chinchilla_fur", "wild_horse:mare_milk"};
        for (String pair : ours) {
            int colon = pair.indexOf(':');
            smells(scents, BuiltInRegistries.ENTITY_TYPE.getOptional(ReikosFarming.id(pair.substring(0, colon))).orElseThrow(() -> new IllegalStateException(pair)),
                    "reikosfarming:" + pair.substring(colon + 1));
        }
        // A Wolf Apple with a bite out of it could only be one animal's.
        smells(scents, WildDogs.MANED_WOLF.get(), "reikosfarming:wolf_apple");
    }

    private static void smells(DataMapProvider.Builder<ScentOf, Item> scents, EntityType<?> animal, String... items) {
        for (String name : items) {
            Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(name)).orElseThrow(() -> new IllegalStateException("No item " + name));
            scents.add(item.builtInRegistryHolder(), ScentOf.of(animal), false);
        }
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(WildDogs.WOLF_APPLE.get(), 6);
    }

    // --- The wild: Wolf Apples and spawns

    static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(WOLF_APPLES, new ConfiguredFeature<>(Feature.RANDOM_PATCH, FeatureUtils.simplePatchConfiguration(Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(
                        WildDogs.WOLF_APPLE_BUSH.get().defaultBlockState().setValue(JuniperBushBlock.AGE, JuniperBushBlock.MAX_AGE))),
                List.of(Blocks.GRASS_BLOCK), 10)));
    }

    static void placed(BootstrapContext<PlacedFeature> context, HolderGetter<ConfiguredFeature<?, ?>> configured) {
        context.register(WOLF_APPLES_PLACED, new PlacedFeature(configured.getOrThrow(WOLF_APPLES), List.of(
                RarityFilter.onAverageOnceEvery(WOLF_APPLE_RARITY), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), BiomeFilter.biome())));
    }

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, HolderGetter<PlacedFeature> placed) {
        context.register(modifier("wild_wolf_apples"), new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(WildDogs.HAS_WOLF_APPLES),
                HolderSet.direct(placed.getOrThrow(WOLF_APPLES_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
        spawn(context, biomes, WorkingDogs.GREAT_PYRENEES_SPAWN_IN, WorkingDogs.GREAT_PYRENEES, 2, 1, 2);
        spawn(context, biomes, WorkingDogs.JACK_RUSSELLS_SPAWN_IN, WorkingDogs.JACK_RUSSELL, 2, 1, 2);
        spawn(context, biomes, WorkingDogs.BLOODHOUNDS_SPAWN_IN, WorkingDogs.BLOODHOUND, 2, 1, 2);
        spawn(context, biomes, WildDogs.AFRICAN_WILD_DOGS_SPAWN_IN, WildDogs.AFRICAN_WILD_DOG, 3, 4, 6);
        spawn(context, biomes, WildDogs.DHOLES_SPAWN_IN, WildDogs.DHOLE, 5, 4, 6);
        spawn(context, biomes, WildDogs.JACKALS_SPAWN_IN, WildDogs.JACKAL, 4, 2, 2);
        spawn(context, biomes, WildDogs.MANED_WOLVES_SPAWN_IN, WildDogs.MANED_WOLF, 3, 1, 1);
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
        provider.getVariantBuilder(WildDogs.WOLF_APPLE_BUSH.get()).forAllStates(state -> {
            String stage = "wolf_apple_bush_stage" + state.getValue(JuniperBushBlock.AGE);
            return ConfiguredModel.builder().modelFile(provider.models().cross(stage, provider.modLoc("block/" + stage)).renderType("cutout")).build();
        });
        var items = provider.itemModels();
        for (var item : List.of(WorkingDogs.SCENT_RAG, WorkingDogs.DOG_WHISTLE, WildDogs.WOLF_APPLE, WildDogs.WOLF_APPLE_SEEDS)) {
            items.basicItem(item.get());
        }
        Stream.concat(WorkingDogs.SPAWN_EGGS.stream(), WildDogs.SPAWN_EGGS.stream()).forEach(egg ->
                items.withExistingParent(egg.getId().getPath(), provider.mcLoc("item/template_spawn_egg")));
    }
}
