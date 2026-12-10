package io.github.reiko45.reikosfarming.fertilizer;

import net.minecraft.util.StringRepresentable;

/** The three fertilizers that soak into farmland and last for a few harvests. */
public enum FertilizerType implements StringRepresentable {
    /** Crops grow faster. */
    GROWTH("growth"),
    /** Ripe crops come out silver or gold quality more often. */
    QUALITY("quality"),
    /** Ripe crops give more produce. */
    YIELD("yield");

    private final String name;

    FertilizerType(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The fertilizer item's lang key, e.g. {@code item.reikosfarming.growth_fertilizer}. */
    public String itemKey() {
        return "item.reikosfarming." + name + "_fertilizer";
    }
}
