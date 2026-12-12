package io.github.reiko45.reikosfarming.textiles;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The two fiber crops: flax (stalks for linen and rope) and cotton (bolls for cotton cloth).
 *
 * <p>HarvestCraft 2 Crops has its own flax and cotton. When it's installed (and the integration is on), its seeds are the
 * ones that turn up in the grass, and this mod's two crops stay out of the Almanac and the Seed Catalog, so there's only one
 * flax and one cotton to collect. The Weaving Loom and the rope and string recipes take either mod's, by tag.
 */
public enum FiberKind {
    FLAX("flax", () -> Textiles.FLAX_SEEDS.get(), () -> Textiles.FLAX.get()),
    COTTON("cotton", () -> Textiles.COTTON_SEEDS.get(), () -> Textiles.COTTON.get());

    private final String name;
    private final Supplier<Item> ownSeeds;
    private final Supplier<Item> ownFiber;

    FiberKind(String name, Supplier<Item> ownSeeds, Supplier<Item> ownFiber) {
        this.name = name;
        this.ownSeeds = ownSeeds;
        this.ownFiber = ownFiber;
    }

    /** {@code flax} or {@code cotton}: the name in the {@code c:} tags, which HarvestCraft uses too. */
    public String getName() {
        return name;
    }

    /** This mod's seeds of this crop. */
    public Item seeds() {
        return ownSeeds.get();
    }

    /** What this mod's crop gives when it's ripe: flax stalks or a cotton boll. */
    public Item fiber() {
        return ownFiber.get();
    }

    /** Whether HarvestCraft 2 Crops' own flax and cotton take the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** The seeds that grass gives: HarvestCraft's when it replaces this mod's crops, otherwise this mod's. */
    public Item wildSeeds() {
        if (harvestCraftReplaces()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, name + "seeditem"));
            if (item != Items.AIR) {
                return item;
            }
        }
        return ownSeeds.get();
    }
}
