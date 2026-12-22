package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.savanna.ZebraEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A zebra: ears flicking, tail switching at the flies, and a hard pair of heels. Drawn at {@value #SCALE}. */
class ZebraModel extends SafariModel<ZebraEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("zebra"), "main");
    static final float SCALE = 0.72F;

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;

    ZebraModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = body.getChild("tail");
    }

    @Override
    protected void pose(ZebraEntity zebra, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        if (young) {
            bigger(head, 1.2F);
        }
        float stride = walked * 0.62F;
        walk(stride, 0.75F * speed, 0.8F * speed, false);
        body.y += Math.abs(Mth.sin(stride)) * -1.2F * speed;
        neck.xRot += Mth.cos(stride * 2.0F) * 0.08F * speed + pitch * 0.3F;
        neck.yRot = yaw * 0.45F;
        head.yRot = yaw * 0.35F;
        head.xRot += pitch * 0.4F;
        tail.xRot += 0.5F * speed;
        tail.zRot = Mth.sin(age * 0.2F) * (0.12F + 0.25F * Math.max(0.0F, Mth.sin(age * 0.023F)));
        rightEar.zRot += GiraffeModel.flick(age, 83.0F);
        leftEar.zRot -= GiraffeModel.flick(age, 109.0F);

        float down = zebra.getHeadDown(partialTick);
        if (down > 0.0F) {
            toward(neck, 2.3F, down);
            toward(head, -0.95F, down);
            neck.yRot *= 1.0F - down;
            head.yRot *= 1.0F - down;
            jaw.xRot += Math.abs(Mth.sin(age * 0.35F)) * 0.16F * down;
        }
        float blow = zebra.getBlow(partialTick);
        if (blow > 0.0F) {
            // Both heels.
            body.xRot += 0.3F * blow;
            body.y += 1.5F * blow;
            rightHindLeg.y -= 4.0F * blow;
            leftHindLeg.y -= 4.0F * blow;
            toward(rightHindLeg, 1.5F, blow);
            toward(leftHindLeg, 1.4F, blow);
        }
    }
}
