package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A big cat, whichever it is: they're all built of the same parts ({@link BigCatLayers}), and
 * so is a hyena. It prowls with its shoulders working and
 * its tail swinging, sinks flat to the ground to stalk, stretches right out in a pounce, and sleeps with its chin on its paws and
 * its tail curled round it. Roaring, it throws up its head and opens its jaws.
 */
class BigCatModel<T extends BigCatEntity> extends SafariModel<T> {
    static final ModelLayerLocation LION = layer("lion", "main");
    static final ModelLayerLocation LIONESS = layer("lion", "lioness");
    static final ModelLayerLocation TIGER = layer("tiger", "main");
    static final ModelLayerLocation LEOPARD = layer("leopard", "main");
    static final ModelLayerLocation COUGAR = layer("cougar", "main");
    static final ModelLayerLocation HYENA = layer("hyena", "main");
    /** How big each is drawn. */
    static final float LION_SCALE = 0.68F;
    static final float TIGER_SCALE = 0.7F;
    static final float LEOPARD_SCALE = 0.52F;
    static final float COUGAR_SCALE = 0.54F;
    static final float HYENA_SCALE = 0.55F;

    protected final ModelPart head;
    protected final ModelPart neck;
    protected final ModelPart jaw;
    protected final ModelPart rightEar;
    protected final ModelPart leftEar;
    protected final ModelPart tail;
    protected final ModelPart middleTail;
    protected final ModelPart tailTip;
    /** Its legs, shins and paws, in the same order. */
    protected final ModelPart[] legs;
    protected final ModelPart[] shins;
    protected final ModelPart[] paws;

    /** How far down its body, its head, and its front and hind legs go when it lies down: long legs have further to go. */
    record Rest(float body, float head, float front, float hind) {
        static final Rest CAT = new Rest(17.0F, 19.5F, 22.0F, 20.0F);
        static final Rest HYENA = new Rest(16.0F, 18.0F, 19.5F, 15.5F);
        static final Rest CHEETAH = new Rest(21.0F, 23.5F, 26.0F, 25.0F);

        /** How long its legs are, next to the other cats'. */
        float size() {
            return front / CAT.front;
        }
    }

    private final Rest rest;

    BigCatModel(ModelPart root) {
        this(root, Rest.CAT);
    }

