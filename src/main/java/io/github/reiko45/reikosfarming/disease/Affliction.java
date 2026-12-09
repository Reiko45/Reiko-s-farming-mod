package io.github.reiko45.reikosfarming.disease;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** What can be wrong with a crop. */
public enum Affliction implements StringRepresentable {
    /** A fungus: the crop stops growing, and it spreads quickly to the crops around it. */
    BLIGHT("blight"),
    /** Bugs: they eat the crop back a stage at a time, and move on to nearby crops more slowly. */
    PESTS("pests");

    public static final Codec<Affliction> CODEC = StringRepresentable.fromEnum(Affliction::values);

    private final String name;

    Affliction(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Small id for sending to clients: 1 for blight, 2 for pests (0 means healthy). */
    public byte id() {
        return (byte) (ordinal() + 1);
    }

    public static Affliction byId(byte id) {
        return id >= 1 && id <= values().length ? values()[id - 1] : null;
    }
}
