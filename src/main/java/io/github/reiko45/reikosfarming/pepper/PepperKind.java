package io.github.reiko45.reikosfarming.pepper;

import io.github.reiko45.reikosfarming.ReikosFarming;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;

/**
 * The four hot peppers, mildest first. Each grows from its own seeds on farmland, ferments in the crock into a mash, and is
 * bottled with vinegar into its own hot sauce.
 */
public enum PepperKind implements StringRepresentable {
    /** Plump green jalapeños: Mild. Wild in savannas and badlands. */
    JALAPENO("jalapeno", "jalapeno", Heat.MILD, true),
    /** Slim red chili peppers: Medium. Wild in savannas and jungles. HarvestCraft 2 Crops' chili pepper takes this one's place. */
    CHILI_PEPPER("chili_pepper", "chilipepper", Heat.MEDIUM, true),
    /** Wrinkled orange habaneros: Hot. Wild in jungles. */
    HABANERO("habanero", "habanero", Heat.HOT, true),
    /** Knobbly dark red ghost peppers: Extra Hot. Never wild: crossbred from a habanero and a chili pepper on Crop Sticks. */
    GHOST_PEPPER("ghost_pepper", "ghostpepper", Heat.EXTRA_HOT, false);

    private final String name;
    private final String commonName;
    private final Heat heat;
    private final boolean wild;

    PepperKind(String name, String commonName, Heat heat, boolean wild) {
        this.name = name;
        this.commonName = commonName;
        this.heat = heat;
        this.wild = wild;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Heat heat() {
        return heat;
    }

    /** The {@code c:crops/<name>} tag: HarvestCraft's {@code c:crops/chilipepper} for chili peppers. */
    public TagKey<Item> cropTag() {
        return common("crops/" + commonName);
    }

    /** The {@code c:seeds/<name>} tag. */
    public TagKey<Item> seedTag() {
        return common("seeds/" + commonName);
    }

    /** The {@code c:peppers/<name>} tag, as HarvestCraft sorts its peppers. */
    public TagKey<Item> pepperTag() {
        return common("peppers/" + commonName);
    }

    /** The {@code c:vegetables/<name>} tag. */
    public TagKey<Item> vegetableTag() {
        return common("vegetables/" + commonName);
    }

    /** Biomes whose grass now and then drops this pepper's seeds, or null for the ghost pepper, which is never found wild. */
    @Nullable
    public TagKey<Biome> wildBiomes() {
        return wild ? TagKey.create(Registries.BIOME, ReikosFarming.id("wild_" + name + "_biomes")) : null;
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
