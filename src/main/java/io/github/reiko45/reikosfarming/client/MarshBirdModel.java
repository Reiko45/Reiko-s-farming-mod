package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.shorebird.TrustingBird;
import java.util.Arrays;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * What the wetland birds' models share, over the shorebirds': a neck in a few joints that takes on a pose, a head with a bill that opens,
 * and feet that fold.
 */
public abstract class MarshBirdModel<T extends TrustingBird> extends ShoreBirdModel<T> {
    protected final ModelPart[] neck;
    protected final ModelPart head;
    protected final ModelPart jaw;
    protected final ModelPart rightFoot;
    protected final ModelPart leftFoot;
    private final ModelPart[] toHead;
    private final float bill;

    /** A bird with a neck of {@code joints} joints, that holds things {@code bill} pixels in front of its head. */
    protected MarshBirdModel(ModelPart root, int joints, float bill) {
        super(root);
        this.neck = new ModelPart[joints];
        ModelPart part = body;
        for (int i = 0; i < joints; i++) {
            part = part.getChild("neck_" + (i + 1));
            neck[i] = part;
        }
        this.head = part.getChild("head");
        this.jaw = head.getChild("jaw");
        this.toHead = Arrays.copyOf(neck, joints + 1);
        this.toHead[joints] = head;
        this.bill = bill;
        ModelPart right = rightLeg.hasChild("right_shin") ? rightLeg.getChild("right_shin") : rightLeg;
        ModelPart left = leftLeg.hasChild("left_shin") ? leftLeg.getChild("left_shin") : leftLeg;
        this.rightFoot = right.getChild("right_foot");
        this.leftFoot = left.getChild("left_foot");
    }

    @Override
    public void setupAnim(T bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(bird, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float size = bird.isBaby() ? 1.3F : 1.0F;
        head.xScale = size;
        head.yScale = size;
        head.zScale = size;
    }

    /** Bends its neck to {@code pose} (the turn of each joint, then of its head), {@code amount} of the way from how it was. */
    protected void neck(float amount, float[] pose) {
        for (int i = 0; i < neck.length; i++) {
            neck[i].xRot = Mth.lerp(amount, neck[i].xRot, pose[i]);
        }
        head.xRot = Mth.lerp(amount, head.xRot, pose[neck.length]);
    }

    /** Turns its head to look: a little with the neck, the rest with the head. */
    protected void look(float yaw, float pitch) {
        neck[neck.length - 1].yRot = yaw * 0.35F;
        head.yRot = yaw * 0.55F;
        head.xRot += pitch * 0.5F;
    }

    /** Its head goes back and forth as it walks. */
    protected void nod(float step, float moving) {
        neck[0].xRot += Mth.sin(step * 2.0F) * 0.09F * moving;
        neck[neck.length - 1].xRot -= Mth.sin(step * 2.0F) * 0.09F * moving;
    }

    /** Folds its toes back along its legs. */
    protected void feet(float amount, float turn) {
        rightFoot.xRot = turn * amount;
        leftFoot.xRot = turn * amount;
    }

    /** Kicks with one foot, then the other, its legs reaching {@code back} behind it. */
    protected void paddle(float age, float pace, float back, float reach) {
        float kick = Mth.sin(age * pace);
        rightLeg.xRot = back + kick * reach * 0.5F;
        leftLeg.xRot = back - kick * reach * 0.5F;
        rightFoot.xRot = 0.6F + kick * 0.5F;
        leftFoot.xRot = 0.6F - kick * 0.5F;
    }

    /** From 0 up to 1 and back down again between {@code from} and {@code to}, {@code at} ticks in, with a few ticks to get there. */
    protected static float during(float at, float from, float to) {
        return (float) (Mth.smoothstep(Mth.clamp((at - from) / 8.0F, 0.0F, 1.0F)) * Mth.smoothstep(Mth.clamp((to - at) / 8.0F, 0.0F, 1.0F)));
    }

    @Override
    public void translateToMouth(T bird, PoseStack pose) {
        through(pose, toHead);
        pose.translate(0.0F, -1.0F / 16.0F, -bill / 16.0F);
    }
}
