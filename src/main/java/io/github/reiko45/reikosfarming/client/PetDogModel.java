package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.petdog.PetDogEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * What the pet dogs' models have in common: they sit, trot, sniff, wag and bark alike, and carry things in their mouths. What a breed does
 * besides is up to its own model ({@link #act}).
 */
abstract class PetDogModel extends CanineModel<FarmDogEntity> {
    protected PetDogModel(ModelPart root) {
        super(root);
    }

    /** What this breed does that the others don't, on top of the pose it's in. */
    protected abstract void act(PetDogEntity dog, float age, float limbSwing, float limbSwingAmount, float partialTick);

    @Override
    protected abstract float muzzle();

    @Override
    public void setupAnim(FarmDogEntity dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float partialTick = ageInTicks - dog.tickCount;
        begin(1.3F);
        look(netHeadYaw, headPitch);
        if (dog.isInSittingPose()) {
            sit(1.0F);
        } else {
            trot(limbSwing, limbSwingAmount);
            if (dog.getAction() == FarmDogEntity.ACTION_SNIFFING) {
                lowerNose(1.0F);
                sniff(ageInTicks);
            }
        }
        if (!dog.getMainHandItem().isEmpty()) {
            jaw.xRot += 0.22F; // round what it's carrying
        }
        boolean busy = dog.isOnTheJob();
        wag(ageInTicks, !dog.isTame() ? 0.08F : busy ? 0.9F : 0.5F, !dog.isTame() ? 0.08F : 0.32F);
        if (dog instanceof PetDogEntity pet) {
            act(pet, ageInTicks, limbSwing, limbSwingAmount, partialTick);
        }
        bark(dog.getBarkAnimation(partialTick));
    }

    /** Head back and howling, its voice wavering. */
    protected void howl(float k, float age) {
        if (k > 0.0F) {
            head.yRot *= 1.0F - k;
            neck.yRot *= 1.0F - k;
            raiseNose(k);
            head.xRot += Mth.sin(age * 0.35F) * 0.05F * k;
            jaw.xRot += Mth.sin(age * 0.9F) * 0.06F * k;
        }
    }

    /** Nose down and its front paws going one after the other, the earth flying out behind it. */
    protected void dig(float k, float age) {
        if (k > 0.0F) {
            lowerNose(k);
            float paws = Mth.sin(age * 1.5F);
            rightFrontLeg.xRot += (-0.5F + paws * 0.7F) * k;
            leftFrontLeg.xRot += (-0.5F - paws * 0.7F) * k;
            body.zRot += Mth.sin(age * 0.75F) * 0.05F * k;
        }
    }

    /** Ears that hang: straight down whatever its head does, and swinging as it goes. */
    protected void swingEars(float limbSwing, float limbSwingAmount) {
        float tipped = body.xRot + neck.xRot + head.xRot;
        both(rightEar, leftEar, 1.0F, 0.0F, 0.0F, -Mth.clamp(tipped, -0.9F, 0.9F) * 0.7F);
        float swing = Mth.sin(limbSwing * 0.95F) * 0.2F * Math.min(1.0F, limbSwingAmount);
        rightEar.zRot += Math.max(0.0F, swing);
        leftEar.zRot -= Math.max(0.0F, -swing);
    }

    /** Flat out, its sides going up and down with every snore. */
    protected void snore(float k, float age) {
        lie(k);
        restChin(k);
        float breath = Mth.sin(age * 0.1F);
        body.yScale = 1.0F + breath * 0.045F * k;
        jaw.xRot += Math.max(0.0F, breath) * 0.12F * k;
    }
}
