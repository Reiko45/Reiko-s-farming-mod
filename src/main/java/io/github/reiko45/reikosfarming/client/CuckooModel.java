package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.showybird.LandBird;
import io.github.reiko45.reikosfarming.woodland.CuckooEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A cuckoo: he leans forward with his wings hanging and his tail up, and bows with every call. */
class CuckooModel extends LandBirdModel<CuckooEntity> {
    /** How its neck and head go in the air, with its bill in the grass, and asleep. */
    private static final float[] FLYING = {0.0F, 0.1F};
    private static final float[] PICKING = {0.9F, 0.25F};
    private static final float[] NAPPING = {0.3F, 0.35F};
    private final ModelPart[] tailSides;

    CuckooModel(ModelPart root) {
        super(root, 1, 4.5F);
        this.tailSides = new ModelPart[] {tail.getChild("right_tail_side"), tail.getChild("left_tail_side")};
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
        return 0.62F;
    }

    @Override
    protected float gliding() {
        return 0.05F;
    }

    @Override
    protected void act(CuckooEntity bird, float into, float at, float age, float yaw, float pitch) {
        if (bird.getAction() != LandBird.Action.CALLING) {
            super.act(bird, into, at, age, yaw, pitch);
            return;
        }
        float note = at % 24.0F;
        float cuck = swell(note, 8.0F, 3.0F);
        float oo = swell(note - 9.0F, 10.0F, 3.0F);
        body.xRot += 0.3F * into + 0.14F * oo;
        neck[0].xRot -= (0.25F - 0.2F * cuck) * into;
        head.xRot += (0.18F * oo - 0.25F * cuck) * into;
        jaw.xRot += (0.3F * cuck + 0.18F * oo) * into;
        rightFolded.zRot += 0.35F * into;
        leftFolded.zRot -= 0.35F * into;
        tail.xRot += (0.3F + 0.16F * oo) * into;
        tail.yRot = Mth.sin(age * 0.12F) * 0.14F * into;
        fan(0.7F * into);
    }

    @Override
    protected void fly(CuckooEntity bird, float spread, float age, float pitch) {
        super.fly(bird, spread, age, pitch);
        fan(0.5F * spread);
    }

    private void fan(float open) {
        tailSides[0].yRot -= 0.3F * open;
        tailSides[1].yRot += 0.3F * open;
    }
}
