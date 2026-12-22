package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigcat.ScentPostBlock;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.elk.ElkMoose;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.porcupine.Porcupines;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogs;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import io.github.reiko45.reikosfarming.songbird.Songbirds;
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
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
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
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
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
 * Recipes, tags, models, spawns and watering holes for the herds of the savanna ({@link Savanna}) and the big cats
 * ({@link BigCats}). Kept apart from the providers so they stay readable; they call the methods here. (It's a recipe provider only
 * to share its helpers; it's never run on its own.)
 */
final class SafariData extends RecipeProvider {
    /** A watering hole turns up in about one chunk in this many on the savanna, less wherever the ground isn't level enough. */
    private static final int WATERING_HOLE_RARITY = 24;

    private static final ResourceKey<ConfiguredFeature<?, ?>> WATERING_HOLE =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("watering_hole"));
    private static final ResourceKey<PlacedFeature> WATERING_HOLE_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("watering_hole"));

    private SafariData() {
        super(null, null);
    }

    static List<EntityType<?>> animals() {
        return List.of(Savanna.ELEPHANT.get(), Savanna.GIRAFFE.get(), Savanna.ZEBRA.get(), Savanna.RHINO.get(), BigCats.LION.get(),
                BigCats.TIGER.get(), BigCats.LEOPARD.get(), BigCats.COUGAR.get());
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Scent Post: a fence post with a dunged rag tied round it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BigCats.SCENT_POST_ITEM.get())
                .pattern("SDS")
                .pattern(" P ")
                .define('S', Tags.Items.STRINGS)
                .define('D', BigCats.DUNG.get())
                .define('P', ItemTags.WOODEN_FENCES)
                .unlockedBy("has_big_cat_dung", has(BigCats.DUNG.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Elephants like it sweet; giraffes eat leaves; zebras and rhinos graze.
        tag.apply(Savanna.ELEPHANT_FOOD).add(Items.MELON_SLICE, Items.MELON, Items.PUMPKIN, Items.APPLE, Items.SUGAR_CANE, Items.HAY_BLOCK,
                GreenhouseFruits.BANANA.get(), Peanuts.PEANUT.get());
        tag.apply(Savanna.GIRAFFE_FOOD).addTag(ItemTags.LEAVES).add(Items.APPLE, Items.CARROT);
        tag.apply(Savanna.ZEBRA_FOOD).add(Items.WHEAT, Items.HAY_BLOCK, Items.APPLE, Items.CARROT);
        tag.apply(Savanna.RHINO_FOOD).add(Items.WHEAT, Items.HAY_BLOCK, Items.SUGAR_CANE, Items.MELON_SLICE);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(Savanna.ELEPHANT_TREATS).add(Blocks.MELON, Blocks.PUMPKIN, Blocks.SUGAR_CANE).addTag(HarvestDecor.CORN_STALK_CROPS);
        tag.apply(Savanna.WALLOWS).add(Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(BigCats.SCENT_POST.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?>[] herds = {Savanna.ELEPHANT.get(), Savanna.GIRAFFE.get(), Savanna.ZEBRA.get(), Savanna.RHINO.get()};
        EntityType<?>[] cats = {BigCats.LION.get(), BigCats.TIGER.get(), BigCats.LEOPARD.get(), BigCats.COUGAR.get()};
        // What the cats hunt: the wild herds, and in the jungle capybaras and peafowl. Lions and tigers take elk and moose too.
        tag.apply(BigCats.PREY).add(Savanna.ZEBRA.get(), Deer.ENTITY.get(), RangeGame.MULE_DEER.get(), RangeGame.PRONGHORN.get(),
                WildBoars.ENTITY.get(), EntityType.RABBIT, Capybaras.ENTITY.get(), Peafowl.ENTITY.get());
        tag.apply(BigCats.LARGE_PREY).add(ElkMoose.ELK.get(), ElkMoose.MOOSE.get());
        tag.apply(BigCats.LIVESTOCK_PREY).addTag(AnimalCare.CARED_FOR);
        // Who gives a Scent Post a wide berth: the garden's raiders and the small hunters, wild ones all.
        tag.apply(BigCats.SCENT_POST_DETERS).add(EntityType.RABBIT, EntityType.FOX, Deer.ENTITY.get(), RangeGame.MULE_DEER.get(),
                RangeGame.PRONGHORN.get(), ElkMoose.ELK.get(), ElkMoose.MOOSE.get(), WildBoars.ENTITY.get(), NightCritters.RACCOON.get(),
                NightCritters.SKUNK.get(), NightCritters.OPOSSUM.get(), Badgers.ENTITY.get(), PrairieDogs.ENTITY.get(),
                Porcupines.ENTITY.get(), Predators.COYOTE.get(), Predators.BOBCAT.get());
        // Bear Spray stops an elephant or a rhino in its tracks, and any of the cats.
        tag.apply(Bears.SPRAY_REPELS).add(Savanna.ELEPHANT.get(), Savanna.RHINO.get()).add(cats);
        // The herds leave Manure round a Feeding Trough like the rest of the farm's animals.
        tag.apply(Composting.MAKES_MANURE).add(herds);
        // Everything smaller keeps out of the cats' way, and the birds that watch over a farm raise the alarm at them.
        for (var threats : List.of(Predators.THREATS, NightCritters.THREATS, Beavers.THREATS, Otters.THREATS, Hedgehogs.THREATS,
                Squirrels.THREATS, GameBirds.FLUSHES, PrairieDogs.THREATS, Porcupines.THREATS, GuineaFowl.INTRUDERS, Geese.INTRUDERS,
                Swans.POND_PREDATORS, MuskOxen.PREDATORS)) {
            tag.apply(threats).add(cats);
        }
        tag.apply(Songbirds.PREDATORS).add(BigCats.LEOPARD.get(), BigCats.COUGAR.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // The herds graze the savannas, and there are watering holes there for them.
        for (var herd : List.of(Savanna.ELEPHANTS_SPAWN_IN, Savanna.GIRAFFES_SPAWN_IN, Savanna.ZEBRAS_SPAWN_IN, Savanna.RHINOS_SPAWN_IN,
                Savanna.HAS_WATERING_HOLES)) {
            tag.apply(herd).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        }
        // Lions follow them; tigers live in the jungles; leopards in the jungles and on the rougher savannas; cougars in the windy
        // hills, the taiga and the badlands.
        tag.apply(BigCats.LIONS_SPAWN_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        tag.apply(BigCats.TIGERS_SPAWN_IN).add(Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE, Biomes.SPARSE_JUNGLE);
        tag.apply(BigCats.LEOPARDS_SPAWN_IN).add(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        tag.apply(BigCats.COUGARS_SPAWN_IN).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST, Biomes.TAIGA,
                Biomes.BADLANDS, Biomes.WOODED_BADLANDS);
        tag.apply(BigCats.PANTHER_COUNTRY).addTag(BiomeTags.IS_JUNGLE);
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        compostables.add(BigCats.DUNG, new Compostable(0.65F), false);
    }

    static void market(BiConsumer<Item, Integer> worth) {
        // A Scent Post saves a garden from the deer, so it sells well.
        worth.accept(BigCats.DUNG.get(), 8);
        worth.accept(BigCats.SCENT_POST_ITEM.get(), 14);
    }

    // --- The wild: watering holes and spawns

    static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(WATERING_HOLE, new ConfiguredFeature<>(Savanna.WATERING_HOLE.get(), FeatureConfiguration.NONE));
    }

    static void placed(BootstrapContext<PlacedFeature> context, HolderGetter<ConfiguredFeature<?, ?>> configured) {
        context.register(WATERING_HOLE_PLACED, new PlacedFeature(configured.getOrThrow(WATERING_HOLE), List.of(
                RarityFilter.onAverageOnceEvery(WATERING_HOLE_RARITY), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.WORLD_SURFACE_WG), BiomeFilter.biome())));
    }

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, HolderGetter<PlacedFeature> placed) {
        context.register(modifier("watering_holes"), new BiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(Savanna.HAS_WATERING_HOLES), HolderSet.direct(placed.getOrThrow(WATERING_HOLE_PLACED)),
                GenerationStep.Decoration.LAKES));
        spawns(context, biomes, "elephant_spawns", Savanna.ELEPHANTS_SPAWN_IN, Savanna.ELEPHANT.get(), 5, 2, 4);
        spawns(context, biomes, "giraffe_spawns", Savanna.GIRAFFES_SPAWN_IN, Savanna.GIRAFFE.get(), 5, 2, 4);
        spawns(context, biomes, "zebra_spawns", Savanna.ZEBRAS_SPAWN_IN, Savanna.ZEBRA.get(), 8, 4, 7);
        spawns(context, biomes, "rhino_spawns", Savanna.RHINOS_SPAWN_IN, Savanna.RHINO.get(), 3, 1, 2);
        spawns(context, biomes, "lion_spawns", BigCats.LIONS_SPAWN_IN, BigCats.LION.get(), 2, 3, 5);
        spawns(context, biomes, "tiger_spawns", BigCats.TIGERS_SPAWN_IN, BigCats.TIGER.get(), 4, 1, 1);
        spawns(context, biomes, "leopard_spawns", BigCats.LEOPARDS_SPAWN_IN, BigCats.LEOPARD.get(), 3, 1, 1);
        spawns(context, biomes, "cougar_spawns", BigCats.COUGARS_SPAWN_IN, BigCats.COUGAR.get(), 2, 1, 1);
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
        ModelFile fresh = scentPost(provider, "scent_post", "scent_post_rag");
        ModelFile faded = scentPost(provider, "scent_post_faded", "scent_post_rag_faded");
        provider.getVariantBuilder(BigCats.SCENT_POST.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(ScentPostBlock.SCENT) > 1 ? fresh : faded)
                .build());
        provider.simpleBlockItem(BigCats.SCENT_POST.get(), fresh);
        var items = provider.itemModels();
        items.basicItem(BigCats.DUNG.get());
        for (var eggs : List.of(Savanna.SPAWN_EGGS, BigCats.SPAWN_EGGS)) {
            for (var egg : eggs) {
                items.withExistingParent(egg.getId().getPath(), provider.mcLoc("item/template_spawn_egg"));
            }
        }
    }

    /** A pointed stake with a rag wound round it near the top, knotted at the front with its two ends hanging down. */
    private static ModelFile scentPost(BlockStateProvider provider, String name, String rag) {
        BlockModelBuilder model = provider.models().getBuilder(name)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.mcLoc("block/stripped_spruce_log"))
                .texture("post", provider.mcLoc("block/stripped_spruce_log"))
                .texture("end", provider.mcLoc("block/stripped_spruce_log_top"))
                .texture("rag", provider.modLoc("block/" + rag));
        post(model, 6, 0, 6, 10, 14, 10);
        post(model, 7, 14, 7, 9, 16, 9);
        rag(model, 5.4F, 7.5F, 5.4F, 10.6F, 12.5F, 10.6F);
        rag(model, 6.8F, 9, 4.6F, 9.2F, 11, 5.4F);
        rag(model, 6, 5, 4.8F, 7.5F, 9.4F, 5.3F);
        rag(model, 8.6F, 3.8F, 4.7F, 10, 9.4F, 5.2F);
        return model;
    }

    private static void post(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> face.texture(side.getAxis() == Direction.Axis.Y ? "#end" : "#post"));
    }

    private static void rag(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture("#rag"));
    }
}
