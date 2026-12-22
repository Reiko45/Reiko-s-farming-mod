package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plains.GazelleEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A gazelle: a tail that never stops wagging, long bounding strides, and four stiff legs under it when it stots. A fawn has no horns.
 * Drawn at {@value #SCALE}.
 */
class GazelleModel extends SafariModel<GazelleEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("gazelle"), "main");
    static final float SCALE = 0.62F;

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart tail;

    GazelleModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightHorn = head.getChild("right_horn1");
        this.leftHorn = head.getChild("left_horn1");
        this.tail = body.getChild("tail");
    }

    @Override
    protected void pose(GazelleEntity gazelle, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        rightHorn.visible = !young;
        leftHorn.visible = !young;
        if (young) {
            bigger(head, 1.2F);
        }
        neck.yRot = yaw * 0.45F;
        head.yRot = yaw * 0.4F;
        head.xRot += pitch * 0.4F;
        neck.xRot += pitch * 0.25F;
        rightEar.zRot += GiraffeModel.flick(age, 73.0F) * 0.6F;
        leftEar.zRot -= GiraffeModel.flick(age, 97.0F) * 0.6F;
        tail.zRot = Mth.sin(age * 0.7F) * 0.35F;

        boolean airborne = !gazelle.onGround() && !gazelle.isInWater();
        if (gazelle.isStotting()) {
            // Straight up, back arched, legs like pokers, tail up.
            neck.xRot -= 0.15F;
            tail.xRot += 1.6F;
            if (airborne) {
                body.xRot = -0.06F;
                rightFrontLeg.xRot = 0.16F;
                leftFrontLeg.xRot = 0.1F;
                rightHindLeg.xRot = -0.12F;
                leftHindLeg.xRot = -0.18F;
                rightFrontShin.xRot = 0.0F;
                leftFrontShin.xRot = 0.0F;
            }
            return;
        }
        if (airborne && speed > 0.3F) {
            // Over something: front legs tucked up, hind legs out behind.
            body.xRot = -0.12F;
            rightFrontLeg.xRot = -0.9F;
            leftFrontLeg.xRot = -0.7F;
            rightFrontShin.xRot = 1.3F;
            leftFrontShin.xRot = 1.1F;
            rightHindLeg.xRot = 0.95F;
            leftHindLeg.xRot = 0.8F;
            tail.xRot += 1.2F;
            return;
        }
        float stride = walked * 0.7F;
        walk(stride, 0.85F * speed, 0.8F * speed, false);
        body.y += Math.abs(Mth.sin(stride)) * -1.8F * speed;
        neck.xRot += Mth.cos(stride * 2.0F) * 0.07F * speed;

        float down = gazelle.getHeadDown(partialTick);
        if (down > 0.0F) {
            toward(neck, 2.35F, down);
            toward(head, -0.85F + Mth.sin(age * 0.35F) * 0.06F, down);
            neck.yRot *= 1.0F - down;
            head.yRot *= 1.0F - down;
        }
    }
}
