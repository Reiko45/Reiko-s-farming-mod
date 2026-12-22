package io.github.reiko45.reikosfarming.wildlife;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.List;
import java.util.ListIterator;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

/**
 * Keeps the common animals common. A biome only has room for so many animals, so every kind this mod adds to it leaves fewer
 * cows, sheep and pigs to find. This runs once every animal is in and makes the common ones likelier again, until they are the
 * share of a biome's animals that {@link Config#COMMON_ANIMAL_SHARE} asks for. It never adds an animal to a biome, and never makes
 * the common ones a bigger share than they'd be without this mod.
 *
 * @param animals the common animals
 */
public record CommonAnimalsModifier(HolderSet<EntityType<?>> animals) implements BiomeModifier {
    public static final MapCodec<CommonAnimalsModifier> CODEC = RegistryCodecs.homogeneousList(Registries.ENTITY_TYPE)
            .fieldOf("animals").xmap(CommonAnimalsModifier::new, CommonAnimalsModifier::animals);

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.AFTER_EVERYTHING) {
            return;
        }
        for (MobCategory category : MobCategory.values()) {
            if (category.isFriendly()) {
                balance(builder.getMobSpawnSettings().getSpawner(category), Config.COMMON_ANIMAL_SHARE.get());
            }
        }
    }

    /** Makes the common animals of one spawn list likelier, up to {@code share} of the list (less than 1, which only a list of nothing else has). */
    public void balance(List<SpawnerData> spawners, double share) {
        int all = 0;
        int common = 0;
        int ours = 0;
        for (SpawnerData spawner : spawners) {
            int weight = spawner.getWeight().asInt();
            all += weight;
            if (isCommon(spawner)) {
                common += weight;
            } else if (BuiltInRegistries.ENTITY_TYPE.getKey(spawner.type).getNamespace().equals(ReikosFarming.MOD_ID)) {
                ours += weight;
            }
        }
        if (common == 0 || ours == 0) {
            return;
        }
        double wanted = Math.min(share, (double) common / (all - ours));
        double likelier = wanted / (1.0 - wanted) * (all - common) / common;
        if (likelier <= 1.0) {
            return;
        }
        for (ListIterator<SpawnerData> each = spawners.listIterator(); each.hasNext();) {
            SpawnerData spawner = each.next();
            if (isCommon(spawner)) {
                each.set(new SpawnerData(spawner.type, (int) Math.round(spawner.getWeight().asInt() * likelier), spawner.minCount, spawner.maxCount));
            }
        }
    }

    private boolean isCommon(SpawnerData spawner) {
        return animals.contains(spawner.type.builtInRegistryHolder());
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return CODEC;
    }
}
