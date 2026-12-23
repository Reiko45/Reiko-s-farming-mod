package io.github.reiko45.reikosfarming.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A bird's wings, which a model has twice over: folded along its sides ({@code right_wing}, {@code left_wing}), and spread, in two joints
 * ({@code right_open_wing} with its {@code right_open_wing_tip}, and the left ones). Only one pair is seen at a time: the folded ones
 * until it flaps, glides or holds its wings out, and then the open ones, which swing out from its sides as they spread.
 *
 * <p>A model calls {@link #flap} (or {@link #fold}) each time it's posed, once its parts are back at rest, and after that whatever else its
 * wings do.
 */
final class BirdWings {
    /** How far they're spread before they open. */
    private static final float OPENING = 0.05F;
    /** How far back half-open wings are swept, and their tips on them, in radians. */
    private static final float SWEEP = 1.2F;
    private static final float TIP_SWEEP = 0.9F;
    /** How high gliding wings are held, how far they beat up and down from there, and how far the tips lag behind, in radians. */
    private static final float GLIDE = 0.15F;
    private static final float BEAT = 0.75F;
    private static final float LAG = 0.35F;

    private final ModelPart rightFolded;
    private final ModelPart leftFolded;
    private final ModelPart rightOpen;
    private final ModelPart leftOpen;
    private final ModelPart rightTip;
    private final ModelPart leftTip;
    private float spread;

    BirdWings(ModelPart parent) {
        this(parent, parent);
    }

    /** With the folded wings under one part, such as its body, and the open ones under another. */
    BirdWings(ModelPart foldedParent, ModelPart openParent) {
        this.rightFolded = foldedParent.getChild("right_wing");
        this.leftFolded = foldedParent.getChild("left_wing");
        this.rightOpen = openParent.getChild("right_open_wing");
        this.leftOpen = openParent.getChild("left_open_wing");
        this.rightTip = rightOpen.getChild("right_open_wing_tip");
        this.leftTip = leftOpen.getChild("left_open_wing_tip");
    }

    /** Wings folded along its sides. */
    void fold() {
        spread = 0.0F;
        show(false);
    }

    /** Wings beating, {@code spread} from 0 (folded) to 1 (right out): {@code phase} runs through a beat every full turn, in radians. */
    void flap(float spread, float phase) {
        fold();
        pose(spread, (GLIDE + BEAT * Mth.sin(phase)) * spread, -LAG * Mth.cos(phase) * spread);
    }

    /** Wings held out still, {@code lift} radians up from level, unless they're already spread wider. */
    void hold(float spread, float lift) {
        if (spread > this.spread) {
            pose(spread, lift, 0.0F);
        }
    }

    private void pose(float spread, float lift, float tipLift) {
        this.spread = spread;
        boolean open = spread > OPENING;
        show(open);
        if (!open) {
            return;
        }
        rightOpen.zRot = lift;
        leftOpen.zRot = -lift;
        rightOpen.yRot = (1.0F - spread) * SWEEP;
        leftOpen.yRot = -rightOpen.yRot;
        rightTip.zRot = tipLift;
        leftTip.zRot = -tipLift;
        rightTip.yRot = (1.0F - spread) * TIP_SWEEP;
        leftTip.yRot = -rightTip.yRot;
    }

    private void show(boolean open) {
        rightFolded.visible = !open;
        leftFolded.visible = !open;
        rightOpen.visible = open;
        leftOpen.visible = open;
    }

    /** Moves them with the body they're on: {@code out} to each side, {@code down} and {@code back}, in pixels. */
    void move(float out, float down, float back) {
        for (ModelPart right : new ModelPart[] {rightFolded, rightOpen}) {
            right.x -= out;
            right.y += down;
            right.z += back;
        }
        for (ModelPart left : new ModelPart[] {leftFolded, leftOpen}) {
            left.x += out;
            left.y += down;
            left.z += back;
        }
    }

    /** Lets the folded ones hang out from its sides by {@code angle}, their tips dropped. */
    void droop(float angle) {
        rightFolded.zRot += angle;
        leftFolded.zRot -= angle;
    }

    /** Rocks them from side to side with a waddling body whose middle is at {@code bodyY}. */
    void rock(float bodyY, float angle) {
        float cos = Mth.cos(angle);
        float sin = Mth.sin(angle);
        for (ModelPart wing : all()) {
            float x = wing.x;
            float y = wing.y - bodyY;
            wing.x = x * cos - y * sin;
            wing.y = bodyY + x * sin + y * cos;
            wing.zRot += angle;
        }
    }

    /** Tips them up or down with a body turned about {@code bodyY}, {@code bodyZ}. */
    void tilt(float bodyY, float bodyZ, float angle) {
        for (ModelPart wing : all()) {
            ModelPoses.tilt(wing, bodyY, bodyZ, angle);
        }
    }

    /** Draws them shorter from front to back, for a body so much shorter that's drawn about z 0. */
    void shorten(float scale) {
        for (ModelPart wing : all()) {
            wing.zScale = scale;
            wing.z *= scale;
        }
    }

    private ModelPart[] all() {
        return new ModelPart[] {rightFolded, leftFolded, rightOpen, leftOpen};
    }
}
