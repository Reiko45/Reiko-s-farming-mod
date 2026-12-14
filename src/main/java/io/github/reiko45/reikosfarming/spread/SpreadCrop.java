package io.github.reiko45.reikosfarming.spread;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;

/**
 * The two crops the spreads need besides olives: chickpeas for hummus, and garlic for garlic butter, hummus and tapenade. Each is
 * planted as itself on farmland, like a potato, and turns up now and then in wild grass where it likes to grow.
 *
 * <p>HarvestCraft 2 Crops grows both, and its take the place of this mod's when it's installed; everything here takes either,
 * through {@code c:crops/<crop>}.
 */
public enum SpreadCrop implements StringRepresentable {
    /** A bushy, blue-green legume with puffy pods of one or two peas each: wild on savannas. */
    CHICKPEA("chickpea"),
    /** Flat, strappy leaves over a bulb of cloves that yellow when it's ready to lift: wild in woods. */
    GARLIC("garlic");

    private final String name;

    SpreadCrop(String name) {
        this.name = name;
    }

    /** {@code chickpea} or {@code garlic}: the item, and the name HarvestCraft and the {@code c:} tags use for it. */
    @Override
    public String getSerializedName() {
        return name;
    }

    /** HarvestCraft 2 Crops' seed of this crop ({@code chickpeaseeditem}, {@code garlicseeditem}). */
    public String harvestCraftSeed() {
        return name + "seeditem";
    }

    /** The {@code c:crops/<crop>} tag, which HarvestCraft's is in too: every recipe here asks for it. */
    public TagKey<Item> cropTag() {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "crops/" + name));
    }

    /** Biomes whose grass now and then drops this crop: {@code reikosfarming:wild_<crop>_biomes}. */
    public TagKey<Biome> wildBiomes() {
        return TagKey.create(Registries.BIOME, ReikosFarming.id("wild_" + name + "_biomes"));
    }
}
