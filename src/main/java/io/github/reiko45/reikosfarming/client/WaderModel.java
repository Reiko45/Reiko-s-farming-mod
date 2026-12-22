package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.shorebird.TrustingBird;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** What the long-legged wetland birds' models share: legs with a joint halfway down that bends backwards. */
public abstract class WaderModel<T extends TrustingBird> extends MarshBirdModel<T> {
    protected final ModelPart rightShin;
    protected final ModelPart leftShin;

    protected WaderModel(ModelPart root, int joints, float bill) {
        super(root, joints, bill);
        this.rightShin = rightLeg.getChild("right_shin");
        this.leftShin = leftLeg.getChild("left_shin");
    }

    @Override
    protected float stride() {
        return 0.6F;
    }

    /** Its legs straight out behind it, toes and all. */
    @Override
    protected void trail(float spread, float turn) {
        super.trail(spread, turn);
        feet(spread, 1.35F);
    }

    /** It bends its joints as it lifts its feet, and lets its toes hang. */
    protected void stepping(float step, float moving) {
        rightShin.xRot = Math.max(0.0F, -Mth.sin(step)) * 0.9F * moving;
        leftShin.xRot = Math.max(0.0F, Mth.sin(step)) * 0.9F * moving;
        rightFoot.xRot = rightShin.xRot * 0.6F;
        leftFoot.xRot = leftShin.xRot * 0.6F;
    }

    /** One leg drawn up under it. */
    protected void onOneLeg(float into, float age) {
        rightLeg.xRot = 0.6F * into;
        rightShin.xRot = -2.4F * into;
        rightFoot.xRot = 1.1F * into;
        body.y += Mth.sin(age * 0.05F) * 0.12F;
    }

    /** Its bill in the ground, poking about. */
    protected void probe(float age, float into) {
        float poke = Math.max(0.0F, Mth.sin(age * 0.45F));
        neck[0].xRot -= poke * 0.14F * into;
        neck[0].yRot = Mth.sin(age * 0.06F) * 0.22F * into;
        jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.45F + 2.0F)) * 0.12F * into;
    }
}
