package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.smallpet.HamsterEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A hamster: it trundles about with its belly on the ground, sits up to see to its whiskers, and gets wider and wider. */
class HamsterModel extends PartsModel<HamsterEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart[] ears;
    private final ModelPart[] eyes;
    private final ModelPart[] lids;
    private final ModelPart[] cheeks;
    private final ModelPart[] whiskers;
    private final ModelPart[] arms;
    private final ModelPart[] legs;
    private final Posture sitting;
    private final Posture sleeping;

    HamsterModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.head = find("head");
        this.tail = find("tail");
        this.ears = pair("ear");
        this.eyes = pair("eye");
        this.lids = pair("lid");
        this.cheeks = pair("cheek");
        this.whiskers = pair("whiskers");
        this.arms = pair("arm");
        this.legs = pair("leg");
        this.sitting = new Posture(this).move("body", 0.0F, -1.6F, 0.6F, -0.8F, 0.0F, 0.0F).move("head", 0.0F, -0.3F, 0.4F, 0.75F, 0.0F, 0.0F)
                .turn("arm", -0.4F, 0.0F, 0.35F).move("leg", 0.0F, 0.2F, 0.4F, 0.8F, 0.0F, 0.0F);
        this.sleeping = new Posture(this).move("body", 0.0F, 0.6F, 0.0F, 0.0F, 0.0F, 0.0F).move("head", 0.0F, 0.9F, 1.2F, 0.5F, 0.0F, 0.0F)
                .move("arm", 0.0F, -0.6F, 0.0F, -0.9F, 0.0F, 0.0F).move("leg", 0.0F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F).turn("ear", -0.5F, 0.0F, 0.0F);
    }

    @Override
    public void setupAnim(HamsterEntity hamster, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        float sleep = hamster.getSleep(partialTick);
        float awake = 1.0F - sleep;
        float swing = Math.min(speed, 1.0F) * awake;
        boolean blink = GiraffeModel.flick(age, 89.0F) > 0.5F;
        show(sleep < 0.5F && !blink, eyes);
        show(sleep >= 0.5F || blink, lids);
        float full = hamster.getFullness(partialTick);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1.0F : -1.0F;
            cheeks[i].xScale = 1.0F + 0.7F * full;
            cheeks[i].yScale = 1.0F + 0.35F * full;
            cheeks[i].zScale = 1.0F + 0.35F * full;
            cheeks[i].y += 0.2F * full;
            cheeks[i].z += 0.4F * full;
            arms[i].xRot += Mth.cos(walked * 1.5F + i * Mth.PI) * 0.7F * swing;
            legs[i].xRot += Mth.cos(walked * 1.5F + (1 - i) * Mth.PI) * 0.7F * swing;
            whiskers[i].yRot += Mth.sin(age * 0.95F) * Math.max(0.0F, Mth.sin(age * 0.06F)) * 0.14F * side * awake;
            ears[i].zRot += GiraffeModel.flick(age, i == 0 ? 71.0F : 113.0F) * 0.4F * side;
        }
        body.zRot += Mth.sin(walked * 1.5F) * 0.07F * swing;
        tail.yRot += Mth.sin(age * 0.2F) * 0.2F * awake;
        sleeping.apply(sleep);
        body.yScale = 1.0F + Mth.sin(age * 0.08F) * 0.025F * sleep;
        float sit = Mth.clamp(Mth.sin(age * 0.025F + hamster.getId()) * 6.0F - 3.4F, 0.0F, 1.0F) * awake * (1.0F - Math.min(1.0F, swing * 6.0F));
        sitting.apply(sit);
        // Washing its face.
        for (ModelPart arm : arms) {
            arm.xRot += (-0.5F + Mth.sin(age * 0.7F) * 0.35F) * sit;
        }
        head.xRot += Mth.sin(age * 0.7F + 1.0F) * 0.08F * sit;
        look(head, yaw * 0.7F * awake, pitch * 0.6F * awake);
    }
}
