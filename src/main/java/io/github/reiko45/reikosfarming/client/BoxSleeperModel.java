package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.woodland.BoxSleeper;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** What the models of a dormouse and a pine marten share: they scurry, leap, sit up, climb and curl up; their whiskers twitch, and their eyes shut. */
abstract class BoxSleeperModel<T extends BoxSleeper> extends PartsModel<T> {
    protected final ModelPart body;
    protected final ModelPart head;
    protected final ModelPart[] tail;
    protected final ModelPart[] ears;
    protected final ModelPart[] frontLegs;
    protected final ModelPart[] hindLegs;
    private final ModelPart[] lids;
    private final ModelPart[] whiskers;
    private final Posture leaping;
    private final Posture climbing;
    private final Posture sleeping;
    private final Posture sitting;

    BoxSleeperModel(ModelPart root, String frontLeg, String hindLeg) {
        super(root);
        this.body = find("body");
        this.head = find("head");
        this.tail = new ModelPart[] {find("tail"), find("tail_middle"), find("tail_end")};
        this.ears = pair("ear");
        this.frontLegs = pair(frontLeg);
        this.hindLegs = pair(hindLeg);
        this.lids = pair("lid");
        this.whiskers = pair("whiskers");
        this.leaping = leaping();
        this.climbing = climbing();
        this.sleeping = sleeping();
        this.sitting = sitting();
    }

    protected abstract Posture leaping();

    protected abstract Posture climbing();

    /** Curled up with its tail round it. */
    protected abstract Posture sleeping();

    /** Up on its hind legs. */
    protected abstract Posture sitting();

    /** How far up on its hind legs it is, when there's nothing else on. */
    protected float sits(T animal, float age) {
        return Mth.clamp(Mth.sin(age * 0.021F + animal.getId()) * 6.0F - 3.6F, 0.0F, 1.0F);
    }

    /** How quickly its feet go. */
    protected abstract float pace();

    @Override
    public void setupAnim(T animal, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        boolean up = animal.isClimbing();
        float sleep = animal.getSleep(partialTick);
        float awake = 1.0F - sleep;
        float leap = up ? 0.0F : animal.getLeap(partialTick);
        float swing = Math.min(speed, 1.0F) * (1.0F - leap) * awake;
        boolean shut = sleep > 0.5F;
        show(shut || GiraffeModel.flick(age, 97.0F) > 0.5F, lids);
        // It bounds along, both front feet, then both hind feet.
        float beat = walked * pace();
        body.y -= Math.max(0.0F, Mth.sin(beat)) * 1.2F * swing;
        body.xRot += Mth.cos(beat) * 0.12F * swing;
        head.xRot -= Mth.cos(beat) * 0.12F * swing;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1.0F : -1.0F;
            frontLegs[i].xRot += Mth.cos(beat + i * 0.6F) * 0.8F * swing;
            hindLegs[i].xRot -= Mth.cos(beat + i * 0.6F) * 0.8F * swing;
            ears[i].yRot += Mth.sin(age * (i == 0 ? 0.071F : 0.053F) + i) * 0.25F * side * awake;
            whiskers[i].yRot += Mth.sin(age * 0.9F) * Math.max(0.0F, Mth.sin(age * 0.05F)) * 0.12F * side * awake;
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.07F - i * 0.8F) * 0.1F * awake;
            tail[i].xRot += Mth.sin(beat - i * 0.7F) * 0.14F * swing;
        }
        leaping.apply(leap);
        float sit = 0.0F;
        if (up) {
            climbing.apply(1.0F);
            float reach = Mth.sin(age * 0.8F) * climbing(animal);
            for (int i = 0; i < 2; i++) {
                float turn = i == 0 ? 1.0F : -1.0F;
                frontLegs[i].xRot += reach * 0.5F * turn;
                hindLegs[i].xRot -= reach * 0.4F * turn;
            }
            head.xRot += 0.6F * sleep;
        } else {
            sleeping.apply(sleep);
            body.y += Mth.sin(age * 0.06F) * 0.12F * sleep;
            sit = sits(animal, age) * awake * (1.0F - leap) * (1.0F - Math.min(1.0F, swing * 6.0F));
            sitting.apply(sit);
        }
        extra(animal, age, awake, sit);
        look(head, yaw * 0.8F * awake, pitch * 0.7F * awake);
    }

    /** Whatever else it does. */
    protected void extra(T animal, float age, float awake, float sit) {
    }
}
