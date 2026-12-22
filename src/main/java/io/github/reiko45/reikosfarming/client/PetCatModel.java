package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.petcat.PetCatEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A pet cat of any breed ({@link PetCatLayers}). They move as any small cat does ({@link PadfootModel}); but a Scottish Fold
 * sits like a little Buddha: upright on its rump, its hind feet stuck out in front of it and its paws on its tummy.
 */
public class PetCatModel<T extends PetCatEntity> extends PadfootModel<T> {
    /** Sitting so: how far back it leans, how far its middle goes down, and how far its shoulders and its hips move up and back with it. */
    private static final float LEAN = 1.15F;
    private static final float DOWN = 1.85F;
    private static final float SHOULDER_UP = -5.04F;
    private static final float SHOULDER_BACK = 0.57F;
    private static final float HIP_DOWN = 5.17F;
    private static final float HIP_BACK = -6.48F;

    private final boolean buddha;
    /** How much farther out it lays its head to sleep, so as not to bury its face in its own fluff. */
    private final float fluff;

    PetCatModel(ModelPart root, Build build) {
        super(root, build);
        this.buddha = build == PetCatLayers.SCOTTISH_FOLD;
        this.fluff = build == PetCatLayers.PERSIAN ? 5.4F : build == PetCatLayers.MAINE_COON ? 3.6F : buddha ? 3.0F : 0.0F;
    }

    @Override
    protected float sitting(T cat, float partial) {
        return buddha ? 0.0F : super.sitting(cat, partial);
    }

    @Override
    public void setupAnim(T cat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(cat, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float partial = ageInTicks - cat.tickCount;
        neck.z -= fluff * cat.getSleep(partial);
        float k = buddha ? cat.getSitting(partial) * (1.0F - cat.getSleep(partial)) * (1.0F - cat.getSpring(partial)) : 0.0F;
        if (k <= 0.0F) {
            return;
        }
        float age = ageInTicks + cat.getId() * 37.0F;
        body.y = Mth.lerp(k, body.y, body.getInitialPose().y + DOWN);
        float neckPitch = Mth.lerp(k, body.xRot + neck.xRot, 0.25F);
        body.xRot = Mth.lerp(k, body.xRot, -LEAN);
        neck.xRot = neckPitch - body.xRot;
        ModelPoses.face(head, neckPitch, netHeadYaw * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD);
        tail.xRot = Mth.lerp(k, tail.xRot, LEAN - 0.1F);
        tail.yRot += 0.5F * k;
        tailMiddle.xRot *= 1.0F - k;
        tailMiddle.yRot += 0.8F * k;
        tailTip.xRot *= 1.0F - k;
        tailTip.yRot += (0.6F + Mth.sin(age * 0.09F) * 0.2F) * k;
        for (JointedLeg leg : new JointedLeg[] {rightFront, leftFront}) {
            float out = leg == leftFront ? -1.0F : 1.0F;
            leg.stretch(k, -0.42F, -0.5F, 0.5F);
            shift(leg.upper(), k, SHOULDER_UP, SHOULDER_BACK);
            leg.upper().zRot = 0.1F * out * k;
            leg.lower().zRot = -0.35F * out * k;
        }
        for (JointedLeg leg : new JointedLeg[] {rightHind, leftHind}) {
            leg.stretch(k, -1.42F, -0.1F, 0.05F);
            shift(leg.upper(), k, HIP_DOWN, HIP_BACK);
            leg.upper().yRot = (leg == leftHind ? -0.36F : 0.36F) * k;
        }
    }

    /** Moves the top of a leg {@code k} of the way to {@code y} and {@code z} from where it is standing. */
    private static void shift(ModelPart part, float k, float y, float z) {
        part.y = Mth.lerp(k, part.y, part.getInitialPose().y + y);
        part.z = Mth.lerp(k, part.z, part.getInitialPose().z + z);
    }
}
