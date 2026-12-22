package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.nocturnal.BushbabyEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A bushbaby: it sits up straight, and goes off like a spring. */
class BushbabyModel extends PartsModel<BushbabyEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] tail;
    private final ModelPart[] ears;
    private final ModelPart[] arms;
    private final ModelPart[] forearms;
    private final ModelPart[] thighs;
    private final Posture leaping;
    private final Posture climbing;
    private final Posture sleeping;

    BushbabyModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.head = find("head");
        this.tail = new ModelPart[] {find("tail"), find("tail_middle"), find("tail_end")};
        this.ears = pair("ear");
        this.arms = pair("arm");
        this.forearms = pair("forearm");
        this.thighs = pair("thigh");
        this.leaping = new Posture(this).move("body", 0.0F, -3.0F, 0.0F, 0.75F, 0.0F, 0.0F).turn("head", -0.6F, 0.0F, 0.0F)
                .turn("arm", -1.1F, 0.0F, 0.15F).turn("forearm", 0.35F, 0.0F, 0.0F).turn("thigh", 1.75F, 0.0F, 0.0F)
                .turn("shin", -1.35F, 0.0F, 0.0F).turn("foot", 1.2F, 0.0F, 0.0F).turn("tail", -0.75F, 0.0F, 0.0F)
                .turn("tail_middle", -0.35F, 0.0F, 0.0F).turn("tail_end", -0.3F, 0.0F, 0.0F);
        this.climbing = new Posture(this).move("body", 0.0F, 0.0F, -1.4F, -0.15F, 0.0F, 0.0F).turn("arm", -1.1F, 0.2F, 0.25F)
                .turn("forearm", -0.25F, 0.0F, -0.35F).turn("thigh", -0.35F, 0.55F, 0.1F).turn("shin", -0.15F, 0.0F, 0.0F)
                .turn("foot", -0.2F, 0.0F, 0.0F).turn("tail", -0.9F, 0.0F, 0.0F).turn("tail_middle", -0.45F, 0.0F, 0.0F)
                .turn("tail_end", 0.6F, 0.0F, 0.0F);
        this.sleeping = new Posture(this).move("body", 0.0F, 0.8F, 0.0F, 0.75F, 0.0F, 0.0F)
                .move("head", 0.0F, 0.6F, -0.6F, 0.55F, 0.0F, 0.0F).turn("ear", -0.5F, 0.2F, -0.75F).turn("arm", -0.75F, -0.2F, 0.0F)
                .turn("forearm", -1.1F, -0.2F, 0.0F).turn("thigh", -0.45F, 0.0F, 0.0F).turn("shin", 0.1F, 0.0F, 0.0F)
                .turn("foot", -0.35F, 0.0F, 0.0F).turn("tail", -0.85F, 0.0F, 0.6F).turn("tail_middle", -0.2F, 0.0F, 1.0F)
                .turn("tail_end", -0.3F, 0.0F, 1.1F);
    }

    @Override
    public void setupAnim(BushbabyEntity bushbaby, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        boolean up = bushbaby.isClimbing();
        float sleep = bushbaby.getSleep(partialTick);
        float asleep = up ? 0.0F : sleep;
        float awake = 1.0F - sleep;
        float leap = up ? 0.0F : bushbaby.getLeap(partialTick);
        float swing = Math.min(speed, 1.0F) * (1.0F - leap) * awake;
        // Down for the next one.
        body.y += Math.abs(Mth.sin(walked * 0.9F)) * 1.0F * swing;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1.0F : -1.0F;
            arms[i].xRot += Mth.cos(walked * 0.9F + i * Mth.PI) * 0.4F * swing;
            // Each ear goes its own way, and folds down and up again.
            ears[i].yRot += Mth.sin(age * (i == 0 ? 0.071F : 0.053F) + i) * 0.45F * side * awake;
            ears[i].zRot -= Math.max(0.0F, Mth.sin(age * (i == 0 ? 0.045F : 0.061F)) - 0.55F) * 1.1F * side * awake;
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].zRot += Mth.sin(age * 0.06F - i * 0.8F) * 0.12F * awake;
        }
        leaping.apply(leap);
        sleeping.apply(asleep);
        if (up) {
            climbing.apply(1.0F);
            float reach = Mth.sin(age * 0.8F) * climbing(bushbaby);
            for (int i = 0; i < 2; i++) {
                arms[i].xRot += reach * 0.4F * (i == 0 ? 1.0F : -1.0F);
                thighs[i].xRot -= reach * 0.35F * (i == 0 ? 1.0F : -1.0F);
            }
            head.xRot += 0.6F * sleep; // its chin on its chest
        }
        if (bushbaby.isLicking()) {
            // Scraping at the bark with its teeth, a hand on either side.
            for (int i = 0; i < 2; i++) {
                arms[i].xRot -= 0.9F;
                forearms[i].xRot += 0.4F;
            }
            body.xRot += 0.2F;
            head.xRot += Mth.sin(age * 1.1F) * 0.12F - 0.1F;
        }
        // Its eyes are too big to turn: the whole head does it.
        look(head, yaw * awake, pitch * 0.8F * awake);
        head.zRot += Mth.sin(age * 0.035F) * 0.16F * awake * (1.0F - leap);
    }
}
