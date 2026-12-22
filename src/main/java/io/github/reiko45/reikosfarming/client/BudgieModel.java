package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.showybird.LandBird;
import io.github.reiko45.reikosfarming.smallpet.BudgieEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A budgie: it bobs its head up and down to whatever it is whistling. */
class BudgieModel extends LandBirdModel<BudgieEntity> {
    /** How its neck and head go in the air, with its bill in the grass, and asleep. */
    private static final float[] FLYING = {0.0F, 0.15F};
    private static final float[] PICKING = {0.8F, 0.2F};
    private static final float[] NAPPING = {0.45F, 0.5F};

    BudgieModel(ModelPart root) {
        super(root, 1, 3.0F);
    }

    @Override
    protected float[] flying() {
        return FLYING;
    }

    @Override
    protected float[] picking() {
        return PICKING;
    }

    @Override
    protected float[] napping() {
        return NAPPING;
    }

    @Override
    protected float pace() {
        return 0.95F;
    }

    @Override
    protected void act(BudgieEntity bird, float into, float at, float age, float yaw, float pitch) {
        if (bird.getAction() != LandBird.Action.CALLING) {
            super.act(bird, into, at, age, yaw, pitch);
            return;
        }
        float bob = Mth.sin(at * 0.55F);
        neck[0].xRot += (0.12F + 0.22F * bob) * into;
        neck[0].y += 0.4F * bob * into;
        head.xRot -= (0.1F + 0.16F * bob) * into;
        head.zRot = Mth.sin(age * 0.09F) * 0.3F * into;
        jaw.xRot += (0.15F + 0.13F * Mth.sin(at * 1.1F)) * into;
        tail.xRot += 0.06F * bob * into;
    }
}
