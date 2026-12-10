package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A tractor attachment's model. Drawn facing +z (towards the tractor) with -y up, as entity models are; the origin is on
 * the ground under the attachment's middle, and the tow ball is 1.25 blocks ahead, 10 pixels up. Every part hangs off a
 * frame on the ball, so raising the attachment tips the frame up about the hitch and keeps it on the ball.
 */
public abstract class AttachmentModel {
    /** The tow ball, in model pixels from the origin. */
    protected static final float HITCH_Y = -10.0F;
    protected static final float HITCH_Z = 20.0F;
    /** How far the frame tips up when raised. */
    private static final float RAISED_ANGLE = 17.0F * Mth.DEG_TO_RAD;

    private final ModelPart root;
    private final ModelPart frame;

    protected AttachmentModel(ModelPart root) {
        this.root = root;
        this.frame = root.getChild("frame");
    }

    /** The frame everything hangs off. */
    protected ModelPart frame() {
        return frame;
    }

    /**
     * Poses the model: {@code lift} is 0 down on the ground to 1 raised to drive on the road, {@code spin} how far its
     * wheels or reel have turned, in radians.
     */
    public void setupAnim(float lift, float spin) {
        frame.xRot = -RAISED_ANGLE * lift;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
