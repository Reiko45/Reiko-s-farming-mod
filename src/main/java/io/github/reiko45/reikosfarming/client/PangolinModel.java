package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.nocturnal.PangolinEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A pangolin: it waddles along on its hind legs with its hands folded, held up by its tail; and there's nothing to a ball but the ball. */
class PangolinModel extends PartsModel<PangolinEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tongue;
    private final ModelPart ball;
    private final ModelPart[] tail;
    private final ModelPart[] arms;
    private final ModelPart[] hands;
    private final ModelPart[] legs;
    private final ModelPart[] feet;
    private final Posture lapping;
    private final Posture riding;

    PangolinModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.head = find("head");
        this.tongue = find("tongue");
        this.ball = find("ball");
        this.tail = new ModelPart[] {find("tail"), find("tail_middle"), find("tail_lower"), find("tail_end")};
        this.arms = pair("arm");
        this.hands = pair("hand");
        this.legs = pair("leg");
        this.feet = pair("foot");
        this.lapping = new Posture(this).move("body", 0.0F, 1.4F, 0.0F, 0.5F, 0.0F, 0.0F).turn("head", 0.15F, 0.0F, 0.0F)
                .turn("tail", -0.25F, 0.0F, 0.0F).turn("tail_middle", -0.1F, 0.0F, 0.0F);
        this.riding = new Posture(this).move("body", 0.0F, 5.4F, 0.0F, 0.1F, 0.0F, 0.0F).turn("arm", 0.0F, 0.0F, 0.7F)
                .turn("hand", 0.6F, 0.0F, 0.0F).move("leg", 0.0F, 4.4F, 0.6F, 0.75F, 0.0F, 0.7F).turn("foot", 0.3F, 0.0F, 0.0F);
    }

    @Override
    public void setupAnim(PangolinEntity pangolin, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        float curl = pangolin.getBall(partialTick);
        boolean shut = curl > 0.55F;
        ball.visible = shut;
        body.visible = !shut;
        show(!shut, legs);
        tongue.visible = pangolin.isLapping() && Mth.sin(age * 0.5F) > -0.2F;
        if (shut) {
            ball.xRot += pangolin.getTurned(partialTick);
            if (pangolin.isAsleep()) {
                float breath = 1.0F + Mth.sin(age * 0.06F) * 0.015F;
                ball.xScale = breath;
                ball.yScale = breath;
            }
            return;
        }
        float stride = walked * 1.1F;
        float swing = Math.min(speed, 1.0F);
        for (int i = 0; i < 2; i++) {
            float turn = i * Mth.PI;
            legs[i].xRot += Mth.cos(stride + turn) * 0.6F * swing;
            feet[i].xRot += Math.max(0.0F, Mth.sin(stride + turn)) * 0.5F * swing;
            arms[i].xRot += Mth.sin(age * 0.09F + i) * 0.05F;
            hands[i].zRot += Mth.sin(age * 0.21F) * 0.08F * (i == 0 ? 1.0F : -1.0F);
        }
        body.zRot += Mth.sin(stride) * 0.09F * swing;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(stride - i * 0.6F) * 0.11F * swing + Mth.sin(age * 0.05F - i * 0.5F) * 0.04F;
        }
        lapping.apply(Math.max(pangolin.getLap(partialTick), pangolin.getHeadDown(partialTick)));
        if (pangolin.isPassenger()) {
            riding.apply(1.0F);
        }
        look(head, yaw * 0.7F, pitch * 0.6F);
        // Half way there: its chin on its chest, and its tail coming up under it.
        body.xRot += curl * 1.3F;
        head.xRot += curl * 1.4F;
        for (ModelPart joint : tail) {
            joint.xRot -= curl * 0.9F;
        }
    }
}
