package io.github.reiko45.reikosfarming.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** How a lizard gets about: its legs stuck out sideways and rowing along, its body and tail bending from side to side. */
final class LizardPoses {
    private LizardPoses() {
    }

    /** It crawls, two feet at opposite corners at a time, each lifted as it's brought forward. */
    static void crawl(ModelPart rightFront, ModelPart leftFront, ModelPart rightHind, ModelPart leftHind, ModelPart body, float stride,
            float amount) {
        float swing = Mth.sin(stride) * 0.5F * amount;
        rightFront.yRot = swing;
        leftFront.yRot = swing;
        rightHind.yRot = -swing;
        leftHind.yRot = -swing;
        float lift = Mth.cos(stride) * 0.3F * amount;
        rightFront.zRot = Math.max(0.0F, -lift);
        leftHind.zRot = -Math.max(0.0F, -lift);
        leftFront.zRot = -Math.max(0.0F, lift);
        rightHind.zRot = Math.max(0.0F, lift);
        body.yRot = Mth.sin(stride) * 0.12F * amount;
    }

    /** Swimming, its legs are out of the way along its sides. */
    static void tuckBack(ModelPart rightFront, ModelPart leftFront, ModelPart rightHind, ModelPart leftHind) {
        rightFront.yRot = 1.0F;
        rightHind.yRot = 1.0F;
        leftFront.yRot = -1.0F;
        leftHind.yRot = -1.0F;
    }

    /** A wave runs down its tail, from the root of it to the tip. */
    static void wave(float time, float amount, ModelPart... tail) {
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(time - i * 0.8F) * amount;
        }
    }

    /** Its tail bends round to one side. */
    static void curve(float amount, ModelPart... tail) {
        for (ModelPart part : tail) {
            part.yRot += amount;
        }
    }

    /** Lying down, by {@code amount}: a pair of legs spread, {@code spread} wider at the top and bent {@code bend} more below. */
    static void flatten(float amount, ModelPart rightUpper, ModelPart leftUpper, ModelPart rightLower, ModelPart leftLower, float spread,
            float bend) {
        rightUpper.zRot += spread * amount;
        leftUpper.zRot -= spread * amount;
        rightLower.xRot += bend * amount;
        leftLower.xRot += bend * amount;
    }
}
