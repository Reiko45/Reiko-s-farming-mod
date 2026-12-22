package io.github.reiko45.reikosfarming.client;

import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/** What the mountain and desert animals' models have in common: building both sides at once, and standing up. */
final class ModelPoses {
    /** The right side, then the left. */
    static final boolean[] SIDES = {false, true};
    /** A sheet of hair is drawn once and seen from both sides: its front and back drawn in one place would flicker into each other. */
    static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);
    /** The same for a sheet lying flat. */
    static final Set<Direction> FLAT_FACE = Set.of(Direction.DOWN);
    /** And for one standing along an animal's side. */
    static final Set<Direction> SIDE_FACE = Set.of(Direction.WEST);
    /** All round, with no top or bottom. */
    static final Set<Direction> AROUND = Set.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);

    private ModelPoses() {
    }

    /** Swings a part of the root up (or down) about a hip at {@code hipY}, {@code hipZ} by {@code angle}, turning it as it goes. */
    static void tilt(ModelPart part, float hipY, float hipZ, float angle) {
        float y = part.y - hipY;
        float z = part.z - hipZ;
        float cos = Mth.cos(angle);
        float sin = Mth.sin(angle);
        part.y = hipY + y * cos - z * sin;
        part.z = hipZ + y * sin + z * cos;
        part.xRot += angle;
    }

    /** A walking gait: legs swinging in opposite corners. */
    static void walk(ModelPart rightFront, ModelPart leftFront, ModelPart rightHind, ModelPart leftHind, float limbSwing, float limbSwingAmount,
            float pace, float reach) {
        float amount = Math.min(1.0F, limbSwingAmount) * reach;
        rightHind.xRot += Mth.cos(limbSwing * pace) * amount;
        leftHind.xRot += Mth.cos(limbSwing * pace + Mth.PI) * amount;
        rightFront.xRot += Mth.cos(limbSwing * pace + Mth.PI) * amount;
        leftFront.xRot += Mth.cos(limbSwing * pace) * amount;
    }

    /** The two bones and the foot of a leg hung from {@code root}, one on the other. */
    static JointedLeg leg(ModelPart root, String upper, String lower, String foot, boolean kneeForward) {
        ModelPart thigh = root.getChild(upper);
        ModelPart shin = thigh.getChild(lower);
        return new JointedLeg(thigh, shin, shin.getChild(foot), kneeForward);
    }

    /**
     * Turns a head to look {@code yaw} to the side and {@code pitch} down, whichever way its neck leans: {@code neckPitch} is how far that's
     * tipped forward, with the body it's on.
     */
    static void face(ModelPart head, float neckPitch, float yaw, float pitch) {
        float sinNeck = Mth.sin(neckPitch);
        float cosNeck = Mth.cos(neckPitch);
        float sinYaw = Mth.sin(yaw);
        float cosYaw = Mth.cos(yaw);
        float sinPitch = Mth.sin(pitch);
        float cosPitch = Mth.cos(pitch);
        head.yRot = (float) Math.asin(Mth.clamp(cosNeck * sinYaw, -1.0F, 1.0F));
        head.xRot = (float) Mth.atan2(cosNeck * cosYaw * sinPitch - sinNeck * cosPitch, sinNeck * sinPitch + cosNeck * cosYaw * cosPitch);
        head.zRot = (float) Mth.atan2(-sinNeck * sinYaw, cosYaw);
    }

    /** How far through its first {@code length} ticks something is, 0 to 1, easing in and out. */
    static float ease(float ticks, float length) {
        float t = Mth.clamp(ticks / length, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
