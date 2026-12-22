package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.woodland.DormouseEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A dormouse: a ball by day, and by night all eyes. */
class DormouseModel extends BoxSleeperModel<DormouseEntity> {
    private final ModelPart[] eyes;

    DormouseModel(ModelPart root) {
        super(root, "arm", "leg");
        this.eyes = pair("eye");
    }

    @Override
    protected float pace() {
        return 1.1F;
    }

    @Override
    protected Posture leaping() {
        return new Posture(this).move("body", 0.0F, -1.0F, 0.0F, -0.2F, 0.0F, 0.0F).turn("arm", -1.3F, 0.0F, 0.5F).turn("leg", 1.2F, 0.0F, 0.5F)
                .turn("tail", 0.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture climbing() {
        return new Posture(this).turn("arm", -0.7F, 0.0F, 0.4F).turn("leg", 0.3F, 0.0F, 0.4F).turn("tail", -0.1F, 0.0F, 0.0F).turn("head", -0.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sleeping() {
        return new Posture(this).move("body", 0.0F, 0.6F, 0.0F, 0.0F, 0.0F, 0.0F).move("head", 0.0F, 0.1F, 3.0F, 0.55F, 0.0F, 0.0F)
                .move("tail", -1.4F, 0.1F, -4.8F, -0.12F, -2.2F, 0.0F).turn("tail_middle", 0.0F, -1.15F, 0.0F).turn("tail_end", 0.0F, -1.35F, 0.0F)
                .move("arm", 0.0F, -0.6F, 1.0F, -1.0F, 0.0F, 0.0F).move("leg", 0.0F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F).turn("ear", -1.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sitting() {
        return new Posture(this).move("body", 0.0F, -1.4F, 0.6F, -0.85F, 0.0F, 0.0F).move("head", 0.0F, -0.4F, 0.4F, 0.8F, 0.0F, 0.0F)
                .turn("arm", -0.5F, 0.0F, 0.3F).move("leg", 0.0F, 0.0F, 0.4F, 0.85F, 0.0F, 0.0F).turn("tail", 1.1F, 0.0F, 0.0F).turn("tail_middle", 0.7F, 0.0F, 0.0F);
    }

    @Override
    protected void extra(DormouseEntity dormouse, float age, float awake, float sit) {
        show(awake > 0.5F, eyes);
        // Something to nibble, held in both hands.
        for (ModelPart arm : frontLegs) {
            arm.xRot += Mth.sin(age * 0.9F) * 0.12F * sit;
        }
        head.xRot += Mth.sin(age * 0.9F) * 0.05F * sit;
    }
}
