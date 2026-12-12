package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Biome modifiers that belong to this mod: where its mobs live wild. */
public final class ModBiomeModifierProvider extends DatapackBuiltinEntriesProvider {
    /** Farm Dogs in the plains and meadows, rarer than cows: a weight of 3, alone or in pairs. */
    public static final ResourceKey<BiomeModifier> FARM_DOG_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("farm_dog_spawns"));

    private static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, context -> context.register(FARM_DOG_SPAWNS,
                    BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                            context.lookup(Registries.BIOME).getOrThrow(FarmDogs.SPAWNS_IN),
                            new MobSpawnSettings.SpawnerData(FarmDogs.ENTITY.get(), 3, 1, 2))));

    public ModBiomeModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup, BUILDER, Set.of(ReikosFarming.MOD_ID));
    }
}
