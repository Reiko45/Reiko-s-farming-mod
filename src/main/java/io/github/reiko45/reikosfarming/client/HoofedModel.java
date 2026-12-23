package io.github.reiko45.reikosfarming.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * How the big hoofed animals carry themselves: legs that bend at the knee and the hock as they lift, a head that turns on its neck, ears
 * that listen by themselves, a tail that's never quite still, and a jaw that chews the cud while they stand about.
 */
abstract class HoofedModel<T extends LivingEntity> extends PartsModel<T> {
    protected final ModelPart body;
    protected final ModelPart neck;
    protected final ModelPart head;
    protected final ModelPart jaw;
    protected final ModelPart tail;
    protected final ModelPart[] ears;
    protected final ModelPart[] frontLegs;
    protected final ModelPart[] frontShins;
    protected final ModelPart[] hindLegs;
    protected final ModelPart[] hindShins;

    protected HoofedModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.neck = find("neck");
        this.head = find("head");
        this.jaw = find("jaw");
        this.tail = find("tail");
        this.ears = pair("ear");
        this.frontLegs = pair("front_leg");
        this.frontShins = pair("front_shin");
        this.hindLegs = pair("hind_leg");
        this.hindShins = pair("hind_shin");
    }

    /**
     * Back to how it's built, then standing or walking: its legs reach {@code reach} (in radians) to either side at full speed, and its head
     * looks where it's looking.
     */
    protected final void move(T animal, float walked, float speed, float age, float yaw, float pitch, float reach) {
        reset(head);
        float swing = Math.min(1.0F, speed);
        float stride = walked * 0.6662F;
        for (int i = 0; i < 2; i++) {
            float front = stride + Mth.PI * (1 - i);
            float hind = stride + Mth.PI * i;
            frontLegs[i].xRot += Mth.cos(front) * reach * swing;
            hindLegs[i].xRot += Mth.cos(hind) * reach * swing;
            // Coming forward, a foot is picked up; going back, it's on the ground.
            frontShins[i].xRot += Math.max(0.0F, Mth.sin(front)) * reach * 1.1F * swing;
            hindShins[i].xRot += Math.max(0.0F, Mth.sin(hind)) * reach * 0.8F * swing;
        }
        body.y += (Mth.cos(stride * 2.0F) - 1.0F) * -0.3F * swing;
        neck.xRot += Mth.sin(stride * 2.0F) * 0.05F * swing + Mth.sin(age * 0.05F) * 0.015F;
        look(neck, yaw * 0.55F, pitch * 0.2F);
        look(head, yaw * 0.4F, pitch * 0.5F);

        float mood = animal.getId() * 1.7F;
        for (int i = 0; i < 2; i++) {
            // Each ear for itself: turning towards a sound, and now and then a flick at a fly.
            float side = i == 0 ? 1.0F : -1.0F;
            float when = age + mood * 13.0F + i * 37.0F;
            ears[i].yRot += Mth.sin(when * (i == 0 ? 0.031F : 0.043F)) * 0.3F * side;
            ears[i].zRot += GiraffeModel.flick(when, i == 0 ? 83.0F : 127.0F) * 0.45F * side;
        }
        tail.zRot += Mth.sin(age * 0.11F + mood) * 0.12F + GiraffeModel.flick(age + mood * 9.0F, 97.0F) * 0.9F;
        tail.xRot += 0.35F * swing;
        // Chewing, for a while at a time, when it has nowhere to go.
        float chew = Mth.clamp(Mth.sin(age * 0.012F + mood) * 3.0F - 0.6F, 0.0F, 1.0F) * (1.0F - swing);
        jaw.xRot += (0.5F + 0.5F * Mth.sin(age * 0.42F)) * 0.16F * chew;
        jaw.x += Mth.cos(age * 0.42F) * 0.3F * chew;
    }

    /** In the air over a fence: its front legs tucked up ahead of it, its hind legs kicked back, its neck stretched out. */
    protected final void leap() {
        for (int i = 0; i < 2; i++) {
            float apart = i * 0.1F;
            legs(i, -1.0F + apart, 1.3F, 0.95F - apart, 0.35F);
        }
        neck.xRot += 0.2F;
        head.xRot -= 0.1F;
    }

    /** Sets the {@code i}th legs of both ends to this: how far each swings, and how far its lower half folds up behind it. */
    protected final void legs(int i, float front, float frontFold, float hind, float hindFold) {
        frontLegs[i].xRot = front;
        frontShins[i].xRot = frontFold;
        hindLegs[i].xRot = hind;
        hindShins[i].xRot = hindFold;
    }

    /** Down goes its neck by {@code neckDown}, its brow turned to whatever's in front of it by {@code headDown}, and its ears back. */
    protected final void lower(float neckDown, float headDown) {
        neck.xRot += neckDown;
        head.xRot += headDown;
        earsBack(0.7F);
    }

    protected final void earsBack(float amount) {
        for (int i = 0; i < 2; i++) {
            ears[i].yRot += (i == 0 ? 1.0F : -1.0F) * amount;
        }
    }
}
