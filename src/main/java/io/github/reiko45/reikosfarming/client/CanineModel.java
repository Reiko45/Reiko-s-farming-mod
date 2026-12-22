package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * What the dogs, tame and wild, have in common: the same bones, whatever their build, and the ways a dog moves. The usual mob model space:
 * -y up, the feet at y 24, facing -z. A dog's own model gives its shape, and its poses ({@link #lie}, {@link #crouch}, {@link #lowerNose}
 * and the rest), since how far down a pose goes depends on the length of its legs. Each pose is taken as far as {@code k}, 0 to 1.
 */
abstract class CanineModel<T extends Entity> extends HierarchicalModel<T> implements MouthItemLayer.Mouth<T> {
    protected final ModelPart root;
    protected final ModelPart body;
    protected final ModelPart neck;
    protected final ModelPart head;
    protected final ModelPart jaw;
    protected final ModelPart rightEar;
    protected final ModelPart leftEar;
    protected final ModelPart rightFrontLeg;
    protected final ModelPart leftFrontLeg;
    protected final ModelPart rightFrontPaw;
    protected final ModelPart leftFrontPaw;
    protected final ModelPart rightHindLeg;
    protected final ModelPart leftHindLeg;
    protected final ModelPart rightHindShin;
    protected final ModelPart leftHindShin;
    protected final ModelPart rightHock;
    protected final ModelPart leftHock;
    protected final ModelPart rightHindPaw;
    protected final ModelPart leftHindPaw;
    protected final ModelPart tail;
    protected final ModelPart tailMiddle;
    protected final ModelPart tailTip;

    protected CanineModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.rightFrontPaw = rightFrontLeg.getChild("right_front_paw");
        this.leftFrontPaw = leftFrontLeg.getChild("left_front_paw");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightHindShin = rightHindLeg.getChild("right_hind_shin");
        this.leftHindShin = leftHindLeg.getChild("left_hind_shin");
        this.rightHock = rightHindShin.getChild("right_hock");
        this.leftHock = leftHindShin.getChild("left_hock");
        this.rightHindPaw = rightHock.getChild("right_hind_paw");
        this.leftHindPaw = leftHock.getChild("left_hind_paw");
        this.tail = body.getChild("tail");
        this.tailMiddle = tail.getChild("tail_middle");
        this.tailTip = tailMiddle.getChild("tail_tip");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** How far its jaw reaches from its hinge, for what it carries in its mouth. */
    protected float muzzle() {
        return 5.0F;
    }

    @Override
    public void translateToMouth(T animal, PoseStack pose) {
        body.translateAndRotate(pose);
        neck.translateAndRotate(pose);
        head.translateAndRotate(pose);
        jaw.translateAndRotate(pose);
        pose.translate(0.0F, -0.02F, (1.2F - muzzle()) / 16.0F);
    }

    // --- Its poses

    /** Down on its belly, its front legs out ahead of it. */
    protected abstract void lie(float k);

    /** Lying down, its chin on the ground. */
    protected abstract void restChin(float k);

    /** Low to the ground, to creep up on something. */
    protected abstract void crouch(float k);

    /** Its nose to the ground. */
    protected abstract void lowerNose(float k);

    /** Its nose to the sky. */
    protected abstract void raiseNose(float k);

    /** Up on its haunches. Only the tame ones know how. */
    protected void sit(float k) {
        lie(k);
    }

    /** Moves {@code part} {@code k} of the way by y and z, and turns it by x. */
    protected static void move(ModelPart part, float k, float y, float z, float x) {
        part.y += y * k;
        part.z += z * k;
        part.xRot += x * k;
    }

    /** The same for a pair of legs, ears or paws. */
    protected static void both(ModelPart right, ModelPart left, float k, float y, float z, float x) {
        move(right, k, y, z, x);
        move(left, k, y, z, x);
    }

    // --- How it moves

