package io.github.reiko45.reikosfarming.conveying;

import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/** The side of a Grain Auger's intake that another auger's spout feeds it from, drawn as an elbow; or none. */
public enum FedFrom implements StringRepresentable {
    NONE(null),
    DOWN(Direction.DOWN),
    UP(Direction.UP),
    NORTH(Direction.NORTH),
    SOUTH(Direction.SOUTH),
    WEST(Direction.WEST),
    EAST(Direction.EAST);

    private final Direction direction;

    FedFrom(Direction direction) {
        this.direction = direction;
    }

    /** The side it's fed from. Not to be asked of {@link #NONE}. */
    public Direction direction() {
        return direction;
    }

    public static FedFrom of(Direction side) {
        return values()[side.ordinal() + 1];
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
