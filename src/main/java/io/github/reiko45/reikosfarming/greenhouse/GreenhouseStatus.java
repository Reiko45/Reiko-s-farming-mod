package io.github.reiko45.reikosfarming.greenhouse;

import net.minecraft.util.StringRepresentable;

/** The light on a Greenhouse Controller's screen. */
public enum GreenhouseStatus implements StringRepresentable {
    /** Red: not sealed (or not checked yet). No climate control. */
    OPEN("open", 0),
    /** Amber: sealed, but less than half the roof is greenhouse glass. No climate control. */
    NO_GLASS("no_glass", 7),
    /** Green: sealed with a glass roof. Climate control is on. */
    WORKING("working", 15);

    private final String name;
    private final int signal;

    GreenhouseStatus(String name, int signal) {
        this.name = name;
        this.signal = signal;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** What a comparator reads from the controller, so a greenhouse left open can ring an alarm. */
    public int signal() {
        return signal;
    }
}
