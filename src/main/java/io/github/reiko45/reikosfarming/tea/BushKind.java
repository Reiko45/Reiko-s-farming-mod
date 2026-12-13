package io.github.reiko45.reikosfarming.tea;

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
 * The two bushes: tea (picked for its leaves) and coffee (picked for its cherries).
 *
 * <p>HarvestCraft 2 Crops grows tea and coffee as field crops, with its own Tealeaf and Coffeebean. When it's installed
 * (and the integration is on), a ripe bush gives HarvestCraft's items instead of this mod's, so there's only one tea leaf
 * and one coffee bean in the game, and every HarvestCraft tea and coffee recipe takes what the bushes give.
 */
public enum BushKind implements StringRepresentable {
    TEA("tea", "tealeaf", "tealeafitem", () -> TeaAndCoffee.TEA_LEAVES.get(), () -> TeaAndCoffee.TEA_CUTTING.get()),
    COFFEE("coffee", "coffeebean", "coffeebeanitem", () -> TeaAndCoffee.COFFEE_CHERRIES.get(), () -> TeaAndCoffee.COFFEE_CUTTING.get());

    public static final Codec<BushKind> CODEC = StringRepresentable.fromEnum(BushKind::values);

    private final String name;
    private final String cropTag;
    private final String harvestCraftItem;
    private final Supplier<Item> ownProduce;
    private final Supplier<Item> cutting;

    BushKind(String name, String cropTag, String harvestCraftItem, Supplier<Item> ownProduce, Supplier<Item> cutting) {
        this.name = name;
        this.cropTag = cropTag;
        this.harvestCraftItem = harvestCraftItem;
        this.ownProduce = ownProduce;
        this.cutting = cutting;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** {@code tealeaf} or {@code coffeebean}: the name in HarvestCraft's {@code c:crops/<name>} tag, which this mod's produce joins. */
    public String cropTagName() {
        return cropTag;
    }

    /** This mod's Tea Leaves or Coffee Cherries. */
    public Item ownProduce() {
        return ownProduce.get();
    }

    /** The cutting that plants this bush. */
    public Item cutting() {
        return cutting.get();
    }

    /** Whether HarvestCraft 2 Crops' tea leaves and coffee beans take the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What a ripe bush gives: HarvestCraft's Tealeaf or Coffeebean when it replaces this mod's, otherwise this mod's. */
    public Item produce() {
        if (harvestCraftReplaces()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, harvestCraftItem));
            if (item != Items.AIR) {
                return item;
            }
        }
        return ownProduce.get();
    }
}
