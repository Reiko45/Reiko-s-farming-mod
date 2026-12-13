package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.tea.BeverageBushBlock;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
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
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Biome modifiers that belong to this mod, and the features they add: where its mobs live wild, and its wild bushes. */
public final class ModBiomeModifierProvider extends DatapackBuiltinEntriesProvider {
    /** Farm Dogs in the plains and meadows, rarer than cows: a weight of 3, alone or in pairs. */
    public static final ResourceKey<BiomeModifier> FARM_DOG_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("farm_dog_spawns"));

    /** Ducks by rivers, in swamps, plains and woods: a weight of 6, in twos to fours. */
    public static final ResourceKey<BiomeModifier> DUCK_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("duck_spawns"));

    /** A patch of ripe wild Tea Bushes on grass. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_TEA_BUSHES =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_tea_bushes"));
    /** A patch of ripe wild Coffee Bushes on grass or podzol. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_COFFEE_BUSHES =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_coffee_bushes"));
    public static final ResourceKey<PlacedFeature> WILD_TEA_BUSHES_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_tea_bushes"));
    public static final ResourceKey<PlacedFeature> WILD_COFFEE_BUSHES_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_coffee_bushes"));
    /** Wild Tea Bushes in {@code #reikosfarming:has_wild_tea_bushes}. */
    public static final ResourceKey<BiomeModifier> WILD_TEA_BUSHES_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_tea_bushes"));
    /** Wild Coffee Bushes in {@code #reikosfarming:has_wild_coffee_bushes}. */
    public static final ResourceKey<BiomeModifier> WILD_COFFEE_BUSHES_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_coffee_bushes"));
    /** A patch of wild bushes turns up in about one chunk in this many where they grow. */
    public static final int WILD_BUSH_RARITY = 8;

    private static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(Registries.CONFIGURED_FEATURE, context -> {
                context.register(WILD_TEA_BUSHES, bushPatch(TeaAndCoffee.TEA_BUSH.get()));
                context.register(WILD_COFFEE_BUSHES, bushPatch(TeaAndCoffee.COFFEE_BUSH.get()));
            })
            .add(Registries.PLACED_FEATURE, context -> {
                var configured = context.lookup(Registries.CONFIGURED_FEATURE);
                context.register(WILD_TEA_BUSHES_PLACED, wildPatch(configured.getOrThrow(WILD_TEA_BUSHES)));
                context.register(WILD_COFFEE_BUSHES_PLACED, wildPatch(configured.getOrThrow(WILD_COFFEE_BUSHES)));
            })
            .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, context -> {
                var biomes = context.lookup(Registries.BIOME);
                var placed = context.lookup(Registries.PLACED_FEATURE);
                context.register(FARM_DOG_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(FarmDogs.SPAWNS_IN), new MobSpawnSettings.SpawnerData(FarmDogs.ENTITY.get(), 3, 1, 2)));
                context.register(DUCK_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(Ducks.SPAWNS_IN), new MobSpawnSettings.SpawnerData(Ducks.ENTITY.get(), 6, 2, 4)));
                context.register(WILD_TEA_BUSHES_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(TeaAndCoffee.HAS_WILD_TEA_BUSHES), HolderSet.direct(placed.getOrThrow(WILD_TEA_BUSHES_PLACED)),
                        GenerationStep.Decoration.VEGETAL_DECORATION));
                context.register(WILD_COFFEE_BUSHES_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(TeaAndCoffee.HAS_WILD_COFFEE_BUSHES), HolderSet.direct(placed.getOrThrow(WILD_COFFEE_BUSHES_PLACED)),
                        GenerationStep.Decoration.VEGETAL_DECORATION));
            });

    public ModBiomeModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup, BUILDER, Set.of(ReikosFarming.MOD_ID));
    }

    /** Two dozen tries at a ripe bush within five blocks, each on grass or podzol with air above. */
    private static ConfiguredFeature<?, ?> bushPatch(BeverageBushBlock bush) {
        return new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(24, 5, 2, PlacementUtils.filtered(
                Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(bush.defaultBlockState().setValue(BeverageBushBlock.AGE,
                        BeverageBushBlock.MAX_AGE))),
                BlockPredicate.allOf(BlockPredicate.ONLY_IN_AIR_PREDICATE,
                        BlockPredicate.matchesBlocks(Direction.DOWN.getNormal(), List.of(Blocks.GRASS_BLOCK, Blocks.PODZOL))))));
    }

    /** Now and then, on the ground under any trees' leaves (jungle canopies would hide it from the sky). */
    private static PlacedFeature wildPatch(net.minecraft.core.Holder<ConfiguredFeature<?, ?>> feature) {
        return new PlacedFeature(feature, List.of(RarityFilter.onAverageOnceEvery(WILD_BUSH_RARITY), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), BiomeFilter.biome()));
    }
}
