package io.github.reiko45.reikosfarming.harvestdecor;

import net.minecraft.util.StringRepresentable;

/** What's lit inside a Carved Pumpkin: nothing, a torch's flame, or a soul torch's blue one. */
public enum PumpkinLight implements StringRepresentable {
    NONE("none", 0),
    FLAME("flame", 15),
    SOUL("soul", 10);

    private final String name;
    private final int lightLevel;

    PumpkinLight(String name, int lightLevel) {
        this.name = name;
        this.lightLevel = lightLevel;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** How brightly it lights up round it. */
    public int lightLevel() {
        return lightLevel;
    }

    public boolean isLit() {
        return this != NONE;
    }
}
