package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.den.MouthedDenBlock;
import io.github.reiko45.reikosfarming.forest.ForestGrazers;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.nocturnal.CucumberVineBlock;
import io.github.reiko45.reikosfarming.nocturnal.Nocturnals;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tractor.BaleWrapping;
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
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Recipes, tags, models, spawns and wild plants for the night's animals ({@link Nocturnals}) and the forest's grazers
 * ({@link ForestGrazers}). Kept apart from the providers so they stay readable; they call the methods here. (It's a recipe provider
 * only to share its helpers; it's never run on its own.)
 */
final class NightForestData extends RecipeProvider {
    /** Aardvark cucumbers turn up in about one chunk in this many of the savanna. */
    private static final int CUCUMBER_RARITY = 14;

    private static final ResourceKey<ConfiguredFeature<?, ?>> CUCUMBERS =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_aardvark_cucumbers"));
    private static final ResourceKey<PlacedFeature> CUCUMBERS_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_aardvark_cucumbers"));

    private NightForestData() {
        super(null, null);
    }

    /** None of them is game: they leave nothing. */
    static List<EntityType<?>> animals() {
        return List.of(Nocturnals.AARDVARK.get(), Nocturnals.PANGOLIN.get(), Nocturnals.SUGAR_GLIDER.get(), Nocturnals.BUSHBABY.get(),
                Nocturnals.FRUIT_BAT.get(), ForestGrazers.OKAPI.get(), ForestGrazers.BONGO.get(), ForestGrazers.DUIKER.get());
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        Item gum = Nocturnals.ACACIA_GUM.get();
        // A burrow of your own: it's the cucumber that'll bring somebody to live in it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Nocturnals.AARDVARK_BURROW_ITEM.get())
                .pattern("DDD")
                .pattern("DCD")
                .define('D', ItemTags.DIRT)
                .define('C', Nocturnals.AARDVARK_CUCUMBER.get())
                .unlockedBy("has_aardvark_cucumber", has(Nocturnals.AARDVARK_CUCUMBER.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Nocturnals.GUMDROPS.get(), 6)
                .requires(gum)
                .requires(Items.SUGAR, 2)
                .requires(Jungles.FRUIT)
                .unlockedBy("has_acacia_gum", has(gum))
                .save(output);
        // Gum's as sticky as slime.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.LEAD, 2)
                .pattern("SS ")
                .pattern("SG ")
                .pattern("  S")
                .define('S', Tags.Items.STRINGS)
                .define('G', gum)
                .group("lead")
                .unlockedBy("has_acacia_gum", has(gum))
                .save(output, ReikosFarming.id("lead_from_acacia_gum"));
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, Items.STICKY_PISTON)
                .pattern("G")
                .pattern("P")
                .define('G', gum)
                .define('P', Items.PISTON)
                .group("sticky_piston")
                .unlockedBy("has_acacia_gum", has(gum))
                .save(output, ReikosFarming.id("sticky_piston_from_acacia_gum"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        Item cucumber = Nocturnals.AARDVARK_CUCUMBER.get();
        Item termites = Rainforest.TERMITES.get();
        // The night's animals: bugs for those with a long tongue, and sweet things for those up in the trees.
        tag.apply(Nocturnals.AARDVARK_FOOD).add(cucumber, termites, Rainforest.ROASTED_TERMITES.get());
        tag.apply(Nocturnals.PANGOLIN_FOOD).add(termites, Rainforest.ROASTED_TERMITES.get(), Soils.EARTHWORM.get());
        tag.apply(Nocturnals.SUGAR_GLIDER_FOOD).addTag(Jungles.FRUIT).add(Items.SUGAR, Items.HONEYCOMB, Nocturnals.GUMDROPS.get());
        tag.apply(Nocturnals.BUSHBABY_FOOD).addTag(Jungles.FRUIT).add(Nocturnals.ACACIA_GUM.get(), Nocturnals.GUMDROPS.get());
        // Okapi browse leaves, bongos anything green, and duikers what falls and what comes up on the forest floor.
        tag.apply(ForestGrazers.OKAPI_FOOD).addTag(ItemTags.LEAVES).addTag(Jungles.FRUIT);
        tag.apply(ForestGrazers.BONGO_FOOD).addTag(Tags.Items.CROPS_WHEAT).add(Items.VINE, Items.FERN, Items.LARGE_FERN, Items.SUGAR_CANE, Items.BAMBOO, Items.CARROT);
        tag.apply(ForestGrazers.DUIKER_FOOD).addTag(Jungles.FRUIT).addTag(Tags.Items.MUSHROOMS);
        tag.apply(ForestGrazers.OKAPI_CHARCOAL).add(Items.CHARCOAL);
        // It's a cucumber: it'll pickle.
        tag.apply(ModTags.Items.crop("cucumber")).add(cucumber);
        tag.apply(Tags.Items.CROPS).add(cucumber);
        tag.apply(Tags.Items.FOODS_VEGETABLE).add(cucumber);
        tag.apply(Tags.Items.FOODS_CANDY).add(Nocturnals.GUMDROPS.get());
        tag.apply(BaleWrapping.BALE_WRAP_WAXES).add(Nocturnals.ACACIA_GUM.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(Nocturnals.AARDVARK_DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.SAND, Blocks.RED_SAND);
        tag.apply(Nocturnals.GUM_TREES).add(Blocks.ACACIA_LOG, Blocks.ACACIA_WOOD);
        tag.apply(ForestGrazers.DUIKER_COVER).add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN, Blocks.DEAD_BUSH, Blocks.AZALEA,
                Blocks.FLOWERING_AZALEA, Rainforest.BROMELIAD.get());
        tag.apply(ForestGrazers.DUIKER_MUSHROOMS).add(Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Nocturnals.AARDVARK_BURROW.get());
        tag.apply(BlockTags.SWORD_EFFICIENT).add(Nocturnals.CUCUMBER_VINE.get());
        tag.apply(BlockTags.BEE_GROWABLES).add(Nocturnals.CUCUMBER_VINE.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> aardvark = Nocturnals.AARDVARK.get();
        EntityType<?> pangolin = Nocturnals.PANGOLIN.get();
        EntityType<?>[] grazers = {ForestGrazers.OKAPI.get(), ForestGrazers.BONGO.get(), ForestGrazers.DUIKER.get()};
        EntityType<?>[] cats = {BigCats.LION.get(), BigCats.TIGER.get(), BigCats.LEOPARD.get(), BigCats.COUGAR.get(), Rainforest.JAGUAR.get(),
                Plains.HYENA.get(), Plains.CHEETAH.get()};
        // A pangolin's no meal for anything once it has rolled up, but that never stopped a lion trying.
        tag.apply(BigCats.PREY).add(grazers).add(aardvark, pangolin);
        tag.apply(Plains.CROCODILE_PREY).add(ForestGrazers.BONGO.get());
        tag.apply(Nocturnals.THREATS).add(cats).add(Plains.CROCODILE.get(), EntityType.WOLF, Predators.COYOTE.get(), EntityType.SPIDER,
                EntityType.CAVE_SPIDER, EntityType.CREEPER, EntityType.WITCH).addTag(EntityTypeTags.UNDEAD);
        tag.apply(Composting.MAKES_MANURE).add(ForestGrazers.OKAPI.get(), ForestGrazers.BONGO.get());
        tag.apply(RangeGame.SALT_LICK_VISITORS).add(grazers);
        tag.apply(BigCats.SCENT_POST_DETERS).add(ForestGrazers.DUIKER.get());
        // Small enough for a Wicker Carrier.
        tag.apply(MiniAnimals.CARRIABLE).add(pangolin, Nocturnals.SUGAR_GLIDER.get(), Nocturnals.BUSHBABY.get(), ForestGrazers.DUIKER.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Aardvarks and pangolins where the termites are, bushbabies in the acacias, gliders in open woods and among the eucalyptus.
        tag.apply(Nocturnals.AARDVARKS_SPAWN_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        tag.apply(Nocturnals.PANGOLINS_SPAWN_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.SPARSE_JUNGLE);
        tag.apply(Nocturnals.BUSHBABIES_SPAWN_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        tag.apply(Nocturnals.SUGAR_GLIDERS_SPAWN_IN).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.SAVANNA_PLATEAU, Biomes.SPARSE_JUNGLE);
        tag.apply(Nocturnals.FRUIT_BATS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).add(Biomes.MANGROVE_SWAMP);
        tag.apply(Nocturnals.HAS_AARDVARK_CUCUMBERS).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        // Okapi deep in the jungle, bongos and duikers at its edge too.
        tag.apply(ForestGrazers.OKAPIS_SPAWN_IN).add(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE);
        tag.apply(ForestGrazers.BONGOS_SPAWN_IN).add(Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
        tag.apply(ForestGrazers.DUIKERS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE);
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        compostables.add(Nocturnals.AARDVARK_CUCUMBER, new Compostable(0.65F), false);
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(Nocturnals.AARDVARK_CUCUMBER.get(), 9);
        worth.accept(Nocturnals.ACACIA_GUM.get(), 14);
        worth.accept(Nocturnals.GUMDROPS.get(), 8);
        worth.accept(ForestGrazers.DARK_EARTH.get(), 20);
    }

    // --- The wild: aardvark cucumbers and spawns

    static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        BlockState vine = Nocturnals.CUCUMBER_VINE.get().defaultBlockState();
        // Where an aardvark's been before you: a few vines, most of them ripe.
        var vines = new WeightedStateProvider(SimpleWeightedRandomList.<BlockState>builder()
                .add(vine.setValue(CucumberVineBlock.AGE, CucumberVineBlock.RIPE), 3)
                .add(vine.setValue(CucumberVineBlock.AGE, 2), 1)
                .add(vine.setValue(CucumberVineBlock.AGE, 1), 1));
        context.register(CUCUMBERS, new ConfiguredFeature<>(Feature.RANDOM_PATCH, FeatureUtils.simplePatchConfiguration(Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(vines), List.of(Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT), 12)));
    }

    static void placed(BootstrapContext<PlacedFeature> context, HolderGetter<ConfiguredFeature<?, ?>> configured) {
        context.register(CUCUMBERS_PLACED, new PlacedFeature(configured.getOrThrow(CUCUMBERS), List.of(
                RarityFilter.onAverageOnceEvery(CUCUMBER_RARITY), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), BiomeFilter.biome())));
    }

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, HolderGetter<PlacedFeature> placed) {
        context.register(modifier("wild_aardvark_cucumbers"), new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(Nocturnals.HAS_AARDVARK_CUCUMBERS),
                HolderSet.direct(placed.getOrThrow(CUCUMBERS_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
        spawns(context, biomes, "aardvark_spawns", Nocturnals.AARDVARKS_SPAWN_IN, Nocturnals.AARDVARK.get(), 5, 1, 2);
        spawns(context, biomes, "pangolin_spawns", Nocturnals.PANGOLINS_SPAWN_IN, Nocturnals.PANGOLIN.get(), 5, 1, 2);
        spawns(context, biomes, "sugar_glider_spawns", Nocturnals.SUGAR_GLIDERS_SPAWN_IN, Nocturnals.SUGAR_GLIDER.get(), 6, 2, 4);
        spawns(context, biomes, "bushbaby_spawns", Nocturnals.BUSHBABIES_SPAWN_IN, Nocturnals.BUSHBABY.get(), 6, 2, 3);
        spawns(context, biomes, "fruit_bat_spawns", Nocturnals.FRUIT_BATS_SPAWN_IN, Nocturnals.FRUIT_BAT.get(), 8, 3, 6);
        spawns(context, biomes, "okapi_spawns", ForestGrazers.OKAPIS_SPAWN_IN, ForestGrazers.OKAPI.get(), 6, 1, 2);
        spawns(context, biomes, "bongo_spawns", ForestGrazers.BONGOS_SPAWN_IN, ForestGrazers.BONGO.get(), 6, 2, 5);
        spawns(context, biomes, "duiker_spawns", ForestGrazers.DUIKERS_SPAWN_IN, ForestGrazers.DUIKER.get(), 8, 1, 2);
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
        ModelFile burrow = burrow(provider);
        provider.getVariantBuilder(Nocturnals.AARDVARK_BURROW.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(burrow)
                .rotationY(((int) state.getValue(MouthedDenBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.simpleBlockItem(Nocturnals.AARDVARK_BURROW.get(), burrow);

        ModelFile[] vines = new ModelFile[CucumberVineBlock.RIPE + 1];
        for (int age = 0; age < vines.length; age++) {
            vines[age] = vine(provider, age);
        }
        provider.getVariantBuilder(Nocturnals.CUCUMBER_VINE.get())
                .forAllStates(state -> ConfiguredModel.allYRotations(vines[state.getValue(CucumberVineBlock.AGE)], 0, false));

        var items = provider.itemModels();
        for (Item item : List.of(Nocturnals.AARDVARK_CUCUMBER.get(), Nocturnals.ACACIA_GUM.get(), Nocturnals.GUMDROPS.get(), ForestGrazers.DARK_EARTH.get())) {
            items.basicItem(item);
        }
        for (var eggs : List.of(Nocturnals.SPAWN_EGGS, ForestGrazers.SPAWN_EGGS)) {
            for (var egg : eggs) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
        }
    }

    /** The Aardvark Burrow, facing north: a long low back of earth with a tall hole going down into it, and all it dug out in a fan in front. */
    private static ModelFile burrow(BlockStateProvider provider) {
        BlockModelBuilder model = provider.models().getBuilder("aardvark_burrow")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/aardvark_burrow_earth"))
                .texture("earth", provider.modLoc("block/aardvark_burrow_earth"))
                .texture("top", provider.modLoc("block/aardvark_burrow_top"))
                .texture("mouth", provider.modLoc("block/aardvark_burrow_mouth"));
        BearPredatorData.heap(model, -3, 0, 5, 19, 4, 21, "#earth", "#top");
        BearPredatorData.heap(model, -1, 4, 5, 17, 8, 19, "#earth", "#top");
        BearPredatorData.heap(model, 1, 8, 5, 15, 11, 16, "#earth", "#top");
        BearPredatorData.heap(model, 3, 11, 5.5F, 13, 13, 12, "#earth", "#top");
        // The sides of the hole, one higher than the other, and a lip of roots and turf hanging over it.
        BearPredatorData.heap(model, -1, 0, 1, 3, 7, 5, "#earth", "#top");
        BearPredatorData.heap(model, 13, 0, 0, 17, 5, 5, "#earth", "#top");
        BearPredatorData.heap(model, 2, 10, 2.6F, 14, 12, 5, "#earth", "#top");
        model.element().from(3, 0, 4.8F).to(13, 10, 5).face(Direction.NORTH).texture("#mouth").uvs(0, 0, 16, 16).end().end();
        // The fan it kicked out behind it, thrown furthest in the middle.
        BearPredatorData.heap(model, 0, 0, -2, 16, 1, 5, "#earth", "#earth");
        BearPredatorData.heap(model, 2, 0, -6, 14, 0.8F, -2, "#earth", "#earth");
        BearPredatorData.heap(model, 4, 0, -9, 11, 0.6F, -6, "#earth", "#earth");
        BearPredatorData.heap(model, 3, 1, -3, 8, 2.2F, 0.5F, "#earth", "#earth");
        BearPredatorData.heap(model, 10, 1, -1, 13, 2, 2, "#earth", "#earth");
        AustralianBugData.smaller(model, 0.75F);
        return model;
    }

    /** An Aardvark Cucumber's vine: leaves flat on the ground, more over them as it grows, and when it's ripe, fruit half out of the ground. */
    private static ModelFile vine(BlockStateProvider provider, int age) {
        String name = "aardvark_cucumber_vine_" + age;
        BlockModelBuilder model = provider.models().getBuilder(name).renderType("cutout").ao(false)
                .texture("particle", provider.modLoc("block/" + name))
                .texture("leaves", provider.modLoc("block/" + name))
                .texture("upright", provider.modLoc("block/aardvark_cucumber_vine_upright"))
                .texture("fruit", provider.modLoc("block/aardvark_cucumber_fruit"));
        mat(model, 0.3F, 0, age == 0 ? 3 : 0);
        if (age > 0) {
            mat(model, 1.4F, 45, age == 1 ? 3 : 1);
        }
        if (age > 1) {
            for (float angle : new float[] {22.5F, -45}) {
                model.element().from(2, 0, 8).to(14, 12, 8).rotation().origin(8, 0, 8).axis(Direction.Axis.Y).angle(angle).end()
                        .face(Direction.NORTH).texture("#upright").uvs(0, 0, 16, 16).end()
                        .face(Direction.SOUTH).texture("#upright").uvs(0, 0, 16, 16).end().end();
            }
        }
        if (age == CucumberVineBlock.RIPE) {
            fruit(model, 1.5F, 3, 8, 5, 22.5F);
            fruit(model, 8.5F, 9.5F, 15, 13.5F, -22.5F);
        }
        return model;
    }

    /** A flat sheet of leaves at {@code height}, turned and drawn in from the edges. */
    private static void mat(BlockModelBuilder model, float height, float angle, float in) {
        model.element().from(in, height, in).to(16 - in, height, 16 - in).rotation().origin(8, height, 8).axis(Direction.Axis.Y).angle(angle).end()
                .face(Direction.UP).texture("#leaves").uvs(0, 0, 16, 16).end()
                .face(Direction.DOWN).texture("#leaves").uvs(0, 0, 16, 16).end().end();
    }

    private static void fruit(BlockModelBuilder model, float x1, float z1, float x2, float z2, float angle) {
        float across = z2 - z1;
        // Fatter in the middle than at the ends.
        for (int layer = 0; layer < 2; layer++) {
            float in = layer * 0.8F;
            float wide = layer * 0.7F;
            float tall = layer == 0 ? 2.2F : 2.9F;
            model.element().from(x1 + in, 0, z1 + wide - 0.35F).to(x2 - in, tall, z2 - wide + 0.35F).rotation()
                    .origin((x1 + x2) / 2, 0, (z1 + z2) / 2).axis(Direction.Axis.Y).angle(angle).end()
                    .allFaces((side, face) -> {
                        float wideness = side.getAxis() == Direction.Axis.X ? across : x2 - x1;
                        face.texture("#fruit").uvs(1, 1, 1 + wideness, side.getAxis() == Direction.Axis.Y ? 1 + across : 1 + tall);
                    }).end();
        }
    }
}
