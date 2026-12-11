package io.github.reiko45.reikosfarming.catalog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * How far a player has got with their {@link SeedCatalog Seed Catalog}: the crops they have found (by the ID of the seed
 * that plants each one, as the Farmer's Almanac lists them), and the gifts they have had already (by the mod ID of each
 * section they filled, and {@link SeedCatalog#WHOLE} for the whole catalog). Gifts are kept apart from the crops, so a
 * section that grows (a new crop mod is added) and is then filled again doesn't give its gift twice.
 */
public record CatalogProgress(Set<ResourceLocation> found, Set<String> rewarded) {
    public static final CatalogProgress EMPTY = new CatalogProgress(Set.of(), Set.of());

    public static final Codec<CatalogProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().<Set<ResourceLocation>>xmap(Set::copyOf, List::copyOf)
                    .optionalFieldOf("found", Set.of()).forGetter(CatalogProgress::found),
            Codec.STRING.listOf().<Set<String>>xmap(Set::copyOf, List::copyOf)
                    .optionalFieldOf("rewarded", Set.of()).forGetter(CatalogProgress::rewarded))
            .apply(instance, CatalogProgress::new));

    public CatalogProgress {
        found = Set.copyOf(found);
        rewarded = Set.copyOf(rewarded);
    }

    public boolean isEmpty() {
        return found.isEmpty() && rewarded.isEmpty();
    }
}