    BigCatModel(ModelPart root, Rest rest) {
        super(root);
        this.rest = rest;
        this.head = root.getChild("head");
        this.neck = body.getChild("neck");
        this.jaw = head.getChild("jaw");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = body.getChild("tail");
        this.middleTail = tail.getChild("tail2");
        this.tailTip = middleTail.getChild("tail3");
        this.legs = new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg};
        this.shins = new ModelPart[] {rightFrontShin, leftFrontShin, rightHindShin, leftHindShin};
        this.paws = new ModelPart[] {rightFrontShin.getChild("right_front_paw"), leftFrontShin.getChild("left_front_paw"),
                rightHindShin.getChild("right_hind_paw"), leftHindShin.getChild("left_hind_paw")};
    }

    private static ModelLayerLocation layer(String cat, String layer) {
        return new ModelLayerLocation(ReikosFarming.id(cat), layer);
    }

    @Override
    protected void pose(T cat, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        if (young) {
            bigger(head, 1.3F);
        }
        float lying = cat.getLying(partialTick);
        float up = 1.0F - lying;
        float stride = walked * 0.6F;
        walk(stride, 0.7F * speed * up, 0.7F * speed * up, false);
        head.yRot = yaw * 0.7F * up;
        head.xRot = pitch * 0.7F * up;
        // Its shoulders work and its head stays level.
        body.zRot = Mth.sin(stride) * 0.03F * speed;
        tail.yRot = Mth.sin(age * 0.07F) * 0.18F + Mth.sin(stride) * 0.15F * speed;
        middleTail.yRot = Mth.sin(age * 0.07F - 0.8F) * 0.22F;
        tailTip.yRot = Mth.sin(age * 0.07F - 1.6F) * 0.3F;
        rightEar.zRot += GiraffeModel.flick(age, 113.0F) * 0.5F;
        leftEar.zRot -= GiraffeModel.flick(age, 139.0F) * 0.5F;

        float crouch = Math.max(cat.getCrouch(partialTick), cat.getWarning(partialTick) * 0.35F) * up;
        if (crouch > 0.0F) {
            // Flat to the ground, elbows up past its back, only the tip of its tail giving it away.
            sink(6.5F * rest.size() * crouch, crouch);
            head.y += 4.5F * crouch;
            head.z -= 1.5F * crouch;
            tail.xRot += 0.25F * crouch;
            tailTip.yRot += Mth.sin(age * 0.5F) * 0.5F * crouch;
        }
        float down = cat.getHeadDown(partialTick) * up;
        if (down > 0.0F) {
            // Down on its elbows to drink or eat.
            body.xRot += 0.16F * down;
            body.y += 2.0F * down;
            head.y += rest.body * down;
            head.z -= 1.0F * down;
            toward(neck, 0.7F, down);
            neck.zScale = 1.0F + 0.35F * down;
            head.xRot = Mth.lerp(down, head.xRot, 0.42F + Mth.sin(age * 0.4F) * 0.06F);
            fold(rightFrontLeg, rightFrontShin, 0.75F * down, true);
            fold(leftFrontLeg, leftFrontShin, 0.75F * down, true);
            rightFrontLeg.y += 4.6F * rest.size() * down;
            leftFrontLeg.y += 4.6F * rest.size() * down;
            jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.4F)) * 0.25F * down;
        }
        float pounce = cat.getPounce(partialTick) * up;
        if (pounce > 0.0F) {
            body.xRot = Mth.lerp(pounce, body.xRot, -0.22F);
            head.y -= 3.0F * pounce;
            jaw.xRot += 0.5F * pounce;
            toward(rightFrontLeg, -1.45F, pounce);
            toward(leftFrontLeg, -1.3F, pounce);
            toward(rightFrontShin, 0.1F, pounce);
            toward(leftFrontShin, 0.1F, pounce);
            toward(rightHindLeg, 1.05F, pounce);
            toward(leftHindLeg, 0.9F, pounce);
            toward(tail, -0.2F, pounce);
        }
        float warning = cat.getWarning(partialTick) * up;
        jaw.xRot += (0.32F + Mth.sin(age * 0.6F) * 0.05F) * warning;
        rightEar.xRot -= 0.7F * warning;
        leftEar.xRot -= 0.7F * warning;
        float call = cat.getCall(partialTick) * up;
        head.xRot -= 0.35F * call;
        jaw.xRot += (0.75F + Mth.sin(age * 1.3F) * 0.04F) * call;
        float blow = cat.getBlow(partialTick) * up;
        rightFrontLeg.xRot -= 1.6F * blow;
        rightFrontLeg.zRot += 0.35F * blow;
        jaw.xRot += 0.4F * blow;

        if (lying > 0.0F) {
            float breath = Mth.sin(age * 0.08F);
            body.y += (rest.body + breath * 0.2F) * lying;
            head.y += (rest.head + breath * 0.15F) * lying;
            head.z -= 1.0F * lying;
            head.xRot = 0.08F * lying;
            head.yRot = -0.28F * lying;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg}) {
                leg.y += rest.front * lying;
                toward(leg, -Mth.HALF_PI, lying);
            }
            for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg}) {
                leg.y += rest.hind * lying;
                toward(leg, -1.42F, lying);
            }
            rightHindLeg.x -= 1.2F * lying;
            leftHindLeg.x += 1.2F * lying;
            rightHindLeg.yRot = 0.22F * lying;
            leftHindLeg.yRot = -0.22F * lying;
            toward(tail, -0.12F, lying);
            toward(middleTail, 0.05F, lying);
            toward(tailTip, 0.05F, lying);
            tail.yRot = Mth.lerp(lying, tail.yRot, 0.55F);
            middleTail.yRot = Mth.lerp(lying, middleTail.yRot, 0.75F);
            tailTip.yRot = Mth.lerp(lying, tailTip.yRot, 0.8F);
        }
        // Crouching, drinking or lying down, its paws stay flat on the ground.
        float flat = Math.max(lying, Math.max(crouch, down) * (1.0F - pounce));
        for (int i = 0; i < paws.length; i++) {
            paws[i].xRot = -(legs[i].xRot + shins[i].xRot) * flat;
            paws[i].z -= 1.0F * lying;
        }
    }

    /** Lowers its body by {@code by}, folding its legs up under it. */
    private void sink(float by, float share) {
        body.y += by;
        head.y += by;
        for (ModelPart leg : legs) {
            leg.y += by;
            leg.xRot *= 1.0F - 0.5F * share;
        }
        fold(rightFrontLeg, rightFrontShin, 0.8F * share, true);
        fold(leftFrontLeg, leftFrontShin, 0.8F * share, true);
        fold(rightHindLeg, rightHindShin, 0.72F * share, false);
        fold(leftHindLeg, leftHindShin, 0.72F * share, false);
    }

    /** Folds a leg: a front one with its elbow back, a hind one with its knee forward. */
    private static void fold(ModelPart leg, ModelPart shin, float by, boolean front) {
        leg.xRot += front ? by : -by;
        shin.xRot += front ? -1.85F * by : 1.85F * by;
    }
}
