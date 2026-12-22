package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plains.WarthogEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A warthog: it goes down on its front knees to graze and dig, and trots off with its tail straight up like a flagpole. Its young have
 * no tusks yet. Drawn at {@value #SCALE}.
 */
class WarthogModel extends SafariModel<WarthogEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("warthog"), "main");
    static final float SCALE = 0.62F;
    /** How fast it has to be going for its tail to go up. */
    private static final float TROT = 0.45F;

    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;
    /** Its tusks and warts: only the grown have them. */
    private final ModelPart[] grown;

    WarthogModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = body.getChild("tail");
        this.grown = new ModelPart[] {head.getChild("right_tusk1"), head.getChild("left_tusk1"), head.getChild("right_low_tusk"),
                head.getChild("left_low_tusk"), head.getChild("right_wart"), head.getChild("left_wart")};
    }

    @Override
    protected void pose(WarthogEntity warthog, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        for (ModelPart part : grown) {
            part.visible = !young;
        }
        if (young) {
            bigger(head, 1.1F);
        }
        float stride = walked * 0.85F;
        walk(stride, 0.75F * speed, 0.7F * speed, false);
        body.y += Math.abs(Mth.sin(stride)) * -0.8F * speed;
        head.yRot = yaw * 0.6F;
        head.xRot += pitch * 0.35F + Mth.cos(stride * 2.0F) * 0.05F * speed;
        rightEar.zRot += GiraffeModel.flick(age, 61.0F);
        leftEar.zRot -= GiraffeModel.flick(age, 89.0F);
        float up = Mth.clamp((speed - TROT) * 4.0F, 0.0F, 1.0F);
        tail.xRot = Mth.lerp(up, tail.xRot, 2.95F);
        tail.zRot = Mth.sin(age * 0.25F) * (0.25F - 0.18F * up);

        float wallow = warthog.getWallow(partialTick);
        float digging = warthog.getDigging(partialTick);
        float kneel = Math.max(warthog.getHeadDown(partialTick), digging) * (1.0F - wallow);
        if (kneel > 0.0F) {
            // Down on its knees, rump in the air.
            body.xRot += 0.4F * kneel;
            body.y += 3.5F * kneel;
            head.y += 7.5F * kneel;
            head.z += 2.0F * kneel;
            head.xRot += (0.32F + Mth.sin(age * 0.3F) * 0.06F) * kneel + Mth.sin(age * 0.9F) * 0.22F * digging;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg}) {
                leg.y += 6.4F * kneel;
                toward(leg, -0.12F, kneel);
            }
            toward(rightFrontShin, 1.75F, kneel);
            toward(leftFrontShin, 1.75F, kneel);
        }
        if (wallow > 0.0F) {
            // Flat out in the mud, rolling from side to side.
            float roll = Mth.sin(age * 0.16F) * 0.35F * wallow;
            body.y += 9.5F * wallow;
            body.zRot = roll;
            head.y += 9.0F * wallow;
            head.zRot = roll * 0.8F;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.y += 12.5F * wallow;
                toward(leg, -1.4F, wallow);
            }
        }
        // It hooks upward with its tusks.
        float blow = warthog.getBlow(partialTick);
        head.xRot -= 0.9F * blow;
        head.zRot += 0.3F * blow;
    }
}
