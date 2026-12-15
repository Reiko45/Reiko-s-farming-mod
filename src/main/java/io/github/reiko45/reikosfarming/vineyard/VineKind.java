package io.github.reiko45.reikosfarming.vineyard;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What grows on a Trellis: nothing yet, a red grape vine, a green one, a hop bine, a melon or cantaloupe vine, or an ornamental
 * gourd vine. Melons and cantaloupes are greenhouse fruit: they grow best indoors (see {@code GreenhouseFruits}).
 */
public enum VineKind implements StringRepresentable {
    NONE("none", null, null),
    RED("red", "grapeitem", () -> Vineyard.GRAPES.get()),
    GREEN("green", "greengrapeitem", () -> Vineyard.GREEN_GRAPES.get()),
    /** Hops for the brewery. HarvestCraft 2 has no hops, so they're always this mod's. */
    HOPS("hops", null, () -> Brewing.HOPS.get()),
    /** Small melons hanging in slings, picked as slices. Vanilla's melons, so always the same. */
    MELON("melon", null, () -> Items.MELON_SLICE),
    /** Netted cantaloupes: HarvestCraft 2's when Crops is installed. */
    CANTALOUPE("cantaloupe", "cantaloupeitem", () -> GreenhouseFruits.CANTALOUPE.get()),
    /** Ornamental gourds of every kind, mixed (see {@code GourdKind}): for autumn decorations, not for eating. */
    GOURD("gourd", null, () -> io.github.reiko45.reikosfarming.harvestdecor.GourdKind.WARTY.item());

    private final String name;
    /** HarvestCraft 2 Crops' item for the same produce, by path; null if it has none. */
    @Nullable
    private final String harvestCraftProduce;
    private final Supplier<Item> ownProduce;

    VineKind(String name, @Nullable String harvestCraftProduce, Supplier<Item> ownProduce) {
        this.name = name;
        this.harvestCraftProduce = harvestCraftProduce;
        this.ownProduce = ownProduce;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Whether this is a melon or cantaloupe vine: greenhouse fruit, which grows best indoors. */
    public boolean isGreenhouseFruit() {
        return this == MELON || this == CANTALOUPE;
    }

    /** How many a ripe vine gives when it's picked: three to five melon slices, or two or three of anything else. */
    public int pickCount(RandomSource random) {
        return this == MELON ? 3 + random.nextInt(3) : 2 + random.nextInt(2);
    }

    /** Whether this is a grape vine (red or green), rather than hops or nothing. */
    public boolean isGrape() {
        return this == RED || this == GREEN;
    }

    /**
     * What this vine gives when it's picked: grapes, hops, melon slices or cantaloupes. For grapes and
     * cantaloupes, HarvestCraft 2's own when HarvestCraft 2 Crops is installed (so there's only one kind
     * of each in the game), otherwise this mod's.
     */
    public Item produce() {
        if (this == NONE) {
            return Items.AIR;
        }
        if (harvestCraftProduce != null && HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, harvestCraftProduce));
            if (item != Items.AIR) {
                return item;
            }
        }
        return ownProduce.get();
    }

    /** The vine that {@code stack} plants, or {@link #NONE}. */
    public static VineKind planting(ItemStack stack) {
        if (stack.is(Vineyard.PLANTS_RED_GRAPES)) {
            return RED;
        }
        if (stack.is(Vineyard.PLANTS_GREEN_GRAPES)) {
            return GREEN;
        }
        if (stack.is(GreenhouseFruits.PLANTS_MELONS)) {
            return MELON;
        }
        if (stack.is(GreenhouseFruits.PLANTS_CANTALOUPES)) {
            return CANTALOUPE;
        }
        if (stack.is(io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.PLANTS_GOURDS)) {
            return GOURD;
        }
        return stack.is(Vineyard.PLANTS_HOPS) ? HOPS : NONE;
    }
}
