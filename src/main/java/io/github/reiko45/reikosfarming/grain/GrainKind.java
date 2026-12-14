package io.github.reiko45.reikosfarming.grain;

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
 * The four bread grains besides wheat. Each grows like wheat from its own grain, turns up now and then in wild grass where it
 * likes to grow, and grinds in the Grain Mill into a flour of its own for its own breads.
 *
 * <p>HarvestCraft 2 Crops has its own rye, barley and oats, which take the place of this mod's when it's installed; the mill
 * grinds either into the same flour, by tag. It has no spelt, so spelt is always this mod's.
 */
public enum GrainKind implements StringRepresentable {
    /** Tall, blue-green and hardy: wild in the taiga. Rye Bread and Pumpernickel. */
    RYE("rye", "rye", "rye"),
    /** Long-bearded heads that droop when ripe: wild on the plains. Barley Flatbread. */
    BARLEY("barley", "barley", "barley"),
    /** Loose, nodding sprays of husks: wild in woods. Oat Loaves and Oatcakes. */
    OATS("oats", "oat", "oats"),
    /** An old wheat with a tough husk: wild on meadows and windswept hills. Spelt Loaves. */
    SPELT("spelt", "spelt", null);

    private final String name;
    private final String flourName;
    @Nullable
    private final String harvestCraftName;

    GrainKind(String name, String flourName, @Nullable String harvestCraftName) {
        this.name = name;
        this.flourName = flourName;
        this.harvestCraftName = harvestCraftName;
    }

    /** {@code rye}, {@code barley}, {@code oats} or {@code spelt}: the grain's item and the name in its {@code c:} tags. */
    @Override
    public String getSerializedName() {
        return name;
    }

    /** {@code rye_flour}, {@code barley_flour}, {@code oat_flour} or {@code spelt_flour}. */
    public String flourId() {
        return flourName + "_flour";
    }

    /**
     * The name HarvestCraft 2 Crops gives its own crop of this grain ({@code ryeitem}, {@code ryeseeditem}), or null for spelt,
     * which it doesn't grow.
     */
    @Nullable
    public String harvestCraftName() {
        return harvestCraftName;
    }

    /** The {@code c:crops/<grain>} tag, which HarvestCraft's grain is in too: the mill grinds anything in it. */
    public TagKey<Item> cropTag() {
        return common("crops/" + name);
    }

    /** The {@code c:grain/<grain>} tag. */
    public TagKey<Item> grainTag() {
        return common("grain/" + name);
    }

    /** The {@code c:flour/<grain>} tag: this grain's flour, which its breads ask for. Not in {@code c:flour}. */
    public TagKey<Item> flourTag() {
        return common("flour/" + flourName);
    }

    /** Biomes whose grass now and then drops this grain: {@code reikosfarming:wild_<grain>_biomes}. */
    public TagKey<Biome> wildBiomes() {
        return TagKey.create(Registries.BIOME, ReikosFarming.id("wild_" + name + "_biomes"));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
