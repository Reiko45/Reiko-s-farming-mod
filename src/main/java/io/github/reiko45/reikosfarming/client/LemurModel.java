package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ape.LemurEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity.Action;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A ring-tailed lemur: its tail straight up like a flag as it goes along, and its belly to the sun first thing in the morning. */
class LemurModel extends PrimateModel<LemurEntity> {
    private final ModelPart[] tail;

    LemurModel(ModelPart root) {
        super(root, -1.2F);
        this.tail = new ModelPart[] {find("tail"), find("tail_middle"), find("tail_upper"), find("tail_end")};
        actions.put(Action.SUN, new Posture(this).move("body", 0.0F, 9.0F, 0.0F, -1.3F, 0.0F, 0.0F).turn("chest", -0.1F, 0.0F, 0.0F)
                .move("head", 0.0F, 2.4F, -3.6F, 1.25F, 0.0F, 0.0F).turn("arm", 0.75F, 0.0F, 0.75F).turn("forearm", -0.35F, 0.0F, 0.0F)
                .turn("hand", -0.6F, 0.0F, 0.0F).move("leg", 0.0F, 7.4F, -1.0F, -1.9F, 0.5F, 0.0F).turn("shin", 1.15F, 0.0F, 0.0F)
                .turn("foot", 0.2F, 0.0F, 0.0F).turn("tail", 0.75F, 0.0F, 0.0F).turn("tail_middle", -0.2F, 0.3F, 0.0F)
                .turn("tail_upper", 0.7F, 0.5F, 0.0F).turn("tail_end", 0.9F, 0.4F, 0.0F));
        actions.put(Action.WAFT, new Posture(this).move("body", 0.0F, -0.5F, 0.0F, -0.35F, 0.0F, 0.0F).turn("head", 0.3F, 0.0F, 0.0F)
                .turn("arm", 0.35F, 0.0F, 0.0F).turn("tail", 0.35F, 0.0F, 0.0F).turn("tail_middle", 0.4F, 0.0F, 0.0F)
                .turn("tail_upper", 1.15F, 0.0F, 0.0F).turn("tail_end", 1.25F, 0.0F, 0.0F));
    }

    @Override
    protected Posture sitting() {
        return new Posture(this).move("body", 0.0F, 9.0F, 0.0F, -1.2F, 0.0F, 0.0F).move("head", 0.0F, 2.0F, -3.2F, 1.15F, 0.0F, 0.0F)
                .turn("arm", 0.1F, -0.2F, 0.0F).turn("forearm", -0.9F, -0.35F, 0.0F).move("leg", 0.0F, 7.4F, -1.0F, -1.7F, 0.4F, 0.0F)
                .turn("shin", 1.45F, 0.0F, 0.0F).turn("foot", 0.1F, 0.0F, 0.0F).turn("tail", 0.55F, 0.0F, 0.0F)
                .turn("tail_middle", 0.1F, 0.0F, 0.0F).turn("tail_upper", 0.7F, 0.0F, 0.0F).turn("tail_end", 0.9F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sleeping() {
        return new Posture(this).move("body", 0.0F, 7.4F, 0.0F, 0.0F, 0.0F, 0.0F).turn("chest", 0.12F, 0.0F, 0.0F)
                .move("head", 0.0F, 3.0F, 1.0F, 0.35F, 0.5F, 0.0F).move("arm", 0.0F, 1.2F, 0.0F, -1.5F, -0.3F, 0.0F)
                .turn("forearm", -0.1F, 0.0F, -0.6F).move("leg", 0.0F, 6.6F, 0.0F, -1.5F, 0.3F, 0.0F).turn("shin", 1.6F, 0.0F, 0.0F)
                .turn("tail", -1.65F, 0.55F, 0.0F).turn("tail_middle", -0.35F, 0.9F, 0.0F).turn("tail_upper", 0.65F, 1.1F, 0.0F)
                .turn("tail_end", 0.8F, 0.9F, 0.0F);
    }

    @Override
    protected Posture climbing() {
        return new Posture(this).move("body", 0.0F, 4.0F, -2.0F, -1.25F, 0.0F, 0.0F).move("head", 0.0F, 1.6F, -2.4F, 0.95F, 0.0F, 0.0F)
                .turn("arm", -1.1F, 0.0F, 0.1F).turn("forearm", -0.6F, 0.0F, 0.0F).move("leg", 0.0F, 2.0F, -2.0F, -1.4F, 0.35F, 0.0F)
                .turn("shin", 1.7F, 0.0F, 0.0F).turn("foot", -0.6F, 0.0F, 0.0F).turn("tail", 0.2F, 0.0F, 0.0F)
                .turn("tail_middle", -0.35F, 0.0F, 0.0F).turn("tail_upper", 0.45F, 0.0F, 0.0F).turn("tail_end", 0.6F, 0.0F, 0.0F);
    }

    @Override
    protected Posture riding() {
        return new Posture(this).move("body", 0.0F, 6.5F, 0.0F, 0.0F, 0.0F, 0.0F).turn("arm", -0.5F, 0.0F, 0.7F)
                .turn("forearm", 0.2F, 0.0F, -0.4F).move("leg", 0.0F, 5.4F, 0.0F, -0.3F, 0.0F, 0.8F).turn("shin", 0.4F, 0.0F, -0.4F)
                .turn("tail", -0.5F, 0.0F, 0.0F);
    }

    @Override
    protected void animate(LemurEntity lemur, float walked, float speed, float age, float upright) {
        float waft = lemur.getPose(Action.WAFT, partialTick);
        float loose = 1.0F - lemur.getSleeping(partialTick);
        for (int i = 0; i < tail.length; i++) {
            // It sways, a little later the further up; and wafting its scent about, it shakes the end of it.
            tail[i].yRot += Mth.sin(age * 0.07F - i * 0.7F) * 0.09F * loose;
            tail[i].yRot += Mth.cos(walked * 0.75F - i * 0.5F) * 0.08F * Math.min(speed, 1.0F) * upright;
            tail[i].xRot += Mth.sin(age * 0.75F - i * 0.6F) * 0.16F * waft;
        }
    }
}
