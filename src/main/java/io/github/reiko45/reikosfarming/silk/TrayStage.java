package io.github.reiko45.reikosfarming.silk;

import net.minecraft.util.StringRepresentable;

/**
 * Where a Silkworm Tray's batch is: nothing on it, eggs waiting to hatch, small silkworms, big ones, silkworms spinning,
 * and cocoons ready to take.
 */
public enum TrayStage implements StringRepresentable {
    EMPTY("empty"),
    EGGS("eggs"),
    SMALL("small"),
    LARGE("large"),
    SPINNING("spinning"),
    COCOONS("cocoons");

    private final String name;

    TrayStage(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Whether there are silkworms on the tray that eat leaves. */
    public boolean eating() {
        return this == SMALL || this == LARGE;
    }

    /** The stage named {@code name}, or {@link #EMPTY} for one that isn't known. */
    public static TrayStage byName(String name) {
        for (TrayStage stage : values()) {
            if (stage.name.equals(name)) {
                return stage;
            }
        }
        return EMPTY;
    }
}
