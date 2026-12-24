package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.den.MouthedDenBlock;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.plains.TermiteMoundBlock;
import io.github.reiko45.reikosfarming.porcupine.Porcupines;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogs;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.swan.Swans;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.BlockColumnConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Recipes, tags, models, spawns and Termite Mounds for the rest of the savanna's animals ({@link Plains}). Kept apart from the
 * providers so they stay readable; they call the methods here. (It's a recipe provider only to share its helpers; it's never run on
 * its own.)
 */
final class PlainsData extends RecipeProvider {
    /** A Termite Mound turns up in about one chunk in this many on the savanna. */
    private static final int TERMITE_MOUND_RARITY = 5;

    private static final ResourceKey<ConfiguredFeature<?, ?>> TERMITE_MOUND =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("termite_mound"));
    private static final ResourceKey<PlacedFeature> TERMITE_MOUND_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("termite_mound"));

    private PlainsData() {
        super(null, null);
    }

    static Stream<EntityType<?>> animals() {
        return Stream.of(Plains.HIPPO.get(), Plains.CROCODILE.get(), Plains.WARTHOG.get(), Plains.WILDEBEEST.get(), Plains.GAZELLE.get(),
                Plains.HYENA.get(), Plains.CHEETAH.get());
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Warthog Burrow: they like to dig where termites have already loosened the ground.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Plains.WARTHOG_BURROW_ITEM.get())
                .pattern("DDD")
                .pattern("DSD")
                .define('D', ItemTags.DIRT)
                .define('S', Plains.TERMITE_SOIL.get())
                .unlockedBy("has_termite_soil", has(Plains.TERMITE_SOIL.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        tag.apply(Plains.HIPPO_TREATS).add(Items.MELON);
        tag.apply(Plains.HIPPO_FOOD).addTag(Plains.HIPPO_TREATS).add(Items.MELON_SLICE, Items.WHEAT, Items.HAY_BLOCK, Items.SUGAR_CANE, Items.PUMPKIN,
                Items.LILY_PAD);
        tag.apply(Plains.WARTHOG_FOOD).add(Items.CARROT, Items.POTATO, Items.BEETROOT, Items.WHEAT, Items.APPLE);
        tag.apply(Plains.WILDEBEEST_FOOD).add(Items.WHEAT, Items.HAY_BLOCK, Items.CARROT);
        tag.apply(Plains.GAZELLE_FOOD).add(Items.WHEAT, Items.APPLE, Items.SWEET_BERRIES).addTag(ItemTags.LEAVES);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(Plains.WARTHOG_DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.RED_SAND);
        tag.apply(Plains.TERMITE_GROUND).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL, Blocks.RED_SAND);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Plains.WARTHOG_BURROW.get(), Plains.TERMITE_MOUND.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Plains.TERMITE_MOUND.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?>[] herds = {Plains.WILDEBEEST.get(), Plains.GAZELLE.get(), Plains.WARTHOG.get()};
        EntityType<?>[] hunters = {Plains.HYENA.get(), Plains.CHEETAH.get()};
        EntityType<?> hippo = Plains.HIPPO.get();
        EntityType<?> crocodile = Plains.CROCODILE.get();
        // The big cats, hyenas and cheetahs hunt the herds, and crocodiles whatever comes down to the water.
        tag.apply(BigCats.PREY).add(herds);
        tag.apply(Plains.CROCODILE_PREY).add(herds).add(Savanna.ZEBRA.get(), Deer.ENTITY.get(), RangeGame.MULE_DEER.get(), RangeGame.PRONGHORN.get(),
                WildBoars.ENTITY.get(), Capybaras.ENTITY.get());
        tag.apply(Plains.GRAZES_WITH_WILDEBEEST).add(Savanna.ZEBRA.get(), Plains.GAZELLE.get());
        tag.apply(Plains.WARTHOG_THREATS).add(hunters).add(crocodile, BigCats.LION.get(), BigCats.TIGER.get(), BigCats.LEOPARD.get(), BigCats.COUGAR.get(),
                EntityType.WOLF, Predators.COYOTE.get(), EntityType.SPIDER, EntityType.CREEPER).addTag(EntityTypeTags.UNDEAD);
        // It takes a Game Fence to hold a gazelle.
        tag.apply(GameFences.LEAPERS).add(Plains.GAZELLE.get());
        tag.apply(Tanning.HIDE_ANIMALS).add(Plains.GAZELLE.get(), Plains.WILDEBEEST.get());
        tag.apply(BigCats.SCENT_POST_DETERS).add(Plains.GAZELLE.get(), Plains.WARTHOG.get());
        tag.apply(Bears.SPRAY_REPELS).add(hunters).add(hippo, crocodile);
        tag.apply(Composting.MAKES_MANURE).add(herds).add(hippo);
        tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(hippo, crocodile);
        // Everything smaller keeps out of the hunters' way, and the birds that watch over a farm raise the alarm at them.
        for (var threats : List.of(Predators.THREATS, NightCritters.THREATS, Beavers.THREATS, Otters.THREATS, Hedgehogs.THREATS,
                Squirrels.THREATS, GameBirds.FLUSHES, PrairieDogs.THREATS, Porcupines.THREATS, GuineaFowl.INTRUDERS, Geese.INTRUDERS,
                Swans.POND_PREDATORS, MuskOxen.PREDATORS)) {
            tag.apply(threats).add(hunters);
        }
        for (var threats : List.of(Beavers.THREATS, Otters.THREATS, Geese.INTRUDERS, Swans.POND_PREDATORS)) {
            tag.apply(threats).add(crocodile);
        }
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        for (var plains : List.of(Plains.HIPPOS_SPAWN_IN, Plains.CROCODILES_SPAWN_IN, Plains.WILDEBEEST_SPAWN_IN, Plains.GAZELLES_SPAWN_IN,
                Plains.CHEETAHS_SPAWN_IN)) {
            tag.apply(plains).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        }
        for (var rough : List.of(Plains.WARTHOGS_SPAWN_IN, Plains.HYENAS_SPAWN_IN, Plains.HAS_TERMITE_MOUNDS)) {
            tag.apply(rough).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        }
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        compostables.add(Plains.TERMITE_SOIL, new Compostable(0.65F), false);
    }

    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(Plains.TERMITE_SOIL.get(), 6);
    }

    // --- The wild: Termite Mounds and spawns

    static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(TERMITE_MOUND, new ConfiguredFeature<>(Feature.BLOCK_COLUMN, new BlockColumnConfiguration(List.of(
                BlockColumnConfiguration.layer(ConstantInt.of(1), BlockStateProvider.simple(mound(TermiteMoundBlock.Part.BASE))),
                BlockColumnConfiguration.layer(UniformInt.of(0, 2), BlockStateProvider.simple(mound(TermiteMoundBlock.Part.MIDDLE))),
                BlockColumnConfiguration.layer(ConstantInt.of(1), BlockStateProvider.simple(mound(TermiteMoundBlock.Part.TIP)))),
                Direction.UP, BlockPredicate.ONLY_IN_AIR_PREDICATE, true)));
    }

    private static BlockState mound(TermiteMoundBlock.Part part) {
        return Plains.TERMITE_MOUND.get().defaultBlockState().setValue(TermiteMoundBlock.PART, part)
                .setValue(TermiteMoundBlock.TERMITES, TermiteMoundBlock.FULL);
    }

    static void placed(BootstrapContext<PlacedFeature> context, HolderGetter<ConfiguredFeature<?, ?>> configured) {
        context.register(TERMITE_MOUND_PLACED, new PlacedFeature(configured.getOrThrow(TERMITE_MOUND), List.of(
                RarityFilter.onAverageOnceEvery(TERMITE_MOUND_RARITY), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES),
                BlockPredicateFilter.forPredicate(BlockPredicate.allOf(BlockPredicate.matchesTag(Direction.DOWN.getNormal(), Plains.TERMITE_GROUND),
                        BlockPredicate.ONLY_IN_AIR_PREDICATE)),
                BiomeFilter.biome())));
    }

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, HolderGetter<PlacedFeature> placed) {
        context.register(SafariData.modifier("termite_mounds"), new BiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(Plains.HAS_TERMITE_MOUNDS), HolderSet.direct(placed.getOrThrow(TERMITE_MOUND_PLACED)),
                GenerationStep.Decoration.VEGETAL_DECORATION));
        SafariData.spawns(context, biomes, "wildebeest_spawns", Plains.WILDEBEEST_SPAWN_IN, Plains.WILDEBEEST.get(), 8, 4, 7);
        SafariData.spawns(context, biomes, "gazelle_spawns", Plains.GAZELLES_SPAWN_IN, Plains.GAZELLE.get(), 8, 4, 7);
        SafariData.spawns(context, biomes, "warthog_spawns", Plains.WARTHOGS_SPAWN_IN, Plains.WARTHOG.get(), 5, 2, 4);
        // Those that need water nearby have to be tried for more often to turn up as much as the others.
        SafariData.spawns(context, biomes, "hippo_spawns", Plains.HIPPOS_SPAWN_IN, Plains.HIPPO.get(), 8, 2, 4);
        SafariData.spawns(context, biomes, "crocodile_spawns", Plains.CROCODILES_SPAWN_IN, Plains.CROCODILE.get(), 6, 1, 3);
        SafariData.spawns(context, biomes, "hyena_spawns", Plains.HYENAS_SPAWN_IN, Plains.HYENA.get(), 2, 3, 5);
        SafariData.spawns(context, biomes, "cheetah_spawns", Plains.CHEETAHS_SPAWN_IN, Plains.CHEETAH.get(), 2, 1, 2);
    }

    // --- Models

    static void models(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
        ModelFile burrow = burrow(provider);
        provider.getVariantBuilder(Plains.WARTHOG_BURROW.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(burrow)
                .rotationY(((int) state.getValue(MouthedDenBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.simpleBlockItem(Plains.WARTHOG_BURROW.get(), burrow);

        ModelFile base = moundBase(provider);
        ModelFile middle = moundMiddle(provider);
        ModelFile tip = moundTip(provider);
        // One that's full of termites is crawling with them.
        ModelFile busyBase = busy(provider, base);
        ModelFile busyMiddle = busy(provider, middle);
        ModelFile busyTip = busy(provider, tip);
        provider.getVariantBuilder(Plains.TERMITE_MOUND.get()).forAllStates(state -> {
            boolean full = state.getValue(TermiteMoundBlock.TERMITES) == TermiteMoundBlock.FULL;
            return ConfiguredModel.allYRotations(switch (state.getValue(TermiteMoundBlock.PART)) {
                case BASE -> full ? busyBase : base;
                case MIDDLE -> full ? busyMiddle : middle;
                case TIP -> full ? busyTip : tip;
            }, 0, false);
        });
        provider.simpleBlockItem(Plains.TERMITE_MOUND.get(), tip);

        var items = provider.itemModels();
        items.basicItem(Plains.TERMITE_SOIL.get());
        Plains.SPAWN_EGGS.forEach(egg -> items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
    }

    private static BlockModelBuilder model(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider, String name, String earth, String top) {
        return provider.models().getBuilder(name)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/" + earth))
                .texture("earth", provider.modLoc("block/" + earth))
                .texture("top", provider.modLoc("block/" + top));
    }

    /** The Warthog Burrow, facing north: a rough heap of dry earth with a big hole in it, clods lying about, and a trodden doorstep. */
    private static ModelFile burrow(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
        BlockModelBuilder model = model(provider, "warthog_burrow", "warthog_burrow_earth", "warthog_burrow_top")
                .texture("mouth", provider.modLoc("block/warthog_burrow_mouth"));
        BearPredatorData.heap(model, -2, 0, 4, 18, 6, 18, "#earth", "#top");
        BearPredatorData.heap(model, 0, 6, 4, 16, 10, 17, "#earth", "#top");
        BearPredatorData.heap(model, 2, 10, 4, 15, 13, 14, "#earth", "#top");
        BearPredatorData.heap(model, 4, 13, 6, 11, 15, 12, "#earth", "#top");
        // The shoulders each side of the hole, and the lip over it.
        BearPredatorData.heap(model, -1, 0, -1, 2, 6, 4, "#earth", "#top");
        BearPredatorData.heap(model, 14, 0, 0, 17, 8, 4, "#earth", "#top");
        BearPredatorData.heap(model, 1, 10, 1.6F, 15, 12, 4, "#earth", "#top");
        model.element().from(2, 0, 3.8F).to(14, 10, 4).face(Direction.NORTH).texture("#mouth").uvs(0, 0, 16, 16).end().end();
        // What it threw out behind it.
        BearPredatorData.heap(model, 1, 0, -4, 15, 1, 4, "#earth", "#earth");
        BearPredatorData.heap(model, 10, 1, -3, 15, 2.4F, 0, "#earth", "#earth");
        BearPredatorData.heap(model, 2, 1, -2, 4.6F, 2.2F, 0.4F, "#earth", "#earth");
        AustralianBugData.smaller(model, 0.8F);
        return model;
    }

    private static BlockModelBuilder mound(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider, String name) {
        return model(provider, name, "termite_mound", "termite_mound_top");
    }

    /** The same part of a mound, with termites out on it. */
    private static ModelFile busy(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider, ModelFile part) {
        return provider.models().getBuilder(part.getLocation().getPath() + "_busy").parent(part)
                .texture("earth", provider.modLoc("block/termite_mound_busy"));
    }

    private static ModelFile moundBase(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
        BlockModelBuilder model = mound(provider, "termite_mound_base");
        BearPredatorData.heap(model, 0, 0, 1, 16, 5, 15, "#earth", "#top");
        BearPredatorData.heap(model, 2, 0, 0, 13, 4, 16, "#earth", "#top");
        BearPredatorData.heap(model, 1, 5, 2, 15, 11, 14, "#earth", "#top");
        BearPredatorData.heap(model, 2, 11, 2.2F, 14, 16, 13.8F, "#earth", "#top");
        // A buttress up one corner, and a small spire of its own beside it.
        BearPredatorData.heap(model, 11, 4, 11, 16.2F, 9, 16.2F, "#earth", "#top");
        BearPredatorData.heap(model, 12.4F, 9, 12.4F, 15.2F, 13, 15.2F, "#earth", "#top");
        return model;
    }

    private static ModelFile moundMiddle(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
        BlockModelBuilder model = mound(provider, "termite_mound_middle");
        BearPredatorData.heap(model, 2, 0, 2.2F, 14, 6, 13.8F, "#earth", "#top");
        BearPredatorData.heap(model, 2.6F, 6, 3, 13.2F, 16, 13, "#earth", "#top");
        BearPredatorData.heap(model, 12, 1, 4.4F, 15, 9, 8.6F, "#earth", "#top");
        BearPredatorData.heap(model, 12.6F, 9, 5.2F, 14.4F, 12, 7.6F, "#earth", "#top");
        return model;
    }

    private static ModelFile moundTip(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
        BlockModelBuilder model = mound(provider, "termite_mound_tip");
        BearPredatorData.heap(model, 2.6F, 0, 3, 13.2F, 5, 13, "#earth", "#top");
        BearPredatorData.heap(model, 4, 5, 4, 11.6F, 10, 11.4F, "#earth", "#top");
        BearPredatorData.heap(model, 5.4F, 10, 5, 10, 14, 9.8F, "#earth", "#top");
        BearPredatorData.heap(model, 6.6F, 14, 6.2F, 8.8F, 15.4F, 8.4F, "#earth", "#top");
        // A second, lower peak.
        BearPredatorData.heap(model, 10.4F, 5, 9, 13.6F, 9, 12.2F, "#earth", "#top");
        return model;
    }
}
