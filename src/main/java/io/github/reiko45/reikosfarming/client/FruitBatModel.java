package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.nocturnal.FruitBatEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A fruit bat: on slow, wide wings, or hung up by its feet with them wrapped round it. */
class FruitBatModel extends PartsModel<FruitBatEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart cloak;
    private final ModelPart[] ears;
    private final ModelPart[] wings;
    private final ModelPart[] tips;
    private final Posture hanging;
    private final Posture napping;

    FruitBatModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.head = find("head");
        this.cloak = find("cloak");
        this.ears = pair("ear");
        this.wings = pair("wing");
        this.tips = pair("wing_tip");
        this.hanging = new Posture(this).turn("body", 1.5708F, 3.1416F, 0.0F).turn("head", 1.15F, 0.0F, 0.0F);
        this.napping = new Posture(this).turn("body", 1.5708F, 3.1416F, 0.0F).turn("head", 0.45F, 0.0F, 0.0F);
    }

    @Override
    public void setupAnim(FruitBatEntity bat, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        float hang = bat.getHang(partialTick);
        boolean wrapped = hang > 0.5F;
        cloak.visible = wrapped;
        show(!wrapped, wings);
        float flap = Mth.lerp(partialTick, bat.oFlap, bat.flap);
        float beat = Mth.lerp(partialTick, bat.oFlapSpeed, bat.flapSpeed);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1.0F : -1.0F;
            // The hand follows the arm, a little behind.
            wings[i].zRot += (Mth.cos(flap) * 0.75F * beat - 0.1F) * side;
            wings[i].yRot += Mth.sin(flap) * 0.12F * beat * side;
            tips[i].zRot += (Mth.cos(flap - 0.9F) * 0.6F * beat - 0.1F) * side;
            // Folding up, or opening out.
            wings[i].yRot += hang * 1.6F * side;
            ears[i].yRot += Mth.sin(age * (i == 0 ? 0.09F : 0.12F)) * 0.3F * side;
        }
        body.y += Mth.sin(flap) * 1.1F * beat;
        body.xRot -= 0.12F * (1.0F - hang);
        if (bat.isResting()) {
            napping.apply(hang);
        } else {
            hanging.apply(hang);
            if (!bat.getFruit().isEmpty()) {
                head.xRot += Mth.sin(age * 0.7F) * 0.08F;
            }
        }
        if (wrapped) {
            // It sways a little, and shrugs its cloak round it now and then.
            body.zRot += Mth.sin(age * 0.045F) * 0.05F;
            cloak.xScale = 1.0F + GiraffeModel.flick(age, 157.0F) * 0.25F;
            if (!bat.isResting()) {
                head.zRot += Mth.clamp(yaw, -60.0F, 60.0F) * Mth.DEG_TO_RAD * 0.5F;
            }
        } else {
            look(head, yaw * 0.6F, pitch * 0.6F);
        }
    }

    /** To its mouth, as posed. */
    void translateToMouth(PoseStack pose) {
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 1.6F / 16.0F, -6.0F / 16.0F);
    }
}
