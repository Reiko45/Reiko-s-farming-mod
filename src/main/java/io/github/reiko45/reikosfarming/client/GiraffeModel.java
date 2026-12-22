package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.savanna.GiraffeEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A giraffe. It paces, both legs on a side together, its neck swinging in time; and to get down to the water it has to spread its
 * front legs wide, which is when it's at its most helpless. Drawn at {@value #SCALE}.
 */
class GiraffeModel extends SafariModel<GiraffeEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("giraffe"), "main");
    static final float SCALE = 0.85F;

    private final ModelPart lowerNeck;
    private final ModelPart middleNeck;
    private final ModelPart upperNeck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;

    GiraffeModel(ModelPart root) {
        super(root);
        this.lowerNeck = body.getChild("neck1");
        this.middleNeck = lowerNeck.getChild("neck2");
        this.upperNeck = middleNeck.getChild("neck3");
        this.head = upperNeck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = body.getChild("tail");
    }

    @Override
    protected void pose(GiraffeEntity giraffe, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        if (young) {
            bigger(head, 1.25F);
        }
        float stride = walked * 0.42F;
        walk(stride, 0.5F * speed, 0.6F * speed, true);
        float swing = Mth.cos(stride * 2.0F + 0.6F) * 0.07F * speed;
        float breath = Mth.sin(age * 0.04F) * 0.015F;
        lowerNeck.xRot += swing + breath;
        upperNeck.xRot -= swing * 0.5F;
        lowerNeck.yRot = yaw * 0.25F;
        middleNeck.yRot = yaw * 0.15F;
        head.yRot = yaw * 0.45F;
        lowerNeck.xRot += pitch * 0.15F;
        head.xRot += pitch * 0.6F;
        tail.zRot = Mth.sin(age * 0.13F) * 0.2F;
        rightEar.zRot += Mth.sin(age * 0.07F) * 0.12F + flick(age, 97.0F);
        leftEar.zRot -= Mth.sin(age * 0.07F + 1.0F) * 0.12F + flick(age, 131.0F);

        float call = giraffe.getCall(partialTick);
        head.xRot -= 0.35F * call;
        lowerNeck.xRot -= 0.12F * call;

        float down = giraffe.getHeadDown(partialTick);
        if (down > 0.0F) {
            // Front legs apart, shoulders down, and the long neck all the way to the water.
            body.xRot = Mth.lerp(down, body.xRot, 0.2F);
            body.y += 2.6F * down;
            body.z += 4.3F * down;
            rightFrontLeg.zRot = 0.45F * down;
            leftFrontLeg.zRot = -0.45F * down;
            rightFrontLeg.y += 4.7F * down;
            leftFrontLeg.y += 4.7F * down;
            lowerNeck.yRot *= 1.0F - down;
            middleNeck.yRot *= 1.0F - down;
            head.yRot *= 1.0F - down;
            toward(lowerNeck, 2.35F, down);
            toward(head, -1.45F + Mth.sin(age * 0.35F) * 0.05F, down);
        }
    }

    /** A quick flick, now and again. */
    static float flick(float age, float every) {
        float t = age % every;
        return t < 6.0F ? Mth.sin(t / 6.0F * Mth.TWO_PI) * 0.35F : 0.0F;
    }
}
