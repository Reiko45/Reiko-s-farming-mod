package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.rainforest.DartFrogEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A poison dart frog: creeping along, or stretched right out in a hop, and its throat always going. */
class DartFrogModel extends PartsModel<DartFrogEntity> {
    private final ModelPart head;
    private final ModelPart throat;
    private final ModelPart tadpole;
    private final ModelPart[] frontLegs;
    private final ModelPart[] hindLegs;
    private final Posture leaping;
    private final Posture sleeping;

    DartFrogModel(ModelPart root) {
        super(root);
        this.head = find("head");
        this.throat = find("throat");
        this.tadpole = find("tadpole");
        this.frontLegs = pair("front_leg");
        this.hindLegs = pair("hind_leg");
        this.leaping = new Posture(this).turn("body", -0.25F, 0.0F, 0.0F).turn("hind_leg", 1.0F, 0.0F, 0.0F)
                .turn("hind_foot", 1.3F, 0.0F, 0.0F).turn("front_leg", 0.9F, 0.0F, 0.0F);
        this.sleeping = new Posture(this).move("body", 0.0F, 0.6F, 0.0F, 0.18F, 0.0F, 0.0F).turn("front_leg", -0.5F, 0.0F, 0.0F);
    }

    @Override
    public void setupAnim(DartFrogEntity frog, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        tadpole.visible = frog.hasTadpole();
        float leap = frog.getLeap(partialTick);
        float sleep = frog.getSleep(partialTick);
        float swing = Math.min(speed * 1.5F, 1.0F) * (1.0F - leap) * (1.0F - sleep);
        for (int i = 0; i < 2; i++) {
            float turn = i * Mth.PI;
            frontLegs[i].xRot += Mth.cos(walked * 1.6F + turn) * 0.6F * swing;
            hindLegs[i].yRot += Mth.cos(walked * 1.6F + turn) * 0.45F * swing;
        }
        leaping.apply(leap);
        sleeping.apply(sleep);
        look(head, Mth.clamp(yaw, -35.0F, 35.0F) * (1.0F - sleep), pitch * 0.4F * (1.0F - sleep));
        float puff = Math.max(0.0F, Mth.sin(age * 0.45F)) * (1.0F - sleep * 0.7F);
        throat.yScale = 1.0F + 0.8F * puff;
        throat.xScale = 1.0F + 0.15F * puff;
        tadpole.yRot += Mth.sin(age * 0.5F) * 0.2F;
    }
}
