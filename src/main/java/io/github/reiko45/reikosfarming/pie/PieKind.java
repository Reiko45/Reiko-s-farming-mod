package io.github.reiko45.reikosfarming.pie;

import java.util.Locale;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** The pies: what fills them, how filling a slice is, and what HarvestCraft calls its own pies of the kind. */
public enum PieKind {
    /** Three of one fruit and a sweetener, under a lattice. A slice is light. */
    FRUIT(2, 0.4F, "pieitem", 0xB8323F),
    /** Two of one meat and a vegetable, under a lid of pastry with steam vents. */
    MEAT(3, 0.7F, "potpieitem", 0x8C5A35),
    /** Eggs and cheese set into a custard round one filling, in an open crust. */
    QUICHE(3, 0.6F, "quicheitem", 0x5E9A3C);

    private final int sliceNutrition;
    private final float sliceSaturation;
    private final String harvestCraftSuffix;
    private final int defaultColor;

    PieKind(int sliceNutrition, float sliceSaturation, String harvestCraftSuffix, int defaultColor) {
        this.sliceNutrition = sliceNutrition;
        this.sliceSaturation = sliceSaturation;
        this.harvestCraftSuffix = harvestCraftSuffix;
        this.defaultColor = defaultColor;
    }

    /** The baked pie's id: {@code fruit_pie}, {@code meat_pie} or {@code quiche}. The raw one's is {@code raw_} and this. */
    public String id() {
        return this == QUICHE ? "quiche" : name().toLowerCase(Locale.ROOT) + "_pie";
    }

    public int sliceNutrition() {
        return sliceNutrition;
    }

    public float sliceSaturation() {
        return sliceSaturation;
    }

    /**
     * What HarvestCraft's own pies of this kind end in, after the name of what's in them: {@code cherrypieitem},
     * {@code beefpotpieitem}, {@code asparagusquicheitem}.
     */
    public String harvestCraftSuffix() {
        return harvestCraftSuffix;
    }

    /** The colour of a filling nobody knows (a pie from a command), as 0xRRGGBB. */
    public int defaultColor() {
        return defaultColor;
    }

    public DeferredItem<RawPieItem> raw() {
        return Pies.RAW.get(this);
    }

    public DeferredBlock<PieBlock> block() {
        return Pies.BLOCKS.get(this);
    }

    public DeferredItem<PieItem> item() {
        return Pies.ITEMS.get(this);
    }
}
