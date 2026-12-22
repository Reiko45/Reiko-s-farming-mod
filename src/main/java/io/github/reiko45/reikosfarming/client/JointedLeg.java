package io.github.reiko45.reikosfarming.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;

/**
 * A leg of two bones and a foot, that bends to put the foot where it's wanted: flat on the ground however low the animal crouches, and
 * lifted clear of it as it steps. Each bone hangs from the one above it, and the uppermost from the model's root.
 */
final class JointedLeg {
    private final ModelPart upper;
    private final ModelPart lower;
    private final ModelPart foot;
    /** Whether its joint points forward, as a hind leg's knee does, or back, as a foreleg's elbow does. */
    private final boolean kneeForward;
    /** How long each bone is, and which way it runs down from its joint before it's turned. */
    private final float upperLength;
    private final float lowerLength;
    private final float upperAngle;
    private final float lowerAngle;
    /** Where the foot is from the hip, standing: how far down, and how far back. */
    private final float down;
    private final float back;

    JointedLeg(ModelPart upper, ModelPart lower, ModelPart foot, boolean kneeForward) {
        this.upper = upper;
        this.lower = lower;
        this.foot = foot;
        this.kneeForward = kneeForward;
        PartPose knee = lower.getInitialPose();
        PartPose ankle = foot.getInitialPose();
        upperLength = Mth.sqrt(knee.y * knee.y + knee.z * knee.z);
        lowerLength = Mth.sqrt(ankle.y * ankle.y + ankle.z * ankle.z);
        upperAngle = (float) Mth.atan2(knee.z, knee.y);
        lowerAngle = (float) Mth.atan2(ankle.z, ankle.y);
        float first = upper.getInitialPose().xRot + upperAngle;
        float second = upper.getInitialPose().xRot + knee.xRot + lowerAngle;
        down = upperLength * Mth.cos(first) + lowerLength * Mth.cos(second);
        back = upperLength * Mth.sin(first) + lowerLength * Mth.sin(second);
    }

    /** How long it is from hip to ankle, standing. */
    float length() {
        return down;
    }

    void setVisible(boolean visible) {
        upper.visible = visible;
    }

    ModelPart upper() {
        return upper;
    }

    ModelPart lower() {
        return lower;
    }

    /**
     * Stands on its foot with the hip {@code lowered} nearer the ground than standing, the foot {@code ahead} of where it stands and
     * {@code lifted} off the ground, all in the model's own units.
     */
    void stand(float lowered, float ahead, float lifted) {
        upper.y += lowered;
        reach(down - lowered - lifted, back - ahead);
    }

    /** Puts its ankle {@code toDown} below the hip and {@code toBack} behind it, as near as it reaches, and its foot level. */
    private void reach(float toDown, float toBack) {
        float far = Mth.clamp(Mth.sqrt(toDown * toDown + toBack * toBack), Math.abs(upperLength - lowerLength) + 0.001F, upperLength + lowerLength - 0.001F);
        float toward = (float) Mth.atan2(toBack, toDown);
        float bend = (float) Math.acos(Mth.clamp((upperLength * upperLength + far * far - lowerLength * lowerLength) / (2.0F * upperLength * far), -1.0F, 1.0F));
        float first = kneeForward ? toward - bend : toward + bend;
        float second = (float) Mth.atan2(far * Mth.sin(toward) - upperLength * Mth.sin(first), far * Mth.cos(toward) - upperLength * Mth.cos(first));
        upper.xRot = first - upperAngle;
        lower.xRot = second - lowerAngle - upper.xRot;
        foot.xRot = -upper.xRot - lower.xRot;
    }

    /** One step of a walk: {@code swing} is where in it the leg is, as an angle; {@code reach} how far it steps. */
    void step(float swing, float reach, float height, float lowered, float ahead) {
        stand(lowered, ahead + Mth.sin(swing) * reach, Math.max(0.0F, Mth.cos(swing)) * height);
    }

    /** Stretched out through the air: the whole leg swung by {@code angle}, its lower half by {@code bend} more, and its foot by {@code toes}. */
    void stretch(float amount, float angle, float bend, float toes) {
        upper.xRot = Mth.lerp(amount, upper.xRot, angle);
        lower.xRot = Mth.lerp(amount, lower.xRot, bend);
        foot.xRot = Mth.lerp(amount, foot.xRot, toes);
    }
}
