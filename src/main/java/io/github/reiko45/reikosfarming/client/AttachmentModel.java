package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A tractor attachment's model. Drawn facing +z (towards the tractor) with -y up, as entity models are; the origin is on
 * the ground under the attachment's middle, and the tow ball is 1.25 blocks ahead, 10 pixels up. Every part hangs off a
 * frame on the ball, so raising the attachment tips the frame up about the hitch and keeps it on the ball.
 *
 * <p>Each model has a pair of wings on its frame, {@code left_wing} (+x) and {@code right_wing} (-x), hinged at the ends
 * of its toolbar: a block more of the attachment each side, shown once a Wing Kit's on. They fold up when it's raised.
 */
public abstract class AttachmentModel {
    /** The tow ball, in model pixels from the origin. */
    protected static final float HITCH_Y = -10.0F;
    protected static final float HITCH_Z = 20.0F;
    /** How far the frame tips up when raised. */
    private static final float RAISED_ANGLE = 17.0F * Mth.DEG_TO_RAD;

    /** How far the wings fold up when it's raised: just past upright, so they lean in over the attachment. */
    private static final float WING_FOLD = 95.0F * Mth.DEG_TO_RAD;
    /** How far out the wings' hinges are from the middle, and how far each wing reaches past them, in pixels. */
    protected static final float HINGE_X = 22.0F;
    protected static final float WING_SPAN = 16.0F;

    private final ModelPart root;
    private final ModelPart frame;
    private final ModelPart leftWing;
    private final ModelPart rightWing;

    protected AttachmentModel(ModelPart root) {
        this.root = root;
        this.frame = root.getChild("frame");
        this.leftWing = frame.getChild("left_wing");
        this.rightWing = frame.getChild("right_wing");
    }

    /** The frame everything hangs off. */
    protected ModelPart frame() {
        return frame;
    }

    /** The wing on the +x side (side 1) or the -x side (side -1). */
    protected ModelPart wing(int side) {
        return side > 0 ? leftWing : rightWing;
    }

    /**
     * Poses the model: {@code lift} is 0 down on the ground to 1 raised to drive on the road, {@code spin} how far its
     * wheels or reel have turned, in radians, and {@code wings} whether it has them.
     */
    public void setupAnim(float lift, float spin, boolean wings) {
        frame.xRot = -RAISED_ANGLE * lift;
        leftWing.visible = wings;
        rightWing.visible = wings;
        leftWing.zRot = -WING_FOLD * lift; // the far end swings up (-y) over the hinge
        rightWing.zRot = WING_FOLD * lift;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
