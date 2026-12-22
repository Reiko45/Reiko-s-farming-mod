package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.rainforest.TapirEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A tapir: its nose never still, and under water all there is of it. */
class TapirModel extends PartsModel<TapirEntity> {
    /** How far down in the water it sinks, in the model's own pixels. */
    private static final float DEPTH = 11.0F;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart snout;
    private final ModelPart snoutTip;
    private final ModelPart[] ears;
    private final ModelPart[] frontLegs;
    private final ModelPart[] frontFeet;
    private final ModelPart[] hindLegs;
    private final ModelPart[] hindFeet;
    private final Posture sleeping;
    private final Posture grazing;
    private final Posture snorkeling;

    TapirModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.neck = find("neck");
        this.head = find("head");
        this.snout = find("snout");
        this.snoutTip = find("snout_tip");
        this.ears = pair("ear");
        this.frontLegs = pair("front_leg");
        this.frontFeet = pair("front_foot");
        this.hindLegs = pair("hind_leg");
        this.hindFeet = pair("hind_foot");
        this.sleeping = new Posture(this).move("body", 0.0F, 6.2F, 0.0F, 0.0F, 0.0F, 0.0F).turn("neck", 0.3F, 0.0F, 0.0F)
                .turn("head", -0.3F, 0.0F, 0.0F).move("front_leg", 0.0F, 6.4F, -1.0F, -1.5F, 0.0F, 0.0F)
                .move("hind_leg", 0.0F, 6.6F, 0.0F, -1.45F, 0.25F, 0.0F);
        this.grazing = new Posture(this).move("neck", 0.0F, 1.5F, 0.0F, 0.75F, 0.0F, 0.0F).turn("head", 0.2F, 0.0F, 0.0F)
                .turn("snout", -0.35F, 0.0F, 0.0F).turn("snout_tip", -0.3F, 0.0F, 0.0F);
        this.snorkeling = new Posture(this).turn("neck", -0.55F, 0.0F, 0.0F).turn("head", -0.35F, 0.0F, 0.0F)
                .turn("snout", -0.85F, 0.0F, 0.0F).turn("snout_tip", -0.75F, 0.0F, 0.0F).turn("ear", 0.5F, 0.0F, 0.0F);
    }

    @Override
    public void setupAnim(TapirEntity tapir, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        root.y = 0.0F;
        float lying = tapir.getLying(partialTick);
        float under = tapir.getSnorkel(partialTick);
        float down = tapir.getHeadDown(partialTick) * (1.0F - lying) * (1.0F - under);
        float stride = walked * 0.75F;
        float swing = Math.min(speed, 1.0F) * (1.0F - lying);
        for (int i = 0; i < 2; i++) {
            float turn = i * Mth.PI;
            frontLegs[i].xRot += Mth.cos(stride + turn) * 0.7F * swing;
            frontFeet[i].xRot += Math.max(0.0F, Mth.sin(stride + turn)) * 0.7F * swing;
            hindLegs[i].xRot += Mth.cos(stride + turn + Mth.PI) * 0.7F * swing;
            hindFeet[i].xRot += Math.max(0.0F, Mth.sin(stride + turn + Mth.PI)) * 0.6F * swing;
            // Paddling to stay where it is.
            float paddle = Mth.sin(age * 0.22F + turn) * 0.45F * under;
            frontLegs[i].xRot += paddle;
            hindLegs[i].xRot -= paddle;
            ears[i].zRot += (i == 0 ? 1 : -1) * GiraffeModel.flick(age, i == 0 ? 97.0F : 131.0F) * 0.5F;
        }
        body.y += Mth.cos(stride * 2.0F) * 0.3F * swing + Mth.sin(age * 0.08F) * 0.1F;
        sleeping.apply(lying);
        grazing.apply(down);
        snorkeling.apply(under);
        if (under > 0.0F) {
            root.y += (DEPTH + Mth.sin(age * 0.09F) * 0.6F) * under;
        }
        look(neck, yaw * 0.35F * (1.0F - lying), 0.0F);
        look(head, yaw * 0.35F * (1.0F - lying), pitch * 0.7F * (1.0F - lying) * (1.0F - down) * (1.0F - under));
        // It feels its way along with its nose.
        snout.yRot += Mth.sin(age * 0.11F) * 0.16F * (1.0F - lying);
        snoutTip.yRot += Mth.sin(age * 0.11F - 0.8F) * 0.25F * (1.0F - lying);
        snoutTip.xRot += Mth.sin(age * 0.17F) * 0.12F * (1.0F - lying) + Mth.sin(age * 0.6F) * 0.18F * down;
    }
}
