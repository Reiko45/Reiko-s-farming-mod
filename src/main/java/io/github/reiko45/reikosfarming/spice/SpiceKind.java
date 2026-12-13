package io.github.reiko45.reikosfarming.spice;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The three spice plants: a Pepper Vine (peppercorns), a Cinnamon Shrub (bark) and a Vanilla Orchid (pods).
 *
 * <p>HarvestCraft 2 Trees grows all three on tall fruit trees, with its own Peppercorn, Cinnamon and Vanillabean. When it's
 * installed (and the integration is on), a ripe spice plant gives HarvestCraft's item instead of this mod's, so there's only one
 * of each in the game and every HarvestCraft recipe that asks for them takes what the garden gives.
 */
public enum SpiceKind implements StringRepresentable {
    PEPPER("pepper", "pepper_vine", "peppercorn", "peppercornitem",
            () -> SpiceGarden.PEPPERCORNS.get(), () -> SpiceGarden.PEPPER_CUTTING.get()),
    CINNAMON("cinnamon", "cinnamon_shrub", "cinnamon", "cinnamonitem",
            () -> SpiceGarden.CINNAMON_BARK.get(), () -> SpiceGarden.CINNAMON_CUTTING.get()),
    VANILLA("vanilla", "vanilla_orchid", "vanillabean", "vanillabeanitem",
            () -> SpiceGarden.VANILLA_PODS.get(), () -> SpiceGarden.VANILLA_CUTTING.get());

    public static final Codec<SpiceKind> CODEC = StringRepresentable.fromEnum(SpiceKind::values);

    private final String name;
    private final String blockName;
    private final String cropTag;
    private final String harvestCraftItem;
    private final Supplier<Item> ownProduce;
    private final Supplier<Item> cutting;

    SpiceKind(String name, String blockName, String cropTag, String harvestCraftItem, Supplier<Item> ownProduce, Supplier<Item> cutting) {
        this.name = name;
        this.blockName = blockName;
        this.cropTag = cropTag;
        this.harvestCraftItem = harvestCraftItem;
        this.ownProduce = ownProduce;
        this.cutting = cutting;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** {@code pepper_vine}, {@code cinnamon_shrub} or {@code vanilla_orchid}: the plant's block id. */
    public String blockName() {
        return blockName;
    }

    /**
     * {@code peppercorn}, {@code cinnamon} or {@code vanillabean}: the name in HarvestCraft's {@code c:crops/<name>} tag, which
     * this mod's produce joins.
     */
    public String cropTagName() {
        return cropTag;
    }

    /** This mod's Peppercorns, Cinnamon Bark or Vanilla Pods. */
    public Item ownProduce() {
        return ownProduce.get();
    }

    /** The cutting that plants this spice. */
    public Item cutting() {
        return cutting.get();
    }

    /** Whether HarvestCraft 2 Trees' Peppercorn, Cinnamon and Vanillabean take the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What a ripe plant gives: HarvestCraft's item when it replaces this mod's, otherwise this mod's. */
    public Item produce() {
        if (harvestCraftReplaces()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, harvestCraftItem));
            if (item != Items.AIR) {
                return item;
            }
        }
        return ownProduce.get();
    }
}
