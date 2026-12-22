package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wildlife.CommonAnimalsModifier;
import io.github.reiko45.reikosfarming.wildlife.Wildlife;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the balance between all the animals that live in the wild. A new animal is under these from the start. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WildlifeTests {
    private WildlifeTests() {
    }

    private static int weight(List<SpawnerData> spawners) {
        return spawners.stream().mapToInt(spawner -> spawner.getWeight().asInt()).sum();
    }

    private static double commonShare(List<SpawnerData> spawners) {
        return (double) weight(spawners.stream().filter(spawner -> spawner.type.is(Wildlife.COMMON_ANIMALS)).toList()) / weight(spawners);
    }

    private static boolean isOurs(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(ReikosFarming.MOD_ID);
    }

    /** What lives in a biome of a kind, with or without this mod's changes. */
    private static List<SpawnerData> animals(Holder<Biome> biome, MobCategory category, boolean withThisMod) {
        MobSpawnSettings settings = withThisMod ? biome.value().getMobSettings()
                : biome.value().modifiableBiomeInfo().getOriginalBiomeInfo().mobSpawnSettings();
        return settings.getMobs(category).unwrap();
    }

    @GameTest(template = "empty")
    public static void noBiomeCrowdsOutItsCommonAnimals(GameTestHelper helper) {
        int checked = 0;
        for (Holder<Biome> biome : helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).holders().toList()) {
            for (MobCategory category : List.of(MobCategory.CREATURE, MobCategory.WATER_CREATURE, MobCategory.WATER_AMBIENT)) {
                List<SpawnerData> before = animals(biome, category, false);
                List<SpawnerData> now = animals(biome, category, true);
                if (weight(before) == 0 || commonShare(before) == 0.0) {
                    continue;
                }
                double wanted = Math.min(Config.COMMON_ANIMAL_SHARE.get(), commonShare(before));
                // Weights are whole numbers, so a biome with few of them can only come near.
                helper.assertTrue(commonShare(now) >= wanted - 0.05, "%s: only %.0f%% of the %s animals are common ones, not %.0f%%"
                        .formatted(biome.getRegisteredName(), commonShare(now) * 100, category.getName(), wanted * 100));
                helper.assertTrue(now.stream().map(spawner -> spawner.type).collect(Collectors.toSet())
                        .containsAll(before.stream().map(spawner -> spawner.type).toList()), biome.getRegisteredName() + " lost an animal");
                checked++;
            }
        }
        helper.assertTrue(checked > 40, "most biomes have common animals, but only " + checked + " were checked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void commonAnimalsOnlyGetBackWhatTheyLost(GameTestHelper helper) {
        CommonAnimalsModifier modifier = new CommonAnimalsModifier(
                helper.getLevel().registryAccess().registryOrThrow(Registries.ENTITY_TYPE).getOrCreateTag(Wildlife.COMMON_ANIMALS));
        EntityType<?> wild = BuiltInRegistries.ENTITY_TYPE.stream()
                .filter(type -> isOurs(type) && type.getCategory() == MobCategory.CREATURE).findFirst().orElseThrow();

        // A cow and a sheep among a crowd: together they come to the share asked for, and stay as likely against each other.
        List<SpawnerData> crowded = new ArrayList<>(List.of(new SpawnerData(EntityType.COW, 10, 4, 4),
                new SpawnerData(EntityType.SHEEP, 20, 2, 3), new SpawnerData(wild, 170, 1, 2)));
        modifier.balance(crowded, 0.4);
        helper.assertValueEqual(crowded.stream().map(spawner -> spawner.getWeight().asInt()).toList(), List.of(38, 76, 170), "weights in a crowded biome");
        helper.assertTrue(crowded.get(1).minCount == 2 && crowded.get(1).maxCount == 3, "packs should stay as big as they were");

        // Where they were never two in five, they don't become it: one in five here, before the wild animal came.
        List<SpawnerData> rare = new ArrayList<>(List.of(new SpawnerData(EntityType.COW, 10, 4, 4),
                new SpawnerData(EntityType.RABBIT, 40, 2, 3), new SpawnerData(wild, 50, 1, 2)));
        modifier.balance(rare, 0.4);
        helper.assertValueEqual(rare.getFirst().getWeight().asInt(), 23, "the weight of an animal that was always rare");

        // Nothing changes when they have their share, when it's turned off, or in a biome this mod adds nothing to.
        for (List<SpawnerData> fine : List.of(List.of(new SpawnerData(EntityType.COW, 50, 4, 4), new SpawnerData(wild, 50, 1, 2)),
                List.of(new SpawnerData(EntityType.COW, 5, 4, 4), new SpawnerData(EntityType.RABBIT, 95, 1, 2)),
                List.of(new SpawnerData(EntityType.RABBIT, 5, 4, 4), new SpawnerData(wild, 95, 1, 2)))) {
            List<SpawnerData> after = new ArrayList<>(fine);
            modifier.balance(after, 0.4);
            helper.assertTrue(after.equals(fine), "should have been left as it was: " + fine);
        }
        List<SpawnerData> off = new ArrayList<>(List.of(new SpawnerData(EntityType.COW, 5, 4, 4), new SpawnerData(wild, 95, 1, 2)));
        modifier.balance(off, 0.0);
        helper.assertValueEqual(off.getFirst().getWeight().asInt(), 5, "the weight with commonAnimalShare turned off");
        helper.succeed();
    }
}
