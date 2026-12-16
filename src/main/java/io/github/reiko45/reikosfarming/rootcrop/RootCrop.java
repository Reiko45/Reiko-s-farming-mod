package io.github.reiko45.reikosfarming.rootcrop;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;

/**
 * The root crops grown on farmland: ginger, turmeric and wasabi, planted as a piece of their own root, and sugar beets, sown from
 * seed. Each has its own wants (see {@link RootCrops#pace}):
 *
 * <ul>
 *   <li>Ginger and turmeric come from the tropics: where it snows they only grow under Greenhouse Glass ({@code spiceNeedsWarmth},
 *       like the spice garden).</li>
 *   <li>Wasabi grows only with water right beside it, a stream or a pond's edge, and slowly out in the open sun: it wants shade, a
 *       roof or trees over it.</li>
 *   <li>Sugar beets are a cool-country crop: faster where it's cool, slower in hot, dry lands, and the frost doesn't touch them.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 Crops grows ginger too, and with it its seed is what grass drops and traders sell, so there's one ginger crop
 * to find. It has no turmeric, wasabi, saffron or sugar beets. Everything here takes either ginger, through {@code c:crops/ginger}.
 */
public enum RootCrop implements StringRepresentable {
    /** Knobbly pale-gold rhizomes under tall, reedy leaves: wild in jungles. */
    GINGER("ginger", "ginger", "gingerseeditem", 1, 4, () -> RootSpices.GINGER.get(), () -> RootSpices.GINGER.get()),
    /** Bright orange rhizomes under broad, glossy leaves: wild on savannas. */
    TURMERIC("turmeric", "turmeric", null, 1, 4, () -> RootSpices.TURMERIC.get(), () -> RootSpices.TURMERIC.get()),
    /** A thick green stem with heart-shaped leaves, grown slowly in cool, shady, running water: wild in cherry groves. */
    WASABI("wasabi", "wasabi", null, 2, 2, () -> RootSpices.WASABI.get(), () -> RootSpices.WASABI.get()),
    /** A big, pale, conical root under a rosette of leaves, full of sugar: wild in cool taigas and hills. */
    SUGAR_BEET("sugar_beet", "sugarbeet", null, 1, 4, () -> SugarBeets.SUGAR_BEET_SEEDS.get(), () -> SugarBeets.SUGAR_BEET.get());

    private final String name;
    private final String commonName;
    @Nullable
    private final String harvestCraftSeed;
    private final int traderPrice;
    private final int traderCount;
    private final Supplier<Item> planted;
    private final Supplier<Item> produce;

    RootCrop(String name, String commonName, @Nullable String harvestCraftSeed, int traderPrice, int traderCount, Supplier<Item> planted,
            Supplier<Item> produce) {
        this.name = name;
        this.commonName = commonName;
        this.harvestCraftSeed = harvestCraftSeed;
        this.traderPrice = traderPrice;
        this.traderCount = traderCount;
        this.planted = planted;
        this.produce = produce;
    }

    /** {@code ginger}, {@code turmeric}, {@code wasabi} or {@code sugar_beet}: the crop block is {@code <name>_crop}. */
    @Override
    public String getSerializedName() {
        return name;
    }

    /** The name in the {@code c:crops/<name>} tag, HarvestCraft's way: {@code sugarbeet} for sugar beets. */
    public String commonName() {
        return commonName;
    }

    /** The {@code c:crops/<name>} tag: this mod's root (or beet) is in it, and HarvestCraft's ginger too. */
    public TagKey<Item> cropTag() {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "crops/" + commonName));
    }

    /** Biomes whose grass now and then drops this crop to plant: {@code reikosfarming:wild_<name>_biomes}. */
    public TagKey<Biome> wildBiomes() {
        return TagKey.create(Registries.BIOME, ReikosFarming.id("wild_" + name + "_biomes"));
    }

    /** What plants it: the root itself, or Sugar Beet Seeds. */
    public Item planted() {
        return planted.get();
    }

    /** What a ripe plant gives: the root, or a Sugar Beet. */
    public Item produce() {
        return produce.get();
    }

    /** Emeralds a wandering trader asks for {@link #traderCount()} to plant. */
    public int traderPrice() {
        return traderPrice;
    }

    public int traderCount() {
        return traderCount;
    }

    /** Whether it only grows where it's warm: ginger and turmeric. */
    public boolean needsWarmth() {
        return this == GINGER || this == TURMERIC;
    }

    /** Whether HarvestCraft 2 Crops' own crop takes the place of this mod's: only ginger, with HarvestCraft Crops installed. */
    public boolean harvestCraftReplaces() {
        return harvestCraftSeed != null && HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What wild grass gives and traders sell: HarvestCraft's seed when its crop replaces this mod's, otherwise {@link #planted()}. */
    public Item wildCrop() {
        if (harvestCraftReplaces()) {
            Item seed = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, harvestCraftSeed));
            if (seed != Items.AIR) {
                return seed;
            }
        }
        return planted();
    }
}
