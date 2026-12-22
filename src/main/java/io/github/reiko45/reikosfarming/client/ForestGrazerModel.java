package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.forest.ForestGrazer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** How the forest's grazers walk, graze, lie down and sleep; each says what that looks like on it, and what else it does. */
abstract class ForestGrazerModel<T extends ForestGrazer> extends PartsModel<T> {
    protected final ModelPart body;
    protected final ModelPart neck;
    protected final ModelPart head;
    protected final ModelPart tail;
    protected final ModelPart[] ears;
    private final ModelPart[] frontLegs;
    private final ModelPart[] frontShins;
    private final ModelPart[] hindLegs;
    private final ModelPart[] hindShins;
    private final Posture lying;
    private final Posture sleeping;
    private final Posture grazing;

    protected ForestGrazerModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.neck = find("neck");
        this.head = find("head");
        this.tail = find("tail");
        this.ears = pair("ear");
        this.frontLegs = pair("front_leg");
        this.frontShins = pair("front_shin");
        this.hindLegs = pair("hind_leg");
        this.hindShins = pair("hind_shin");
        this.lying = lying();
        this.sleeping = sleeping();
        this.grazing = grazing();
    }

    /** Lying down with its legs folded under it. */
    protected abstract Posture lying();

    /** With its head laid along its side, on top of that. */
    protected abstract Posture sleeping();

    protected abstract Posture grazing();

    /** Whatever else it's doing, on top of standing and walking; {@code lying} is how far down it has lain. Returns how far its head is taken up. */
    protected abstract float pose(T animal, float lying, float age);

    @Override
    public void setupAnim(T animal, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        float down = animal.getLying(partialTick);
        float asleep = animal.getSleep(partialTick);
        float graze = animal.getHeadDown(partialTick) * (1.0F - down);
        float stride = walked * 0.7F;
        float swing = Math.min(speed, 1.0F) * (1.0F - down);
        for (int i = 0; i < 2; i++) {
            float turn = i * Mth.PI;
            frontLegs[i].xRot += Mth.cos(stride + turn) * 0.75F * swing;
            frontShins[i].xRot += Math.max(0.0F, Mth.sin(stride + turn)) * 0.9F * swing;
            hindLegs[i].xRot += Mth.cos(stride + turn + Mth.PI) * 0.7F * swing;
            hindShins[i].xRot += Math.max(0.0F, Mth.sin(stride + turn + Mth.PI)) * 0.7F * swing;
            // Its ears turn this way and that by themselves, listening.
            float side = i == 0 ? 1.0F : -1.0F;
            ears[i].yRot += Mth.sin(age * (i == 0 ? 0.031F : 0.043F)) * 0.35F * side * (1.0F - asleep);
            ears[i].zRot += GiraffeModel.flick(age, i == 0 ? 83.0F : 127.0F) * 0.5F * side;
        }
        body.y += Mth.cos(stride * 2.0F) * 0.35F * swing;
        neck.xRot += Mth.cos(stride * 2.0F) * 0.05F * swing + Mth.sin(age * 0.05F) * 0.015F;
        tail.zRot += Mth.sin(age * 0.13F) * 0.12F + GiraffeModel.flick(age, 71.0F) * 1.4F;
        lying.apply(down);
        sleeping.apply(down * asleep);
        grazing.apply(graze);
        head.xRot += Mth.sin(age * 0.35F) * 0.05F * graze;
        float busy = Math.max(Math.max(asleep, graze), pose(animal, down, age));
        look(neck, yaw * 0.35F * (1.0F - busy), pitch * 0.25F * (1.0F - busy));
        look(head, yaw * 0.45F * (1.0F - busy), pitch * 0.5F * (1.0F - busy));
    }
}
