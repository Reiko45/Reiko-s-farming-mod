package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.rainforest.AnteaterEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A giant anteater: shuffling along on its knuckles, or up on its hind legs with its arms flung wide, which isn't a hug. */
class AnteaterModel extends PartsModel<AnteaterEntity> {
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tongue;
    private final ModelPart[] tail;
    private final ModelPart[] frontLegs;
    private final ModelPart[] forearms;
    private final ModelPart[] hindLegs;
    private final ModelPart[] shins;
    private final Posture warning;
    private final Posture lapping;
    private final Posture sleeping;
    private final Posture riding;

    AnteaterModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.neck = find("neck");
        this.head = find("head");
        this.tongue = find("tongue");
        this.tail = new ModelPart[] {find("tail"), find("tail_middle"), find("tail_end")};
        this.frontLegs = pair("front_leg");
        this.forearms = pair("forearm");
        this.hindLegs = pair("hind_leg");
        this.shins = pair("shin");
        this.warning = new Posture(this).move("body", 0.0F, -0.4F, 4.0F, -1.1F, 0.0F, 0.0F).turn("neck", 0.5F, 0.0F, 0.0F)
                .turn("head", 0.35F, 0.0F, 0.0F).turn("tail", 1.15F, 0.0F, 0.0F).turn("tail_middle", 0.05F, 0.0F, 0.0F)
                .turn("tail_end", 0.15F, 0.0F, 0.0F).move("front_leg", 0.0F, -8.5F, 6.0F, -0.6F, 0.0F, 1.35F)
                .turn("forearm", -0.3F, 0.0F, 0.25F).turn("front_foot", 0.2F, 0.0F, 0.0F);
        this.lapping = new Posture(this).turn("neck", 0.12F, 0.0F, 0.0F).turn("head", 0.05F, 0.0F, 0.0F)
                .turn("snout", -0.05F, 0.0F, 0.0F);
        this.sleeping = new Posture(this).move("body", 0.0F, 6.4F, 0.0F, 0.0F, 0.0F, 0.0F).turn("neck", 0.3F, 0.35F, 0.0F)
                .turn("head", -0.15F, 0.55F, 0.0F).turn("snout", -0.15F, 0.3F, 0.0F).turn("snout_tip", 0.0F, 0.25F, 0.0F)
                .move("front_leg", 0.0F, 6.6F, 0.0F, -1.5F, 0.0F, 0.0F).turn("forearm", 0.05F, 0.0F, 0.0F)
                .move("hind_leg", 0.0F, 6.4F, 0.0F, -1.45F, 0.2F, 0.0F).turn("shin", 0.2F, 0.0F, 0.0F).turn("tail", -0.1F, 1.2F, 0.0F)
                .turn("tail_middle", 0.0F, 1.1F, 0.0F).turn("tail_end", 0.0F, 0.5F, 0.0F);
        this.riding = new Posture(this).move("body", 0.0F, 6.0F, 0.0F, 0.0F, 0.0F, 0.0F).turn("neck", 0.1F, 0.0F, 0.0F)
                .move("front_leg", 0.0F, 5.6F, 0.0F, -0.4F, 0.0F, 0.8F).move("hind_leg", 0.0F, 5.6F, 0.0F, 0.2F, 0.0F, 0.8F)
                .turn("tail", -0.1F, 0.0F, 0.0F);
    }

    @Override
    public void setupAnim(AnteaterEntity anteater, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        float sleep = anteater.getSleep(partialTick);
        float up = anteater.getWarning(partialTick) * (1.0F - sleep);
        float ride = anteater.getVehicle() instanceof AnteaterEntity ? 1.0F : 0.0F;
        float lap = Math.max(anteater.getLap(partialTick), anteater.getHeadDown(partialTick) * 0.8F) * (1.0F - sleep) * (1.0F - up);
        float stride = walked * 0.75F;
        float swing = Math.min(speed, 1.0F) * (1.0F - sleep) * (1.0F - up) * (1.0F - ride);
        for (int i = 0; i < 2; i++) {
            float turn = i * Mth.PI;
            frontLegs[i].xRot += Mth.cos(stride + turn) * 0.65F * swing;
            forearms[i].xRot -= Math.max(0.0F, Mth.sin(stride + turn)) * 0.5F * swing;
            hindLegs[i].xRot += Mth.cos(stride + turn + Mth.PI) * 0.65F * swing;
            shins[i].xRot += Math.max(0.0F, Mth.sin(stride + turn + Mth.PI)) * 0.6F * swing;
        }
        body.y += Mth.cos(stride * 2.0F) * 0.3F * swing + Mth.sin(age * 0.07F) * 0.1F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.05F - i * 0.7F) * 0.07F * (1.0F - sleep) + Mth.cos(stride - i * 0.6F) * 0.09F * swing;
        }
        warning.apply(up);
        lapping.apply(lap);
        sleeping.apply(sleep);
        riding.apply(ride);
        if (up > 0.0F) {
            for (int i = 0; i < 2; i++) {
                frontLegs[i].zRot += (i == 0 ? 1 : -1) * Mth.sin(age * 0.25F) * 0.08F * up;
            }
        }
        look(neck, yaw * 0.3F * (1.0F - sleep), 0.0F);
        look(head, yaw * 0.35F * (1.0F - sleep), pitch * 0.5F * (1.0F - sleep) * (1.0F - lap) * (1.0F - up));
        // In and out goes its tongue, too quick to follow.
        tongue.visible = lap > 0.35F;
        tongue.zScale = 0.45F + 0.55F * Mth.abs(Mth.sin(age * 0.55F));
        float blow = Math.max(anteater.getBlow(partialTick), Mth.sin(attackTime * Mth.PI));
        frontLegs[0].xRot -= 1.5F * blow;
        frontLegs[0].zRot += 0.3F * blow;
    }
}
