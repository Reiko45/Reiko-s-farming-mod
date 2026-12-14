package io.github.reiko45.reikosfarming.hedge;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The three hedges: hawthorn (white May blossom, red haws, thorny), blackthorn (white blossom, dusky blue sloes, thorny) and elder
 * (flat creamy flowerheads to pick as Elderflowers, or leave to ripen into Elderberries; no thorns).
 */
public enum HedgeKind implements StringRepresentable {
    HAWTHORN("hawthorn", true, null, () -> Hedgerows.HAWS.get()),
    BLACKTHORN("blackthorn", true, null, () -> Hedgerows.SLOES.get()),
    ELDER("elder", false, "elderberryitem", () -> Hedgerows.ELDERBERRIES.get());

    public static final Codec<HedgeKind> CODEC = StringRepresentable.fromEnum(HedgeKind::values);

    private final String name;
    private final boolean thorny;
    @Nullable
    private final String harvestCraftBerries;
    private final Supplier<Item> ownBerries;

    HedgeKind(String name, boolean thorny, @Nullable String harvestCraftBerries, Supplier<Item> ownBerries) {
        this.name = name;
        this.thorny = thorny;
        this.harvestCraftBerries = harvestCraftBerries;
        this.ownBerries = ownBerries;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Whether it scratches: monsters pushing into it, and anyone picking it bare-handed without Farm Overalls on. */
    public boolean thorny() {
        return thorny;
    }

    /** Whether its flowers can be picked (elderflowers), at the cost of that year's berries. */
    public boolean flowersPickable() {
        return this == ELDER;
    }

    /** This mod's own berries, whatever else is installed. */
    public Item ownBerries() {
        return ownBerries.get();
    }

    /**
     * What it gives when ripe: Haws, Sloes or Elderberries. HarvestCraft 2 Crops has its own elderberry, which an elder hedge gives
     * instead when that's installed (with the integration on), so they stack with HarvestCraft's.
     */
    public Item berries() {
        if (harvestCraftBerries != null && HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, harvestCraftBerries));
            if (item != Items.AIR) {
                return item;
            }
        }
        return ownBerries.get();
    }

    /** The grown hedge. */
    public HedgeBlock hedge() {
        return Hedgerows.hedge(this).get();
    }

    /** The whip it's planted from. */
    public HedgeWhipBlock whip() {
        return Hedgerows.whip(this).get();
    }
}
