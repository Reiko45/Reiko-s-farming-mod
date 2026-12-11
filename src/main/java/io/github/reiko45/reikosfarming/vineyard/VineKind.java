package io.github.reiko45.reikosfarming.vineyard;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What grows on a Grape Trellis: nothing yet, a red grape vine, or a green one. */
public enum VineKind implements StringRepresentable {
    NONE("none", null, null),
    RED("red", "grapeitem", () -> Vineyard.GRAPES.get()),
    GREEN("green", "greengrapeitem", () -> Vineyard.GREEN_GRAPES.get());

    private final String name;
    /** HarvestCraft 2 Crops' grape item, by path. */
    private final String harvestCraftGrapes;
    private final Supplier<Item> ownGrapes;

    VineKind(String name, String harvestCraftGrapes, Supplier<Item> ownGrapes) {
        this.name = name;
        this.harvestCraftGrapes = harvestCraftGrapes;
        this.ownGrapes = ownGrapes;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /**
     * The grapes this vine gives: HarvestCraft 2's own grapes when HarvestCraft 2 Crops is installed
     * (so there's only one kind of red and one kind of green grape in the game), otherwise this mod's.
     */
    public Item grapes() {
        if (this == NONE) {
            return Items.AIR;
        }
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, harvestCraftGrapes));
            if (item != Items.AIR) {
                return item;
            }
        }
        return ownGrapes.get();
    }

    /** The vine that {@code stack} plants, or {@link #NONE}. */
    public static VineKind planting(ItemStack stack) {
        if (stack.is(Vineyard.PLANTS_RED_GRAPES)) {
            return RED;
        }
        return stack.is(Vineyard.PLANTS_GREEN_GRAPES) ? GREEN : NONE;
    }
}
