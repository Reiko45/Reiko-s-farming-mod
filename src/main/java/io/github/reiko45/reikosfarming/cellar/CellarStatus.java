package io.github.reiko45.reikosfarming.cellar;

import net.minecraft.util.StringRepresentable;

/** What a Cellar Thermometer reads. */
public enum CellarStatus implements StringRepresentable {
    /** Red, the column high: not sealed (or not checked yet). Not a root cellar. */
    OPEN("open", 0),
    /** Orange: sealed, but too warm (too little earth around it, or a fire inside). Not a root cellar. */
    WARM("warm", 7),
    /** Blue, the column low: a working root cellar. */
    COOL("cool", 15);

    private final String name;
    private final int signal;

    CellarStatus(String name, int signal) {
        this.name = name;
        this.signal = signal;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** What a comparator reads from the thermometer. */
    public int signal() {
        return signal;
    }
}
