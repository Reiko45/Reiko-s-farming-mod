package io.github.reiko45.reikosfarming.harvestdecor;

import java.util.function.Supplier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

/**
 * The ornamental gourds a gourd vine on a Trellis bears, mixed: each is its own little block, set out in piles of up to three.
 */
public enum GourdKind implements StringRepresentable {
    /** Knobbly and dark green. */
    WARTY("warty"),
    /** Pear-shaped, striped green and cream. */
    STRIPED("striped"),
    /** A tan bulb with a long neck: dried, it makes a bottle. */
    BOTTLE("bottle"),
    /** A flat white saucer with a scalloped rim. */
    PATTYPAN("pattypan"),
    /** An orange cap on a striped green and white turban. */
    TURBAN("turban"),
    /** A tiny ribbed orange pumpkin, small enough for a windowsill. */
    MINI_PUMPKIN("mini_pumpkin");

    private final String name;

    GourdKind(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The block (and item) name: {@code <kind>_gourd}, or {@code mini_pumpkin}. */
    public String blockName() {
        return this == MINI_PUMPKIN ? name : name + "_gourd";
    }

    public Item item() {
        return HarvestDecor.GOURD_ITEMS.get(this).get();
    }

    public Supplier<GourdBlock> block() {
        return HarvestDecor.GOURDS.get(this);
    }

    public static GourdKind random(RandomSource random) {
        return values()[random.nextInt(values().length)];
    }
}
