package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** What the models of the savanna's herds and the big cats share: four jointed legs, and how they walk. */
abstract class SafariModel<T extends SafariAnimal> extends HierarchicalModel<T> {
    protected final ModelPart root;
    protected final ModelPart body;
    protected final ModelPart rightFrontLeg;
    protected final ModelPart leftFrontLeg;
    protected final ModelPart rightHindLeg;
    protected final ModelPart leftHindLeg;
    protected final ModelPart rightFrontShin;
    protected final ModelPart leftFrontShin;
    protected final ModelPart rightHindShin;
    protected final ModelPart leftHindShin;

    SafariModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontShin = rightFrontLeg.getChild("right_front_shin");
        this.leftFrontShin = leftFrontLeg.getChild("left_front_shin");
        this.rightHindShin = rightHindLeg.getChild("right_hind_shin");
        this.leftHindShin = leftHindLeg.getChild("left_hind_shin");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T animal, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        pose(animal, limbSwing, Math.min(1.0F, limbSwingAmount), ageInTicks, netHeadYaw * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD,
                ageInTicks - animal.tickCount);
    }

    /** Poses it: how far it has walked and how fast, its age, where it's looking (in radians), and how far into this tick it is. */
    protected abstract void pose(T animal, float walked, float speed, float age, float yaw, float pitch, float partialTick);

    /**
     * Swings its legs {@code reach} radians each way, lifting each foot as it comes forward. {@code pacing} moves both legs on a
     * side together, as giraffes do; otherwise they go crosswise.
     */
    protected void walk(float stride, float reach, float lift, boolean pacing) {
        step(rightHindLeg, rightHindShin, stride, reach, lift);
        step(leftHindLeg, leftHindShin, stride + Mth.PI, reach, lift);
        step(rightFrontLeg, rightFrontShin, stride + (pacing ? 0.5F : Mth.PI), reach, lift);
        step(leftFrontLeg, leftFrontShin, stride + (pacing ? Mth.PI + 0.5F : 0.0F), reach, lift);
    }

    private static void step(ModelPart leg, ModelPart shin, float stride, float reach, float lift) {
        leg.xRot += Mth.cos(stride) * reach;
        // Coming forward, the foot is off the ground and the shin folds back.
        shin.xRot += Math.max(0.0F, Mth.sin(stride)) * lift;
    }

    /** Turns {@code part} toward {@code angle} about the x axis, {@code share} of the way. */
    protected static void toward(ModelPart part, float angle, float share) {
        part.xRot = Mth.lerp(share, part.xRot, angle);
    }

    /** A young one's head is bigger for its size. */
    protected static void bigger(ModelPart part, float by) {
        part.xScale = by;
        part.yScale = by;
        part.zScale = by;
    }
}
