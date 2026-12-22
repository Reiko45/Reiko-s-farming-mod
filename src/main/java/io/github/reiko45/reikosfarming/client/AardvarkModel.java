package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.nocturnal.AardvarkEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** An aardvark: a snout that's never still, and claws that go like shovels. */
class AardvarkModel extends PartsModel<AardvarkEntity> {
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart snout;
    private final ModelPart snoutTip;
    private final ModelPart tongue;
    private final ModelPart[] tail;
    private final ModelPart[] ears;
    private final ModelPart[] frontLegs;
    private final ModelPart[] frontFeet;
    private final ModelPart[] hindLegs;
    private final ModelPart[] hindFeet;
    private final Posture sleeping;
    private final Posture digging;
    private final Posture lapping;

    AardvarkModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.neck = find("neck");
        this.head = find("head");
        this.snout = find("snout");
        this.snoutTip = find("snout_tip");
        this.tongue = find("tongue");
        this.tail = new ModelPart[] {find("tail"), find("tail_middle"), find("tail_end")};
        this.ears = pair("ear");
        this.frontLegs = pair("front_leg");
        this.frontFeet = pair("front_foot");
        this.hindLegs = pair("hind_leg");
        this.hindFeet = pair("hind_foot");
        this.sleeping = new Posture(this).move("body", 0.0F, 6.6F, 0.0F, 0.0F, 0.0F, 0.0F).turn("neck", 0.35F, 0.5F, 0.0F)
                .turn("head", 0.1F, 0.7F, 0.0F).turn("snout", 0.05F, 0.4F, 0.0F).turn("snout_tip", 0.0F, 0.35F, 0.0F)
                .turn("ear", -0.75F, 0.0F, 0.0F).turn("tail", 0.5F, 0.75F, 0.0F).turn("tail_middle", -0.1F, 0.75F, 0.0F)
                .turn("tail_end", 0.0F, 0.6F, 0.0F).move("front_leg", 0.0F, 3.2F, 1.0F, -1.4F, 0.0F, 0.0F)
                .turn("front_foot", 1.35F, 0.0F, 0.0F).move("hind_leg", 0.0F, 4.6F, 0.0F, -1.4F, 0.25F, 0.0F)
                .turn("hind_foot", 1.35F, 0.0F, 0.0F);
        this.digging = new Posture(this).move("body", 0.0F, 1.8F, 0.0F, 0.3F, 0.0F, 0.0F).turn("neck", 0.25F, 0.0F, 0.0F)
                .turn("head", 0.05F, 0.0F, 0.0F).turn("tail", -0.2F, 0.0F, 0.0F)
                .move("front_leg", 0.0F, 2.4F, -0.6F, -0.45F, 0.0F, 0.0F).turn("front_foot", -0.1F, 0.0F, 0.0F)
                .turn("ear", -0.7F, 0.0F, 0.0F);
        this.lapping = new Posture(this).move("body", 0.0F, 0.5F, 0.0F, 0.06F, 0.0F, 0.0F).turn("neck", 0.15F, 0.0F, 0.0F)
                .turn("head", -0.1F, 0.0F, 0.0F).turn("snout", -0.1F, 0.0F, 0.0F).turn("ear", -0.35F, 0.0F, 0.0F);
    }

    @Override
    public void setupAnim(AardvarkEntity aardvark, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        float asleep = aardvark.getSleep(partialTick);
        float awake = 1.0F - asleep;
        float dig = aardvark.getDigging(partialTick) * awake;
        float lap = Math.max(aardvark.getLap(partialTick), aardvark.getHeadDown(partialTick)) * awake * (1.0F - dig);
        float stride = walked * 0.8F;
        float swing = Math.min(speed, 1.0F) * awake;
        for (int i = 0; i < 2; i++) {
            float turn = i * Mth.PI;
            float side = i == 0 ? 1.0F : -1.0F;
            frontLegs[i].xRot += Mth.cos(stride + turn) * 0.65F * swing + Mth.sin(age * 0.9F + turn) * 0.75F * dig;
            frontFeet[i].xRot += Math.max(0.0F, Mth.sin(stride + turn)) * 0.7F * swing - Math.max(0.0F, Mth.cos(age * 0.9F + turn)) * 0.6F * dig;
            hindLegs[i].xRot += Mth.cos(stride + turn + Mth.PI) * 0.65F * swing;
            hindFeet[i].xRot += Math.max(0.0F, Mth.sin(stride + turn + Mth.PI)) * 0.5F * swing;
            ears[i].yRot += Mth.sin(age * (i == 0 ? 0.037F : 0.051F)) * 0.3F * side * awake;
            ears[i].xRot += GiraffeModel.flick(age, i == 0 ? 79.0F : 113.0F) * 0.8F;
        }
        body.y += Mth.cos(stride * 2.0F) * 0.3F * swing;
        body.xRot += Mth.sin(age * 0.45F) * 0.03F * dig;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += (Mth.sin(stride - i * 0.7F) * 0.14F * swing + Mth.sin(age * 0.05F - i * 0.6F) * 0.05F) * awake;
        }
        sleeping.apply(asleep);
        digging.apply(dig);
        lapping.apply(lap);
        tongue.visible = aardvark.isLapping() && Mth.sin(age * 0.5F) > -0.2F;
        tongue.zScale = 0.5F + 0.5F * Math.max(0.0F, Mth.sin(age * 0.5F));
        look(neck, yaw * 0.35F * awake, 0.0F);
        look(head, yaw * 0.4F * awake, pitch * 0.5F * awake * (1.0F - Math.max(dig, lap)));
        snout.yRot += Mth.sin(age * 0.13F) * 0.1F * awake;
        snoutTip.yRot += Mth.sin(age * 0.13F - 0.9F) * 0.2F * awake;
        snoutTip.xRot += Mth.sin(age * 0.55F) * 0.09F * awake;
    }
}
