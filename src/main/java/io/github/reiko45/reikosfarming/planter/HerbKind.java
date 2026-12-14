package io.github.reiko45.reikosfarming.planter;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;

/**
 * The five kitchen herbs. Each grows from its own seeds, on farmland or (twice as fast) in a Window Box or Planter, and turns
 * up now and then in wild grass where it likes to grow.
 */
public enum HerbKind implements StringRepresentable {
    /** Broad bright-green leaves. Wild in jungles and savannas. Pesto. */
    BASIL("basil"),
    /** Toothed leaves that creep. Wild by rivers, in swamps and woods. Mint Tea, Mojitos and Mint Juleps. */
    MINT("mint"),
    /** Curly dark-green sprigs. Wild on plains and meadows. Devilled eggs and herb butter. */
    PARSLEY("parsley"),
    /** Needle-leaved woody stems with pale blue flowers. Wild on dry hills, savannas and badlands. For roasts. */
    ROSEMARY("rosemary"),
    /** Tiny grey-green leaves and pink flowers. Wild on dry hills and meadows. For roasts. */
    THYME("thyme");

    private final String name;

    HerbKind(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The {@code c:crops/<herb>} tag, which recipes ask for, so another mod's basil or mint works too. */
    public TagKey<Item> cropTag() {
        return common("crops/" + name);
    }

    /** The {@code c:seeds/<herb>} tag. */
    public TagKey<Item> seedTag() {
        return common("seeds/" + name);
    }

    /** The {@code c:herbs/<herb>} tag. */
    public TagKey<Item> herbTag() {
        return common("herbs/" + name);
    }

    /** Biomes whose grass now and then drops this herb's seeds: {@code reikosfarming:wild_<herb>_biomes}. */
    public TagKey<Biome> wildBiomes() {
        return TagKey.create(Registries.BIOME, ReikosFarming.id("wild_" + name + "_biomes"));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
