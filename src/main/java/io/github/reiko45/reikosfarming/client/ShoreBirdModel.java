package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * What the shorebirds' models share: two legs, and wings that are folded against the body or open in two joints (flat planes, hidden
 * while they're folded).
 */
public abstract class ShoreBirdModel<T extends ShoreBird> extends HierarchicalModel<T> implements MouthItemLayer.Mouth<T> {
    protected final ModelPart root;
    protected final ModelPart body;
    protected final ModelPart rightFolded;
    protected final ModelPart leftFolded;
    protected final ModelPart rightWing;
    protected final ModelPart leftWing;
    protected final ModelPart rightTip;
    protected final ModelPart leftTip;
    protected final ModelPart rightLeg;
    protected final ModelPart leftLeg;
    protected float partialTick;

    protected ShoreBirdModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.rightFolded = body.getChild("right_folded_wing");
        this.leftFolded = body.getChild("left_folded_wing");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.rightTip = rightWing.getChild("right_tip");
        this.leftTip = leftWing.getChild("left_tip");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(T bird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(T bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + bird.getId() * 17.0F;
        float spread = bird.isBaby() ? 0.0F : bird.spread(partialTick);
        // resetPose leaves visibility alone, so set it every time.
        show(spread > 0.05F);
        if (spread > 0.05F) {
            fly(bird, spread, age, headPitch * Mth.DEG_TO_RAD);
        } else {
            float moving = Math.min(1.0F, limbSwingAmount * 1.6F);
            rightLeg.xRot = Mth.cos(limbSwing * stride()) * 0.9F * moving;
            leftLeg.xRot = Mth.cos(limbSwing * stride() + Mth.PI) * 0.9F * moving;
            stand(bird, limbSwing * stride(), moving, age, netHeadYaw * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD);
        }
    }

    /** Shows its wings open, or folded. */
    protected void show(boolean open) {
        rightWing.visible = open;
        leftWing.visible = open;
        rightFolded.visible = !open;
        leftFolded.visible = !open;
    }

    /** How quickly it steps: shorter legs go faster. */
    protected abstract float stride();

    /** In the air, its wings {@code spread} from 0 to 1. */
    protected abstract void fly(T bird, float spread, float age, float pitch);

    /** On its feet, or afloat. {@code step} is where it is in its stride, and {@code moving} how much of one it's taking. */
    protected abstract void stand(T bird, float step, float moving, float age, float yaw, float pitch);

    /** Lifts its wings: {@code up} at the shoulder and {@code tip} at the joint, opened as far as {@code spread}. */
    protected void wings(float spread, float up, float tip) {
        rightWing.xScale = 0.3F + 0.7F * spread;
        leftWing.xScale = rightWing.xScale;
        rightWing.zRot = up;
        leftWing.zRot = -up;
        rightTip.zRot = tip;
        leftTip.zRot = -tip;
    }

    /** Swings both legs out behind it. */
    protected void trail(float spread, float turn) {
        rightLeg.xRot = turn * spread;
        leftLeg.xRot = turn * spread;
    }

    /** From 0 to 1 over the first {@code time} ticks of what it's doing, smoothed. */
    protected float into(T bird, float time) {
        return (float) Mth.smoothstep(Mth.clamp(bird.actionTicks(partialTick) / time, 0.0F, 1.0F));
    }

    /** How hard it's beating its wings, from 0 (gliding) to 1: a few beats, then a glide. */
    protected static float beating(float age, float pace) {
        return Mth.clamp(Mth.sin(age * pace) * 2.0F + 0.9F, 0.0F, 1.0F);
    }

    /** Moves {@code pose} down through {@code parts}, one inside the other. */
    protected void through(PoseStack pose, ModelPart... parts) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        for (ModelPart part : parts) {
            part.translateAndRotate(pose);
        }
    }
}
