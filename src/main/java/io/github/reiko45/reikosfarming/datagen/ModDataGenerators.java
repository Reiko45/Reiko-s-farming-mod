package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compat.HarvestCraftTagFixes;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.metadata.PackMetadataGenerator;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Registers the data generators run by {@code ./gradlew runData}. Output goes to
 * {@code src/generated/resources}, which is committed to the repository.
 *
 * <p>It listens for itself, so the mod class never names it: the data generators are left out of the mod's jar.
 */
@EventBusSubscriber(modid = ReikosFarming.MOD_ID)
public final class ModDataGenerators {
    private ModDataGenerators() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();
        ExistingFileHelper existingFiles = event.getExistingFileHelper();

        // The HarvestCraft tag lists are built by looking at HarvestCraft's registered blocks and
        // items, so HarvestCraft has to be loaded. Without it the generator would write empty
        // lists and delete the committed ones, so stop with a clear message instead.
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) || !HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)) {
            throw new IllegalStateException("Data generation needs Pam's HarvestCraft 2 Crops and Trees loaded."
                    + " Set harvestcraft_in_dev=true in gradle.properties and run ./gradlew runData again.");
        }

        // The mod's own data and assets (always loaded).
        PackOutput output = generator.getPackOutput();
        var blockTags = generator.addProvider(event.includeServer(), new ModBlockTagsProvider(output, lookup, existingFiles));
        generator.addProvider(event.includeServer(), new ModItemTagsProvider(output, lookup, blockTags.contentsGetter(), existingFiles));
        generator.addProvider(event.includeServer(), new ModEntityTypeTagsProvider(output, lookup, existingFiles));
        generator.addProvider(event.includeServer(), new ModPoiTypeTagsProvider(output, lookup, existingFiles));
        generator.addProvider(event.includeServer(), new ModBiomeTagsProvider(output, lookup, existingFiles));
        var datapackEntries = generator.addProvider(event.includeServer(), new ModBiomeModifierProvider(output, lookup));
        generator.addProvider(event.includeServer(), new ModDamageTypeTagsProvider(output, datapackEntries.getRegistryProvider(), existingFiles));
        generator.addProvider(event.includeServer(), new IslandData.StructureTags(output, datapackEntries.getRegistryProvider(), existingFiles));
        generator.addProvider(event.includeServer(), new ModRecipeProvider(output, lookup));
        generator.addProvider(event.includeClient(), new ModItemModelProvider(output, existingFiles));
        generator.addProvider(event.includeClient(), new ModBlockStateProvider(output, existingFiles));
        generator.addProvider(event.includeServer(), new LootTableProvider(output, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(ModBlockLootProvider::new, LootContextParamSets.BLOCK),
                        new LootTableProvider.SubProviderEntry(ModGiftLootProvider::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(ModEntityLootProvider::new, LootContextParamSets.ENTITY),
                        new LootTableProvider.SubProviderEntry(ModFishTrapLootProvider::new, LootContextParamSets.CHEST),
                        new LootTableProvider.SubProviderEntry(ModCoppiceLootProvider::new, LootContextParamSets.BLOCK),
                        new LootTableProvider.SubProviderEntry(HedgeCutterData.Loot::new, LootContextParamSets.BLOCK),
                        new LootTableProvider.SubProviderEntry(MiniAlpacaData.Loot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(BadgerMoleBoarData.Loot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(FrogCrayfishData.Loot::new, LootContextParamSets.ENTITY),
                        new LootTableProvider.SubProviderEntry(SquirrelBeaverOtterData.LeafLoot::new, LootContextParamSets.BLOCK),
                        new LootTableProvider.SubProviderEntry(SquirrelBeaverOtterData.CatchLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(ShorelineData.GiftLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(MountainDesertData.GiftLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(HighlandSteppeData.ShakeLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(DuneCatData.DiggingLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(PetData.Presents::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(JungleHunterData.Finds::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(AustralianBugData.ForageLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(ArcticReefData.GiftLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(ShowyCleanupData.GiftLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(RiverDeepData.GiftLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(WoodPetData.GiftLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(ForestWildsData.GiftLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(IslandData.GiftLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(IslandData.HoardLoot::new, LootContextParamSets.CHEST),
                        new LootTableProvider.SubProviderEntry(RiverDeepData.PotLoot::new, LootContextParamSets.CHEST),
                        new LootTableProvider.SubProviderEntry(KelpReefData.DiveLoot::new, LootContextParamSets.GIFT),
                        new LootTableProvider.SubProviderEntry(GameFishData.CatchLoot::new, LootContextParamSets.FISHING),
                        new LootTableProvider.SubProviderEntry(ArcticReefData.TideLoot::new, LootContextParamSets.CHEST),
                        new LootTableProvider.SubProviderEntry(CreepyCrawlyData.StoneLoot::new, LootContextParamSets.CHEST)), lookup));
        generator.addProvider(event.includeServer(), new ModLootModifierProvider(output, lookup));
        generator.addProvider(event.includeServer(), new ModDataMapProvider(output, lookup));
        generator.addProvider(event.includeServer(), new DrinkColorProvider(output, lookup));

        // The HarvestCraft Tag Fixes data pack.
        DataGenerator.PackGenerator tagFixes = generator.getBuiltinDatapack(
                event.includeServer(), ReikosFarming.MOD_ID, HarvestCraftTagFixes.PACK_NAME);
        tagFixes.addProvider(packOutput -> PackMetadataGenerator.forFeaturePack(packOutput,
                Component.literal("Makes Pam's HarvestCraft 2 crops work with bees, villagers and farmland like vanilla crops")));
        var fixBlockTags = tagFixes.addProvider(packOutput ->
                new HarvestCraftTagsProviders.Blocks(packOutput, lookup, existingFiles));
        tagFixes.addProvider(packOutput ->
                new HarvestCraftTagsProviders.Items(packOutput, lookup, fixBlockTags.contentsGetter(), existingFiles));
    }
}
