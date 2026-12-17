package io.github.reiko45.reikosfarming.conveying;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/**
 * Whether a Conveyor Belt turns a corner: a belt fed from one side (by another belt or an auger) and not from behind curves round from
 * that side to its front. {@link #LEFT} is fed from its left as it runs, {@link #RIGHT} from its right.
 */
public enum BeltCorner implements StringRepresentable {
    NONE,
    LEFT,
    RIGHT;

    /** The side a belt facing {@code facing} is fed from round this corner, or null if it runs straight. */
    @Nullable
    public Direction from(Direction facing) {
        return switch (this) {
            case NONE -> null;
            case LEFT -> facing.getCounterClockWise();
            case RIGHT -> facing.getClockWise();
        };
    }

    /** The other way round, as in a mirror. */
    public BeltCorner mirrored() {
        return switch (this) {
            case NONE -> NONE;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
