package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.showybird.LandBird;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * What the short-legged land birds' models share, the showy ones' and the vulture's: they sit up, lean forward to pick at the ground, sink
 * down for a nap, hop along, and lie flat in the air with their legs tucked up.
 */
public abstract class LandBirdModel<T extends LandBird> extends MarshBirdModel<T> {
    protected final ModelPart tail;
    /** How far it leans back at rest. */
    private final float upright;

    protected LandBirdModel(ModelPart root, int joints, float bill) {
        super(root, joints, bill);
        this.tail = body.getChild("tail");
        this.upright = body.getInitialPose().xRot;
    }

    /** How its neck and head go in the air, with their beaks in the grass, and asleep. */
    protected abstract float[] flying();

    protected abstract float[] picking();

    protected abstract float[] napping();

    /** How quickly it beats its wings. */
    protected abstract float pace();

    /** How often it glides between beats, or 0 if it never does. */
    protected float gliding() {
        return 0.0F;
    }

    @Override
    public void setupAnim(T bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(bird, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        leftLeg.y += 0.04F; // so its toes don't flicker where they cross
    }

    @Override
    protected float stride() {
        return 1.1F;
    }

    @Override
    protected void fly(T bird, float spread, float age, float pitch) {
        float hard = gliding() == 0.0F ? 1.0F : beating(age, gliding());
        float beat = Mth.sin(age * pace()) * hard;
        wings(spread, 0.1F + beat * 0.5F, -0.04F + Mth.sin(age * pace() - 0.9F) * 0.32F * hard);
        body.xRot = Mth.lerp(spread, upright, pitch * 0.35F);
        body.y -= beat * 0.8F;
        tail.xRot = Mth.lerp(spread, tail.xRot, 0.0F);
        neck(spread, flying());
        trail(spread, 1.35F);
        feet(spread, 0.6F);
        rightLeg.y -= 2.0F * spread;
        leftLeg.y -= 2.0F * spread;
    }

    @Override
    protected void stand(T bird, float step, float moving, float age, float yaw, float pitch) {
        if (bird.getAction() != LandBird.Action.NONE) {
            act(bird, into(bird, 8.0F), bird.actionTicks(partialTick), age, yaw, pitch);
            return;
        }
        // It rolls a little from foot to foot.
        body.zRot = Mth.cos(step) * 0.1F * moving;
        body.y -= Mth.abs(Mth.sin(step)) * 0.7F * moving;
        nod(step, moving);
        look(yaw, pitch);
        tail.xRot += Mth.sin(age * 0.06F) * 0.04F;
    }

    /** What it's doing instead of just standing there: {@code at} ticks in, and {@code into} it from 0 to 1. */
    protected void act(T bird, float into, float at, float age, float yaw, float pitch) {
        switch (bird.getAction()) {
            case FORAGING -> pick(into, age);
            case RESTING -> {
                neck(into, napping());
                body.y += (1.4F + Mth.sin(age * 0.05F) * 0.15F) * into;
                body.xRot += 0.12F * into;
            }
            default -> look(yaw, pitch);
        }
    }

    /** Leaning over, poking at the ground. */
    protected void pick(float into, float age) {
        float poke = Math.max(0.0F, Mth.sin(age * 0.45F)) * into;
        body.xRot = Mth.lerp(into, upright, 0.42F) - poke * 0.12F;
        neck(into, picking());
        neck[0].xRot -= poke * 0.2F;
        neck[0].yRot = Mth.sin(age * 0.05F) * 0.25F * into;
        jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.45F + 2.0F)) * 0.2F * into;
    }

    /** From 0 up to 1, and back down to 0 by {@code total} ticks, with {@code ramp} ticks each to get there. */
    protected static float swell(float at, float total, float ramp) {
        return (float) (Mth.smoothstep(Mth.clamp(at / ramp, 0.0F, 1.0F)) * Mth.smoothstep(Mth.clamp((total - at) / ramp, 0.0F, 1.0F)));
    }
}
