package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plains.WildebeestEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A wildebeest: head hung low off those high shoulders, and a rocking gallop. A calf has only the first of its horns. Drawn at
 * {@value #SCALE}.
 */
class WildebeestModel extends SafariModel<WildebeestEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("wildebeest"), "main");
    static final float SCALE = 0.7F;

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart boss;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart tail;

    WildebeestModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.boss = head.getChild("boss");
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        this.tail = body.getChild("tail");
    }

    @Override
    protected void pose(WildebeestEntity wildebeest, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        boss.visible = !young;
        rightHorn.visible = !young;
        leftHorn.visible = !young;
        if (young) {
            bigger(head, 1.15F);
        }
        float stride = walked * 0.6F;
        walk(stride, 0.75F * speed, 0.8F * speed, false);
        body.y += Math.abs(Mth.sin(stride)) * -1.5F * speed;
        body.xRot = Mth.sin(stride * 2.0F) * 0.05F * speed;
        neck.xRot += Mth.cos(stride * 2.0F) * 0.1F * speed + pitch * 0.25F;
        neck.yRot = yaw * 0.4F;
        head.yRot = yaw * 0.35F;
        head.xRot += pitch * 0.4F;
        tail.xRot += 0.7F * speed;
        tail.zRot = Mth.sin(age * 0.18F) * (0.12F + 0.25F * Math.max(0.0F, Mth.sin(age * 0.021F)));
        rightEar.zRot += GiraffeModel.flick(age, 79.0F) * 0.7F;
        leftEar.zRot -= GiraffeModel.flick(age, 101.0F) * 0.7F;

        float down = wildebeest.getHeadDown(partialTick);
        if (down > 0.0F) {
            toward(neck, 2.3F, down);
            toward(head, -0.72F + Mth.sin(age * 0.3F) * 0.05F, down);
            neck.yRot *= 1.0F - down;
            head.yRot *= 1.0F - down;
        }
        float call = wildebeest.getCall(partialTick);
        neck.xRot -= 0.4F * call;
        head.xRot -= 0.25F * call;
        // It tosses its horns.
        float blow = wildebeest.getBlow(partialTick);
        neck.xRot += 0.35F * blow;
        head.xRot += 0.4F * blow;
    }
}
