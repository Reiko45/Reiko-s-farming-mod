package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.savanna.RhinoEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A rhino: head low, pawing the ground before it charges, down on its belly to wallow, and with an oxpecker hopping about on its
 * back that flies up when somebody comes. A calf has only the stub of a horn. Drawn at {@value #SCALE}.
 */
class RhinoModel extends SafariModel<RhinoEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("rhino"), "main");
    static final float SCALE = 0.85F;

    private final ModelPart head;
    private final ModelPart hornTip;
    private final ModelPart backHorn;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;
    private final ModelPart bird;
    private final ModelPart birdHead;

    RhinoModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.hornTip = head.getChild("horn_tip");
        this.backHorn = head.getChild("back_horn");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = body.getChild("tail");
        this.bird = body.getChild("bird");
        this.birdHead = bird.getChild("bird_head");
    }

    @Override
    protected void pose(RhinoEntity rhino, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        hornTip.visible = !young;
        backHorn.visible = !young;
        if (young) {
            bigger(head, 1.15F);
        }
        float stride = walked * 0.55F;
        walk(stride, 0.65F * speed, 0.6F * speed, false);
        head.yRot = yaw * 0.6F;
        head.xRot += pitch * 0.4F + Mth.cos(stride * 2.0F) * 0.05F * speed;
        rightEar.zRot += Mth.sin(age * 0.08F) * 0.15F + GiraffeModel.flick(age, 71.0F);
        leftEar.zRot -= Mth.sin(age * 0.08F + 2.0F) * 0.15F + GiraffeModel.flick(age, 103.0F);
        tail.zRot = Mth.sin(age * 0.17F) * 0.25F;

        float down = rhino.getHeadDown(partialTick);
        head.y += 4.5F * down;
        head.xRot += (0.28F + Mth.sin(age * 0.2F) * 0.04F) * down;

        float warning = rhino.getWarning(partialTick);
        if (warning > 0.0F) {
            // Head down, tail up, tearing at the ground with one foot.
            head.xRot += 0.2F * warning;
            head.y += 2.0F * warning;
            tail.xRot += 1.6F * warning;
            float paw = Mth.sin(age * 0.45F);
            rightFrontLeg.xRot += (paw * 0.55F - 0.25F) * warning;
            rightFrontShin.xRot += Math.max(0.0F, Mth.cos(age * 0.45F)) * 0.9F * warning;
        }
        float charge = rhino.getCharge(partialTick);
        head.xRot += 0.3F * charge;
        head.y += 3.0F * charge;
        tail.xRot += 1.6F * charge;
        head.xRot -= 1.1F * rhino.getBlow(partialTick);

        float wallow = rhino.getWallow(partialTick);
        if (wallow > 0.0F) {
            // Down on its belly in the mud, rolling from side to side.
            float roll = Mth.sin(age * 0.12F) * 0.16F * wallow;
            body.y += 9.0F * wallow;
            body.zRot = roll;
            head.y += 8.0F * wallow;
            head.zRot = roll * 0.7F;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.y += 13.0F * wallow;
                toward(leg, -1.35F, wallow);
            }
        }

        // The bird: hopping about up there, or away over your head.
        float gone = young ? 1.0F : rhino.getBirdGone(partialTick);
        bird.visible = gone < 1.0F;
        if (gone <= 0.0F) {
            float hop = age % 140.0F;
            bird.z += hop < 70.0F ? 0.0F : -6.0F;
            bird.y -= hop % 70.0F < 5.0F ? Mth.sin(hop % 70.0F / 5.0F * Mth.PI) * 2.5F : 0.0F;
            birdHead.xRot = Math.max(0.0F, Mth.sin(age * 0.5F)) * (Mth.sin(age * 0.05F) > 0.0F ? 0.7F : 0.0F);
            birdHead.yRot = Mth.sin(age * 0.09F) * 0.7F;
        } else {
            bird.y -= 60.0F * gone - Mth.sin(age * 1.6F) * 2.0F;
            bird.x += 45.0F * gone;
            bird.z += 30.0F * gone * gone;
            bird.zRot = Mth.sin(age * 1.6F) * 0.5F;
            bird.xRot = -0.5F;
        }
    }
}
