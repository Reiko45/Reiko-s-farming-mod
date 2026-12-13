package io.github.reiko45.reikosfarming.client;

import net.minecraft.core.Direction;

/** How far the block models drawn facing north are turned, clockwise from above, to face {@code facing}. */
final class BlockModelRotation {
    private BlockModelRotation() {
    }

    /** The same turn the blockstates give these blocks' models. */
    static int yRotation(Direction facing) {
        return ((int) facing.toYRot() + 180) % 360;
    }
}
