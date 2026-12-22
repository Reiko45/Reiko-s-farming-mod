package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plains.HippoEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A hippo: it waddles, lies down on its folded legs, treads water when it's afloat, and yawns, or warns you off, with a gape that
 * has those tusks in it. A calf has none yet. Drawn at {@value #SCALE}.
 */
class HippoModel extends SafariModel<HippoEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("hippo"), "main");
    static final float SCALE = 0.9F;

    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightTusk;
    private final ModelPart leftTusk;
    private final ModelPart teeth;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;

    HippoModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightTusk = jaw.getChild("right_tusk");
        this.leftTusk = jaw.getChild("left_tusk");
        this.teeth = jaw.getChild("teeth");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = body.getChild("tail");
    }

    @Override
    protected void pose(HippoEntity hippo, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        rightTusk.visible = !young;
        leftTusk.visible = !young;
        teeth.visible = !young;
        if (young) {
            bigger(head, 1.1F);
        }
        float stride = walked * 0.7F;
        walk(stride, 0.6F * speed, 0.45F * speed, false);
        body.zRot = Mth.sin(stride) * 0.035F * speed;
        head.yRot = yaw * 0.55F;
        head.xRot += pitch * 0.35F + Mth.cos(stride * 2.0F) * 0.04F * speed;
        // Its ears are never still.
        rightEar.zRot += Mth.sin(age * 0.1F) * 0.08F + GiraffeModel.flick(age, 53.0F) * 1.3F;
        leftEar.zRot -= Mth.sin(age * 0.1F + 1.0F) * 0.08F + GiraffeModel.flick(age, 67.0F) * 1.3F;
        tail.zRot = Mth.sin(age * 0.22F) * 0.2F;

        float lying = hippo.getLying(partialTick);
        if (hippo.isInWater() && !hippo.onGround()) {
            // Afloat, it paddles.
            float paddle = 1.0F - lying;
            rightFrontLeg.xRot += Mth.sin(age * 0.13F) * 0.3F * paddle;
            leftFrontLeg.xRot -= Mth.sin(age * 0.13F) * 0.3F * paddle;
            rightHindLeg.xRot -= Mth.sin(age * 0.13F + 0.7F) * 0.3F * paddle;
            leftHindLeg.xRot += Mth.sin(age * 0.13F + 0.7F) * 0.3F * paddle;
        }
        if (lying > 0.0F) {
            float breath = Mth.sin(age * 0.06F) * 0.25F;
            body.y += (5.6F + breath) * lying;
            head.y += (6.5F + breath) * lying;
            head.xRot -= 0.1F * lying;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.y += 8.0F * lying;
                toward(leg, -1.4F, lying);
            }
        }

        float down = hippo.getHeadDown(partialTick);
        head.y += 7.0F * down;
        head.xRot += 0.3F * down;
        jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.3F)) * 0.22F * down;

        float gape = Math.max(hippo.getWarning(partialTick), hippo.getCall(partialTick));
        head.xRot -= 0.5F * gape;
        head.y -= 1.0F * gape;
        jaw.xRot += (1.05F + Mth.sin(age * 0.35F) * 0.05F) * gape;
        float blow = hippo.getBlow(partialTick);
        head.xRot -= 0.35F * blow;
        jaw.xRot += 0.9F * blow * (1.0F - gape);
    }
}
