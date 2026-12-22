package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ape.GorillaEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity.Action;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A gorilla: rolling along on its knuckles, and, if it's a silverback, up on its hind legs drumming on its chest. */
class GorillaModel extends PrimateModel<GorillaEntity> {
    private final ModelPart crest;

    GorillaModel(ModelPart root) {
        super(root, -1.2F);
        this.crest = find("crest");
        actions.put(Action.EAT, new Posture(this).turn("right_arm", -0.75F, -0.5F, -0.1F).turn("right_forearm", -1.05F, -0.25F, 0.0F)
                .turn("right_hand", -0.2F, 0.0F, 0.0F));
        actions.put(Action.GROOM, new Posture(this).turn("arm", -0.6F, -0.25F, 0.0F).turn("forearm", -0.25F, -0.15F, 0.0F)
                .turn("head", 0.25F, 0.0F, 0.0F));
        actions.put(Action.BEAT, new Posture(this).move("body", 0.0F, -2.5F, -2.0F, -0.95F, 0.0F, 0.0F)
                .move("head", 0.0F, 1.0F, -1.5F, 0.95F, 0.0F, 0.0F).turn("arm", 0.6F, 0.0F, 0.0F).turn("forearm", -1.7F, 0.0F, 0.75F));
    }

    @Override
    protected Posture sitting() {
        return new Posture(this).move("body", 0.0F, 6.0F, 0.0F, -1.2F, 0.0F, 0.0F).move("head", 0.0F, 3.6F, -1.5F, 1.12F, 0.0F, 0.0F)
                .turn("arm", 0.55F, 0.0F, 0.12F).turn("forearm", -0.55F, 0.0F, -0.12F)
                .move("leg", 0.0F, 6.0F, -1.0F, -1.45F, 0.5F, 0.0F).turn("shin", 0.95F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sleeping() {
        return new Posture(this).move("body", 0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F).turn("chest", 0.3F, 0.0F, 0.0F)
                .move("head", 0.0F, 4.5F, 0.0F, 0.12F, 0.35F, 0.0F).move("arm", 0.0F, 1.0F, 0.0F, -1.95F, -0.25F, 0.0F)
                .turn("forearm", 0.25F, 0.0F, -1.25F).move("leg", 0.0F, 6.5F, 0.0F, -1.35F, 0.35F, 0.0F).turn("shin", 1.15F, 0.0F, 0.0F);
    }

    @Override
    protected Posture climbing() {
        return new Posture(this).move("body", 0.0F, 2.0F, -2.0F, -1.15F, 0.0F, 0.0F).move("head", 0.0F, 3.6F, -1.5F, 0.75F, 0.0F, 0.0F)
                .turn("arm", -1.15F, 0.0F, 0.12F).turn("forearm", -0.55F, 0.0F, -0.1F)
                .move("leg", 0.0F, 1.0F, -2.0F, -1.25F, 0.45F, 0.0F).turn("shin", 1.35F, 0.0F, 0.0F).turn("foot", -0.5F, 0.0F, 0.0F);
    }

    @Override
    protected Posture riding() {
        return new Posture(this).move("body", 0.0F, 7.5F, 0.0F, 0.0F, 0.0F, 0.0F).turn("head", -0.1F, 0.0F, 0.0F)
                .turn("arm", -0.45F, 0.0F, 0.75F).turn("forearm", 0.2F, 0.0F, -0.35F).move("leg", 0.0F, 5.5F, 0.0F, -0.2F, 0.0F, 0.85F)
                .turn("shin", 0.3F, 0.0F, -0.35F);
    }

    @Override
    protected void animate(GorillaEntity gorilla, float walked, float speed, float age, float upright) {
        crest.visible = gorilla.isSilverback();
        float beat = gorilla.getPose(Action.BEAT, partialTick);
        if (beat > 0.0F) {
            // One fist and then the other.
            for (int i = 0; i < 2; i++) {
                float blow = Mth.sin(age * 1.15F + i * Mth.PI) * 0.4F * beat;
                forearms[i].xRot += blow;
                arms[i].xRot -= blow * 0.4F;
            }
            head.xRot -= 0.12F * beat;
        }
    }
}
