package io.github.reiko45.reikosfarming.bell;

import net.minecraft.util.StringRepresentable;

/** What a Farm Bell calls the farm's helpers to do. */
public enum BellCall implements StringRepresentable {
    /** Out to their fields: Farm Golems pick and replant, Farm Dogs herd and chase pests. */
    WORK("work"),
    /** Back home: Farm Golems unload their baskets and wait by their homes, Farm Dogs sit at their spots. */
    HOME("home");

    private final String name;

    BellCall(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public BellCall other() {
        return this == WORK ? HOME : WORK;
    }
}