    /** Everything back where it belongs, and a big head on a young one. */
    protected void begin(float youngHead) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float scale = young ? youngHead : 1.0F;
        head.xScale = scale;
        head.yScale = scale;
        head.zScale = scale;
    }

    protected void look(float yaw, float pitch) {
        head.yRot = yaw * Mth.DEG_TO_RAD * 0.55F;
        neck.yRot = yaw * Mth.DEG_TO_RAD * 0.35F;
        head.xRot += pitch * Mth.DEG_TO_RAD * 0.8F;
    }

    /** A trot, each front leg with the hind leg on the other side; flat out it's a gallop, front legs together and hind legs together. */
    protected void trot(float limbSwing, float limbSwingAmount) {
        float amount = Math.min(1.0F, limbSwingAmount * 1.1F);
        float gallop = Mth.clamp((limbSwingAmount - 0.75F) * 4.0F, 0.0F, 1.0F);
        float step = limbSwing * 0.95F;
        stride(step, Mth.PI, 0.0F, Mth.lerp(gallop, 0.0F, 2.7F), Mth.lerp(gallop, Mth.PI, 3.1F), amount * (0.85F + 0.2F * gallop));
        body.xRot += Mth.sin(step + 0.6F) * 0.09F * amount * gallop;
        tail.xRot += 0.35F * amount;
    }

    /** An amble: both legs of one side, and then both of the other. */
    protected void amble(float limbSwing, float limbSwingAmount) {
        float amount = Math.min(1.0F, limbSwingAmount * 1.1F);
        float step = limbSwing * 0.7F;
        stride(step, 0.4F, Mth.PI + 0.4F, 0.0F, Mth.PI, amount * 0.6F);
        body.zRot = Mth.cos(step) * 0.03F * amount;
        tail.xRot += 0.3F * amount;
    }

    /** Swings its legs, each as far on in its stride as given. */
    private void stride(float step, float rightFront, float leftFront, float rightHind, float leftHind, float amount) {
        swing(rightFrontLeg, rightFrontPaw, step + rightFront, amount);
        swing(leftFrontLeg, leftFrontPaw, step + leftFront, amount);
        rightHindLeg.xRot += Mth.cos(step + rightHind) * amount;
        leftHindLeg.xRot += Mth.cos(step + leftHind) * amount;
        rightHock.xRot += Math.max(0.0F, Mth.sin(step + rightHind)) * 0.55F * amount;
        leftHock.xRot += Math.max(0.0F, Mth.sin(step + leftHind)) * 0.55F * amount;
    }

    private static void swing(ModelPart leg, ModelPart paw, float step, float amount) {
        leg.xRot += Mth.cos(step) * amount;
        paw.xRot += Math.max(0.0F, Mth.sin(step)) * 0.6F * amount;
    }

    protected void wag(float age, float speed, float width) {
        float side = Mth.sin(age * speed) * width;
        tail.yRot += side;
        tailMiddle.yRot += side * 0.6F;
        tailTip.yRot += side * 0.4F;
    }

    /** Its nose working at the ground, this way and that. */
    protected void sniff(float age) {
        neck.yRot += Mth.sin(age * 0.23F) * 0.22F;
        head.xRot += Mth.sin(age * 1.3F) * 0.05F;
    }

    protected void pant(float age, float wide) {
        jaw.xRot += (Mth.sin(age * 0.55F) + 1.0F) * wide;
    }

    /** A bark, from 1 as it starts to 0 when it's over: its head jerks up and its mouth opens. */
    protected void bark(float left) {
        if (left > 0.0F) {
            float up = Mth.sin(left * Mth.PI);
            head.xRot -= 0.3F * up;
            jaw.xRot += 0.4F * up;
        }
    }

    /** Its ears back along its neck. */
    protected void flatten(float k) {
        both(rightEar, leftEar, k, 0.0F, 0.0F, -0.9F);
    }

    /** Ears that hang go on hanging straight down, however far its head's tipped. */
    protected void hang(float tipped) {
        both(rightEar, leftEar, 1.0F, 0.0F, 0.0F, -tipped);
    }

    /** Facing somebody down: its head low, its ears back and its teeth showing. */
    protected void warn(float k) {
        move(neck, k, 0.0F, 0.0F, 0.45F);
        move(head, k, 0.0F, 0.0F, -0.45F);
        move(jaw, k, 0.0F, 0.0F, 0.22F);
        flatten(k * 0.7F);
    }

    /** Asleep, its chin on the ground and its tail round its side. */
    protected void sleep(float k, float age) {
        if (k <= 0.0F) {
            return;
        }
        lie(k);
        restChin(k);
        body.yScale = 1.0F + Mth.sin(age * 0.06F) * 0.015F * k;
        tail.yRot += 0.9F * k;
        tailMiddle.yRot += 0.6F * k;
        tailTip.yRot += 0.6F * k;
    }
}
