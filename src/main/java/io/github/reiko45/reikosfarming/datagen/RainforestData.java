package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.ape.ApeNestBlock;
import io.github.reiko45.reikosfarming.ape.Apes;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.porcupine.Porcupines;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogs;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.rainforest.BromeliadBlock;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.rainforest.TermiteMoundBlock;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.swan.Swans;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.BlockColumnConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder.FaceRotation;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Recipes, tags, models, spawns and wild plants for the apes and lemurs ({@link Apes}) and the rainforest floor ({@link Rainforest}).
 * Kept apart from the providers so they stay readable; they call the methods here. (It's a recipe provider only to share its helpers;
 * it's never run on its own.)
 */
final class RainforestData extends RecipeProvider {
    /** A termite mound turns up in about one chunk in this many where they stand, and a patch of bromeliads. */
    private static final int MOUND_RARITY = 5;
    private static final int BROMELIAD_RARITY = 3;

    private static final ResourceKey<ConfiguredFeature<?, ?>> MOUND =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("termite_mound"));
    private static final ResourceKey<ConfiguredFeature<?, ?>> BROMELIADS =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_bromeliads"));
    private static final ResourceKey<PlacedFeature> MOUND_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("termite_mound"));
    private static final ResourceKey<PlacedFeature> BROMELIADS_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_bromeliads"));

    private RainforestData() {
        super(null, null);
    }

    /** None of them is game: they leave nothing. */
    static List<EntityType<?>> animals() {
        return List.of(Apes.GORILLA.get(), Apes.CHIMPANZEE.get(), Apes.ORANGUTAN.get(), Apes.LEMUR.get(), Rainforest.JAGUAR.get(),
                Rainforest.TAPIR.get(), Rainforest.GIANT_ANTEATER.get(), Rainforest.DART_FROG.get());
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A mound of your own: clay and earth packed round the termites that'll do the rest.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Rainforest.TERMITE_MOUND_ITEM.get())
                .pattern("CDC")
                .pattern("DTD")
                .pattern("CDC")
                .define('C', Items.CLAY_BALL)
                .define('D', Items.DIRT)
                .define('T', Rainforest.TERMITES.get())
                .unlockedBy("has_termites", has(Rainforest.TERMITES.get()))
                .save(output);
        Item termites = Rainforest.TERMITES.get();
        Item roasted = Rainforest.ROASTED_TERMITES.get();
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(termites), RecipeCategory.FOOD, roasted, 0.1F, 200)
                .unlockedBy("has_termites", has(termites)).save(output, ReikosFarming.id("roasted_termites"));
        SimpleCookingRecipeBuilder.smoking(Ingredient.of(termites), RecipeCategory.FOOD, roasted, 0.1F, 100)
                .unlockedBy("has_termites", has(termites)).save(output, ReikosFarming.id("roasted_termites_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(Ingredient.of(termites), RecipeCategory.FOOD, roasted, 0.1F, 600)
                .unlockedBy("has_termites", has(termites)).save(output, ReikosFarming.id("roasted_termites_from_campfire_cooking"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.RED_DYE)
                .requires(Rainforest.BROMELIAD_ITEM.get())
                .group("red_dye")
                .unlockedBy("has_bromeliad", has(Rainforest.BROMELIAD_ITEM.get()))
                .save(output, ReikosFarming.id("red_dye_from_bromeliad"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // They all like fruit. Gorillas eat greens by the armful too, chimpanzees nuts and termites, and lemurs flowers.
        tag.apply(Apes.GORILLA_FOOD).addTag(Jungles.FRUIT).add(Items.BAMBOO, BambooGrove.BAMBOO_SHOOT.get(), Items.VINE, Items.FERN);
        tag.apply(Apes.CHIMPANZEE_FOOD).addTag(Jungles.FRUIT).addTag(Squirrels.FOOD).add(Rainforest.TERMITES.get(), Rainforest.ROASTED_TERMITES.get());
        tag.apply(Apes.ORANGUTAN_FOOD).addTag(Jungles.FRUIT).add(Items.HONEYCOMB);
        tag.apply(Apes.LEMUR_FOOD).addTag(Jungles.FRUIT).add(Items.DANDELION, Items.POPPY, Items.BLUE_ORCHID, Items.ALLIUM, Items.AZURE_BLUET,
                Items.RED_TULIP, Items.ORANGE_TULIP, Items.WHITE_TULIP, Items.PINK_TULIP, Items.OXEYE_DAISY, Items.CORNFLOWER,
                Items.TORCHFLOWER, Items.PINK_PETALS, Rainforest.BROMELIAD_ITEM.get());
        tag.apply(Rainforest.TAPIR_FOOD).addTag(Jungles.FRUIT).addTag(ItemTags.LEAVES);
        // In a zoo, what an anteater likes best after termites is an avocado.
        tag.apply(Rainforest.ANTEATER_FOOD).add(Rainforest.TERMITES.get(), Soils.EARTHWORM.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, "avocadoitem"));
        tag.apply(Rainforest.DART_FROG_FOOD).add(Rainforest.TERMITES.get());
        tag.apply(ItemTags.CHICKEN_FOOD).add(Rainforest.TERMITES.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(Apes.NESTS_ON).addTag(BlockTags.DIRT).addTag(BlockTags.LOGS);
        tag.apply(Apes.NEST_SPROUTS).add(Blocks.JUNGLE_SAPLING, Blocks.BAMBOO_SAPLING, Blocks.SWEET_BERRY_BUSH, Blocks.FERN, Rainforest.BROMELIAD.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Rainforest.TERMITE_MOUND.get());
        tag.apply(BlockTags.MINEABLE_WITH_HOE).add(Apes.NEST.get());
        tag.apply(BlockTags.SWORD_EFFICIENT).add(Rainforest.BROMELIAD.get());
        tag.apply(BlockTags.FLOWERS).add(Rainforest.BROMELIAD.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> jaguar = Rainforest.JAGUAR.get();
        EntityType<?> tapir = Rainforest.TAPIR.get();
        // The big cats send the jungle's animals up a tree as wolves and eagles do; a silverback sends the cats off, and any wolf.
        tag.apply(Jungles.THREATS).add(jaguar, BigCats.TIGER.get(), BigCats.LEOPARD.get(), BigCats.LION.get(), BigCats.COUGAR.get(), EntityType.FOX);
        tag.apply(Apes.GORILLAS_SEE_OFF).add(jaguar, BigCats.TIGER.get(), BigCats.LEOPARD.get(), BigCats.LION.get(), BigCats.COUGAR.get(),
                EntityType.WOLF, EntityType.FOX, Predators.COYOTE.get(), Predators.BOBCAT.get(), NightCritters.RACCOON.get());
        // Big cats hunt tapirs; only a jaguar goes into the water after them, and after what lives there.
        tag.apply(BigCats.PREY).add(tapir);
        tag.apply(Rainforest.JAGUAR_PREY).add(tapir, Capybaras.ENTITY.get(), Alligators.ENTITY.get(), EntityType.TURTLE, EntityType.COD, EntityType.SALMON,
                EntityType.TROPICAL_FISH);
        tag.apply(Rainforest.ANTEATERS_EAT).add(EntityType.SILVERFISH, EntityType.ENDERMITE);
        tag.apply(Bears.SPRAY_REPELS).add(jaguar, Apes.GORILLA.get(), Rainforest.GIANT_ANTEATER.get());
        tag.apply(Composting.MAKES_MANURE).add(tapir, Rainforest.GIANT_ANTEATER.get());
        // Everything smaller keeps out of a jaguar's way like any big cat's, and the birds that watch over a farm raise the alarm at it.
        for (var threats : List.of(Predators.THREATS, NightCritters.THREATS, Beavers.THREATS, Otters.THREATS, Hedgehogs.THREATS,
                Squirrels.THREATS, GameBirds.FLUSHES, PrairieDogs.THREATS, Porcupines.THREATS, GuineaFowl.INTRUDERS, Geese.INTRUDERS,
                Swans.POND_PREDATORS, MuskOxen.PREDATORS)) {
            tag.apply(threats).add(jaguar);
        }
        // Lemurs, chimpanzees and dart frogs are small enough for a Wicker Carrier.
        tag.apply(MiniAnimals.CARRIABLE).add(Apes.LEMUR.get(), Apes.CHIMPANZEE.get(), Rainforest.DART_FROG.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Gorillas and orangutans deep in the jungle, chimpanzees and jaguars at its edges too, lemurs where it's dry and open.
        tag.apply(Apes.GORILLAS_SPAWN_IN).add(Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE);
        tag.apply(Apes.ORANGUTANS_SPAWN_IN).add(Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE);
        tag.apply(Apes.CHIMPANZEES_SPAWN_IN).add(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE);
        tag.apply(Apes.LEMURS_SPAWN_IN).add(Biomes.SPARSE_JUNGLE, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        tag.apply(Rainforest.JAGUARS_SPAWN_IN).add(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
        tag.apply(Rainforest.TAPIRS_SPAWN_IN).add(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
        tag.apply(Rainforest.ANTEATERS_SPAWN_IN).add(Biomes.SPARSE_JUNGLE, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        tag.apply(Rainforest.DART_FROGS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE);
        tag.apply(Rainforest.HAS_TERMITE_MOUNDS).add(Biomes.SPARSE_JUNGLE).addTag(BiomeTags.IS_SAVANNA);
        tag.apply(Rainforest.HAS_BROMELIADS).addTag(BiomeTags.IS_JUNGLE);
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        compostables.add(Rainforest.TERMITES, new Compostable(0.3F), false);
        compostables.add(Rainforest.BROMELIAD_ITEM, new Compostable(0.65F), false);
        compostables.add(Apes.NEST_ITEM, new Compostable(0.85F), false);
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(Rainforest.TERMITES.get(), 4);
        worth.accept(Rainforest.ROASTED_TERMITES.get(), 7);
        worth.accept(Rainforest.BROMELIAD_ITEM.get(), 6);
    }

    // --- The wild: mounds, bromeliads and spawns

    static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        var mound = Rainforest.TERMITE_MOUND.get().defaultBlockState().setValue(TermiteMoundBlock.TERMITES, TermiteMoundBlock.FULL);
        // One to four blocks high, coming to a point.
        context.register(MOUND, new ConfiguredFeature<>(Feature.BLOCK_COLUMN, new BlockColumnConfiguration(List.of(
                BlockColumnConfiguration.layer(UniformInt.of(0, 3), net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(mound.setValue(TermiteMoundBlock.TIP, false))),
                BlockColumnConfiguration.layer(ConstantInt.of(1), net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(mound.setValue(TermiteMoundBlock.TIP, true)))),
                Direction.UP, BlockPredicate.replaceable(), true)));
        context.register(BROMELIADS, new ConfiguredFeature<>(Feature.RANDOM_PATCH, FeatureUtils.simplePatchConfiguration(Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(Rainforest.BROMELIAD.get())), List.of(Blocks.GRASS_BLOCK, Blocks.PODZOL), 24)));
    }

    static void placed(BootstrapContext<PlacedFeature> context, HolderGetter<ConfiguredFeature<?, ?>> configured) {
        context.register(MOUND_PLACED, new PlacedFeature(configured.getOrThrow(MOUND), List.of(RarityFilter.onAverageOnceEvery(MOUND_RARITY),
                InSquarePlacement.spread(), HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES),
                BlockPredicateFilter.forPredicate(BlockPredicate.matchesTag(Direction.DOWN.getNormal(), BlockTags.DIRT)), BiomeFilter.biome())));
        context.register(BROMELIADS_PLACED, new PlacedFeature(configured.getOrThrow(BROMELIADS), List.of(
                RarityFilter.onAverageOnceEvery(BROMELIAD_RARITY), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), BiomeFilter.biome())));
    }

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, HolderGetter<PlacedFeature> placed) {
        context.register(modifier("termite_mounds"), new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(Rainforest.HAS_TERMITE_MOUNDS),
                HolderSet.direct(placed.getOrThrow(MOUND_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
        context.register(modifier("wild_bromeliads"), new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(Rainforest.HAS_BROMELIADS),
                HolderSet.direct(placed.getOrThrow(BROMELIADS_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
        spawns(context, biomes, "gorilla_spawns", Apes.GORILLAS_SPAWN_IN, Apes.GORILLA.get(), 5, 3, 5);
        spawns(context, biomes, "chimpanzee_spawns", Apes.CHIMPANZEES_SPAWN_IN, Apes.CHIMPANZEE.get(), 6, 3, 5);
        spawns(context, biomes, "orangutan_spawns", Apes.ORANGUTANS_SPAWN_IN, Apes.ORANGUTAN.get(), 5, 1, 2);
        spawns(context, biomes, "ring_tailed_lemur_spawns", Apes.LEMURS_SPAWN_IN, Apes.LEMUR.get(), 7, 4, 6);
        spawns(context, biomes, "jaguar_spawns", Rainforest.JAGUARS_SPAWN_IN, Rainforest.JAGUAR.get(), 3, 1, 2);
        spawns(context, biomes, "tapir_spawns", Rainforest.TAPIRS_SPAWN_IN, Rainforest.TAPIR.get(), 7, 1, 3);
        spawns(context, biomes, "giant_anteater_spawns", Rainforest.ANTEATERS_SPAWN_IN, Rainforest.GIANT_ANTEATER.get(), 5, 1, 2);
        spawns(context, biomes, "poison_dart_frog_spawns", Rainforest.DART_FROGS_SPAWN_IN, Rainforest.DART_FROG.get(), 8, 2, 4);
    }

    private static void spawns(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, String name, TagKey<Biome> where,
            EntityType<?> type, int weight, int fewest, int most) {
        context.register(modifier(name), BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where),
                new MobSpawnSettings.SpawnerData(type, weight, fewest, most)));
    }

    private static ResourceKey<BiomeModifier> modifier(String name) {
        return ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(name));
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        mounds(provider);
        bromeliads(provider);
        nests(provider);
        var items = provider.itemModels();
        items.basicItem(Rainforest.TERMITES.get());
        items.basicItem(Rainforest.ROASTED_TERMITES.get());
        items.basicItem(Rainforest.BROMELIAD_ITEM.get());
        for (var eggs : List.of(Apes.SPAWN_EGGS, Rainforest.SPAWN_EGGS)) {
            for (var egg : eggs) {
                items.withExistingParent(egg.getId().getPath(), provider.mcLoc("item/template_spawn_egg"));
            }
        }
    }

    /** Termite Mounds: a ribbed column, or a lumpy spire on top of it, turned this way and that. One full of termites is crawling with them. */
    private static void mounds(BlockStateProvider provider) {
        ModelFile[][] models = new ModelFile[2][2];
        for (int busy = 0; busy < 2; busy++) {
            String side = busy == 1 ? "termite_mound_busy" : "termite_mound";
            BlockModelBuilder body = mound(provider, side + "_body", side);
            lump(body, 2, 0, 2, 14, 16, 14);
            lump(body, 5, 0, 0.5F, 10, 16, 15.5F);
            lump(body, 0.5F, 0, 6, 15.5F, 16, 11);
            BlockModelBuilder tip = mound(provider, side, side);
            lump(tip, 2, 0, 2, 14, 5, 14);
            lump(tip, 1, 0, 6, 15, 3.5F, 11);
            lump(tip, 3, 5, 3, 12, 9, 12);
            lump(tip, 11, 3, 9, 14.5F, 8, 13);
            lump(tip, 4.5F, 9, 4, 10.5F, 12.5F, 10);
            lump(tip, 6, 12.5F, 5.5F, 9, 15, 8.5F);
            models[busy][0] = body;
            models[busy][1] = tip;
        }
        provider.getVariantBuilder(Rainforest.TERMITE_MOUND.get()).forAllStates(state -> {
            ModelFile model = models[state.getValue(TermiteMoundBlock.TERMITES) == TermiteMoundBlock.FULL ? 1 : 0][state.getValue(TermiteMoundBlock.TIP) ? 1 : 0];
            return ConfiguredModel.allYRotations(model, 0, false);
        });
        provider.simpleBlockItem(Rainforest.TERMITE_MOUND.get(), models[0][1]);
    }

    private static BlockModelBuilder mound(BlockStateProvider provider, String name, String side) {
        return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/" + side))
                .texture("side", provider.modLoc("block/" + side))
                .texture("top", provider.modLoc("block/termite_mound_top"));
    }

    private static void lump(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture(side.getAxis() == Direction.Axis.Y ? "#top" : "#side")).end();
    }

    /** A Bromeliad: leaves lying out flat, more reaching up in between, a pool of rain in the middle, and the flower standing up out of it. */
    private static void bromeliads(BlockStateProvider provider) {
        ModelFile empty = bromeliad(provider, "bromeliad", "bromeliad_pool");
        ModelFile tadpole = bromeliad(provider, "bromeliad_tadpole", "bromeliad_pool_tadpole");
        provider.getVariantBuilder(Rainforest.BROMELIAD.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(BromeliadBlock.TADPOLE) > 0 ? tadpole : empty).build());
    }

    private static ModelFile bromeliad(BlockStateProvider provider, String name, String pool) {
        BlockModelBuilder model = provider.models().getBuilder(name).renderType("cutout").ao(false)
                .texture("particle", provider.modLoc("block/bromeliad_leaf"))
                .texture("leaf", provider.modLoc("block/bromeliad_leaf"))
                .texture("flower", provider.modLoc("block/bromeliad_flower"))
                .texture("pool", provider.modLoc("block/" + pool));
        // The cup its leaves make, with the pool in it.
        model.element().from(5.5F, 0, 5.5F).to(10.5F, 4, 10.5F).allFaces((side, face) -> {
            if (side == Direction.UP) {
                face.texture("#pool").uvs(3, 4, 13, 12);
            } else {
                face.texture("#leaf").uvs(5, 11, 10, 15);
            }
        }).end();
        for (Direction way : Direction.Plane.HORIZONTAL) {
            leaf(model, way, 1.0F, 9.0F, 22.5F, 6.0F);
            leaf(model, way, 3.0F, 6.5F, 45.0F, 5.0F);
        }
        // Four more between those, flat on the ground.
        model.element().from(5, 0.6F, -1).to(11, 0.6F, 17).rotation().origin(8, 0, 8).axis(Direction.Axis.Y).angle(45).end()
                .face(Direction.UP).texture("#leaf").uvs(5, 0, 11, 16).end().face(Direction.DOWN).texture("#leaf").uvs(5, 0, 11, 16).end().end();
        model.element().from(5, 0.7F, -1).to(11, 0.7F, 17).rotation().origin(8, 0, 8).axis(Direction.Axis.Y).angle(-45).end()
                .face(Direction.UP).texture("#leaf").uvs(5, 0, 11, 16).end().face(Direction.DOWN).texture("#leaf").uvs(5, 0, 11, 16).end().end();
        for (float angle : new float[] {45, -45}) {
            model.element().from(2, 3.5F, 8).to(14, 15.5F, 8).rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(angle).end()
                    .face(Direction.NORTH).texture("#flower").uvs(0, 0, 16, 16).end().face(Direction.SOUTH).texture("#flower").uvs(0, 0, 16, 16).end().end();
        }
        return model;
    }

    /** A leaf going out {@code way} from the middle, {@code angle} degrees up. */
    private static void leaf(BlockModelBuilder model, Direction way, float height, float length, float angle, float width) {
        float from = 8 - width / 2;
        float to = 8 + width / 2;
        boolean alongX = way.getAxis() == Direction.Axis.X;
        int sign = way.getAxisDirection().getStep();
        float x1 = alongX ? sign > 0 ? 8 : 8 - length : from;
        float x2 = alongX ? sign > 0 ? 8 + length : 8 : to;
        float z1 = alongX ? from : sign > 0 ? 8 : 8 - length;
        float z2 = alongX ? to : sign > 0 ? 8 + length : 8;
        float tilt = alongX ? angle * sign : -angle * sign;
        // The leaf's drawn growing up the page, so it's turned to lie the way it goes.
        var turn = switch (way) {
            case NORTH -> FaceRotation.ZERO;
            case EAST -> FaceRotation.COUNTERCLOCKWISE_90;
            case SOUTH -> FaceRotation.UPSIDE_DOWN;
            default -> FaceRotation.CLOCKWISE_90;
        };
        model.element().from(x1, height, z1).to(x2, height, z2).rotation().origin(8, height, 8).axis(alongX ? Direction.Axis.Z : Direction.Axis.X)
                .angle(tilt).end()
                .face(Direction.UP).texture("#leaf").uvs(5, 0, 11, 16).rotation(turn).end()
                .face(Direction.DOWN).texture("#leaf").uvs(5, 0, 11, 16).rotation(turn).end().end();
    }

    /** Ape Nests: a bed of leaves and twigs half as wide again as a block, with a rim to stop whoever's in it rolling out. */
    private static void nests(BlockStateProvider provider) {
        String[] names = {"ape_nest", "ape_nest_browning", "ape_nest_withered"};
        ModelFile[] models = new ModelFile[names.length];
        for (int i = 0; i < names.length; i++) {
            BlockModelBuilder model = provider.models().getBuilder(names[i]).parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .renderType("cutout")
                    .texture("particle", provider.modLoc("block/" + names[i] + "_side"))
                    .texture("top", provider.modLoc("block/" + names[i] + "_top"))
                    .texture("side", provider.modLoc("block/" + names[i] + "_side"))
                    .texture("tuft", provider.modLoc("block/" + names[i] + "_tuft"));
            model.element().from(0, 0, 0).to(16, 1.5F, 16).allFaces((side, face) ->
                    face.texture(side.getAxis() == Direction.Axis.Y ? "#top" : "#side").uvs(0, side.getAxis() == Direction.Axis.Y ? 0 : 14, 16, 16)).end();
            rim(model, -4, 4, -4, 4, 0);
            rim(model, 4, 13, -4.5F, 3.4F, 0.5F);
            rim(model, 13, 20, -3.5F, 4.2F, 0);
            rim(model, -3.5F, 5, 16, 3.5F, 19.5F);
            rim(model, 5, 12, 15.5F, 4, 20);
            rim(model, 12, 20, 16, 3.3F, 20);
            sideRim(model, -4, 0, 8, 3.6F, 0);
            sideRim(model, -4.5F, 8, 16, 4.1F, 0.5F);
            sideRim(model, 16, 0, 7, 3.4F, 20);
            sideRim(model, 15.5F, 7, 16, 3.9F, 20);
            for (Direction way : Direction.Plane.HORIZONTAL) {
                tuft(model, way);
            }
            models[i] = model;
        }
        provider.getVariantBuilder(Apes.NEST.get()).forAllStates(state -> ConfiguredModel.allYRotations(models[state.getValue(ApeNestBlock.AGE)], 0, false));
        provider.simpleBlockItem(Apes.NEST.get(), models[0]);
    }

    /** A piece of the rim along the front or back, from x1 to x2 and z1 to z2, {@code height} high. */
    private static void rim(BlockModelBuilder model, float x1, float x2, float z1, float height, float z2) {
        woven(model, x1, x2, z1, z2, height);
    }

    /** And along the side. */
    private static void sideRim(BlockModelBuilder model, float x1, float z1, float z2, float height, float x2) {
        woven(model, x1, x2, z1, z2, height);
    }

    private static void woven(BlockModelBuilder model, float x1, float x2, float z1, float z2, float height) {
        model.element().from(x1, 0, z1).to(x2, height, z2).allFaces((side, face) -> {
            float across = side.getAxis() == Direction.Axis.X ? z2 - z1 : x2 - x1;
            float down = side.getAxis() == Direction.Axis.Y ? z2 - z1 : height;
            face.texture("#side").uvs(2, 3, 2 + across, 3 + down);
        }).end();
    }

    /** Leaves sticking up and out all along one side of the rim. */
    private static void tuft(BlockModelBuilder model, Direction way) {
        boolean alongX = way.getAxis() == Direction.Axis.Z;
        float at = way.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 18.5F : -2.5F;
        int out = way.getAxisDirection().getStep();
        var element = model.element().from(alongX ? 0 : at, 3, alongX ? at : 0).to(alongX ? 16 : at, 8, alongX ? at : 16)
                .rotation().origin(alongX ? 8 : at, 3, alongX ? at : 8).axis(alongX ? Direction.Axis.X : Direction.Axis.Z)
                .angle(alongX ? 22.5F * out : -22.5F * out).end();
        for (Direction side : List.of(way, way.getOpposite())) {
            element.face(side).texture("#tuft").uvs(0, 11, 16, 16).end();
        }
        element.end();
    }
}
