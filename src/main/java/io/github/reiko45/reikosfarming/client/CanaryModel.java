package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.showybird.LandBird;
import io.github.reiko45.reikosfarming.smallpet.CanaryEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A canary: it puts everything it has into a song. */
class CanaryModel extends LandBirdModel<CanaryEntity> {
    /** How its neck and head go in the air, with its bill in the grass, and asleep. */
    private static final float[] FLYING = {0.0F, 0.15F};
    private static final float[] PICKING = {0.8F, 0.2F};
    private static final float[] NAPPING = {0.4F, 0.5F};

    CanaryModel(ModelPart root) {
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
        return 1.0F;
    }

    @Override
    protected void act(CanaryEntity bird, float into, float at, float age, float yaw, float pitch) {
        if (bird.getAction() != LandBird.Action.CALLING) {
            super.act(bird, into, at, age, yaw, pitch);
            return;
        }
        // Bill up, throat going.
        float trill = Mth.sin(at * 1.9F);
        body.xRot -= 0.12F * into;
        neck[0].xRot -= 0.15F * into;
        head.xRot -= (0.12F + 0.05F * trill) * into;
        head.yRot = Mth.sin(age * 0.06F) * 0.35F * into;
        jaw.xRot += (0.26F + 0.2F * trill) * into;
        tail.xRot += (0.1F + 0.07F * trill) * into;
        rightFolded.zRot += 0.12F * into;
        leftFolded.zRot -= 0.12F * into;
    }
}
