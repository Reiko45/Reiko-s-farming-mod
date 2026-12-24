package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.swan.Swans;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * Tags, models and wild Pond Algae for swans, call ducks and Pond Algae. Kept apart from the providers so they stay readable;
 * they call {@link #items}, {@link #entities}, {@link #models}, {@link #wildAlgae} and {@link #wildAlgaePlaced}.
 */
final class SwanCallDuckData {
    private SwanCallDuckData() {
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Swans eat (and breed on) wheat and water plants: seagrass and Pond Algae. Ducks eat Pond Algae too: it's duckweed.
        tag.apply(Swans.FOOD).add(Items.WHEAT, Items.SEAGRASS, Swans.POND_ALGAE_ITEM.get());
        tag.apply(Ducks.FOOD).add(Swans.POND_ALGAE_ITEM.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> swan = Swans.ENTITY.get();
        // A swan is a cared-for farm animal, and rides in a livestock trailer like the other farm birds.
        tag.apply(AnimalCare.CARED_FOR).add(swan);
        tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(swan);
        // The young pond birds: ducklings, goslings and cygnets.
        tag.apply(Swans.YOUNG_POND_BIRDS).add(Ducks.ENTITY.get(), Geese.ENTITY.get(), swan);
        // What swans drive off and call ducks call the alarm at, and what keeps away from grown swans: foxes, wolves and wild
        // cats (ocelots, and stray cats; a pet is a friend).
        List<EntityType<?>> predators = List.of(EntityType.FOX, EntityType.WOLF, EntityType.OCELOT, EntityType.CAT);
        predators.forEach(predator -> tag.apply(Swans.POND_PREDATORS).add(predator));
        predators.forEach(predator -> tag.apply(Swans.AFRAID_OF_SWANS).add(predator));
    }

    // --- Wild Pond Algae

    /** A patch of Pond Algae on still water: a dozen tries within six blocks, each on open water. It doesn't spread. */
    static ConfiguredFeature<?, ?> wildAlgae() {
        return new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(12, 6, 1, PlacementUtils.filtered(
                Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(Swans.POND_ALGAE.get().defaultBlockState())),
                BlockPredicate.allOf(BlockPredicate.ONLY_IN_AIR_PREDICATE,
                        BlockPredicate.matchesFluids(Direction.DOWN.getNormal(), Fluids.WATER)))));
    }

    /** In about every other chunk, on the water's surface. */
    static PlacedFeature wildAlgaePlaced(net.minecraft.core.Holder<ConfiguredFeature<?, ?>> feature) {
        return new PlacedFeature(feature, List.of(RarityFilter.onAverageOnceEvery(2), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.WORLD_SURFACE_WG), BiomeFilter.biome()));
    }

    // --- Models

    static void models(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
        // Pond Algae lies flat on the water like a lily pad, turned every which way so a pond of it doesn't look tiled.
        ModelFile algae = provider.models().withExistingParent("pond_algae", provider.mcLoc("block/lily_pad"))
                .texture("texture", provider.modLoc("block/pond_algae"))
                .texture("particle", provider.modLoc("block/pond_algae"))
                .renderType("cutout");
        // (Its spread doesn't change how it looks.)
        provider.getVariantBuilder(Swans.POND_ALGAE.get()).forAllStates(state -> new ConfiguredModel[] {
                new ConfiguredModel(algae, 0, 0, false),
                new ConfiguredModel(algae, 0, 90, false),
                new ConfiguredModel(algae, 0, 180, false),
                new ConfiguredModel(algae, 0, 270, false)});
        var items = provider.itemModels();
        items.withExistingParent(Swans.POND_ALGAE_ITEM.getId().getPath(), provider.mcLoc("item/generated"))
                .texture("layer0", provider.modLoc("block/pond_algae"));
        items.withExistingParent(Swans.SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
    }
}
