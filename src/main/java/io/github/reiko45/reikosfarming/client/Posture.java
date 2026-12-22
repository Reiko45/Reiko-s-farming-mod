package io.github.reiko45.reikosfarming.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;

/**
 * A way for an animal to hold itself: how far each of its parts moves, and turns, from how it stands. Said of a part there are two of
 * ({@code "arm"} for {@code "right_arm"} and {@code "left_arm"}), it's what the right one does, and the left one mirrors it. Put on by
 * degrees, on top of whatever it's doing, so it sits down rather than is suddenly sat.
 */
final class Posture {
    private record Move(ModelPart part, float x, float y, float z, float xRot, float yRot, float zRot) {
        void apply(float amount) {
            part.x += x * amount;
            part.y += y * amount;
            part.z += z * amount;
            part.xRot += xRot * amount;
            part.yRot += yRot * amount;
            part.zRot += zRot * amount;
        }
    }

    private final HierarchicalModel<?> model;
    private final List<Move> moves = new ArrayList<>();

    Posture(HierarchicalModel<?> model) {
        this.model = model;
    }

    /** {@code part} goes by {@code x}, {@code y}, {@code z}, and turns. */
    Posture move(String part, float x, float y, float z, float xRot, float yRot, float zRot) {
        Optional<ModelPart> one = model.getAnyDescendantWithName(part);
        if (one.isPresent()) {
            moves.add(new Move(one.get(), x, y, z, xRot, yRot, zRot));
        } else {
            moves.add(new Move(model.getAnyDescendantWithName("right_" + part).orElseThrow(), x, y, z, xRot, yRot, zRot));
            moves.add(new Move(model.getAnyDescendantWithName("left_" + part).orElseThrow(), -x, y, z, xRot, -yRot, -zRot));
        }
        return this;
    }

    /** {@code part} only turns. */
    Posture turn(String part, float xRot, float yRot, float zRot) {
        return move(part, 0.0F, 0.0F, 0.0F, xRot, yRot, zRot);
    }

    /** Holds it like this, {@code amount} (0 to 1) of the way. */
    void apply(float amount) {
        if (amount > 0.0F) {
            moves.forEach(move -> move.apply(amount));
        }
    }
}
