package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ape.PrimateEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity.Action;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * An ape or a lemur, whichever it is: they're all built of the same parts ({@link RainforestLayers}). It walks on all fours, sits up to
 * eat, to pick through a coat or to fish for termites, hugs a trunk to climb it, and sleeps flat out. How each kind holds itself for
 * that is its own.
 */
abstract class PrimateModel<T extends PrimateEntity> extends PartsModel<T> {
    protected final ModelPart body;
    protected final ModelPart head;
    /** Right and left, as {@link #pair} has them. */
    protected final ModelPart[] arms;
    protected final ModelPart[] forearms;
    protected final ModelPart[] hands;
    protected final ModelPart[] legs;
    protected final ModelPart[] shins;
    /** How it holds itself for what it's at, on top of sitting for what it does sat down. */
    protected final Map<Action, Posture> actions = new EnumMap<>(Action.class);
    private final Posture sitting;
    private final Posture sleeping;
    private final Posture climbing;
    private final Posture riding;
    /** How far it tips up as it sits, for turning its head right. */
    private final float sittingTilt;

    PrimateModel(ModelPart root, float sittingTilt) {
        super(root);
        this.sittingTilt = sittingTilt;
        this.body = find("body");
        this.head = find("head");
        this.arms = pair("arm");
        this.forearms = pair("forearm");
        this.hands = pair("hand");
        this.legs = pair("leg");
        this.shins = pair("shin");
        this.sitting = sitting();
        this.sleeping = sleeping();
        this.climbing = climbing();
        this.riding = riding();
    }

    /** Sat on its rump. */
    protected abstract Posture sitting();

    protected abstract Posture sleeping();

    /** Up a trunk. */
    protected abstract Posture climbing();

    /** On its mother's back. */
    protected abstract Posture riding();

    /** What each kind does besides, {@code upright} being how far it isn't lying, sitting or climbing. */
    protected void animate(T ape, float walked, float speed, float age, float upright) {
    }

    @Override
    public void setupAnim(T ape, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        float sleep = ape.getSleeping(partialTick);
        float ride = ape.getVehicle() instanceof PrimateEntity ? 1.0F - sleep : 0.0F;
        float climb = ape.getClimbing(partialTick) * (1.0F - sleep);
        float sit = ape.getSitting(partialTick) * (1.0F - sleep) * (1.0F - climb);
        float upright = Math.max(0.0F, 1.0F - sleep - ride - climb - sit);
        float stride = walked * 0.75F;
        float swing = Math.min(speed, 1.0F) * upright;
        for (int i = 0; i < 2; i++) {
            float turn = i * Mth.PI;
            arms[i].xRot += Mth.cos(stride + turn) * 0.75F * swing;
            forearms[i].xRot -= Math.max(0.0F, Mth.sin(stride + turn)) * 0.6F * swing;
            legs[i].xRot += Mth.cos(stride + turn + Mth.PI) * 0.75F * swing;
            shins[i].xRot += Math.max(0.0F, Mth.sin(stride + turn + Mth.PI)) * 0.7F * swing;
        }
        body.y += Mth.cos(stride * 2.0F) * 0.4F * swing;
        body.zRot += Mth.cos(stride) * 0.05F * swing;
        sitting.apply(sit);
        sleeping.apply(sleep);
        riding.apply(ride);
        if (climb > 0.0F) {
            climbing.apply(climb);
            float pull = climbing(ape) * climb;
            for (int i = 0; i < 2; i++) {
                float reach = Mth.sin(age * 0.45F + i * Mth.PI) * pull;
                arms[i].xRot += reach * 0.4F;
                legs[i].xRot -= reach * 0.3F;
            }
        }
        actions.forEach((action, posture) -> posture.apply(ape.getPose(action, partialTick) * (1.0F - sleep) * (1.0F - climb)));
        gestures(ape, age);
        lookAround(yaw * (1.0F - sleep) * (1.0F - climb * 0.6F), pitch * (1.0F - sleep), sittingTilt * sit);
        body.y += Mth.sin(age * (sleep > 0.5F ? 0.05F : 0.09F)) * 0.12F; // it breathes
        if (attackTime > 0.0F) {
            float blow = Mth.sin(attackTime * Mth.PI);
            arms[0].xRot -= 1.7F * blow;
            arms[0].zRot += 0.3F * blow;
        }
        animate(ape, walked, speed, age, upright);
    }

    /** What its hands are doing. */
    private void gestures(T ape, float age) {
        float eating = ape.getPose(Action.EAT, partialTick);
        if (eating > 0.0F) {
            // To its mouth and down again.
            float down = Mth.clamp(Mth.sin(age * 0.16F) * 1.5F, 0.0F, 1.0F) * eating;
            arms[0].xRot += 0.45F * down;
            forearms[0].xRot += 0.45F * down;
            head.xRot += Mth.sin(age * 0.9F) * 0.03F * (1.0F - down) * eating;
        }
        float grooming = ape.getPose(Action.GROOM, partialTick);
        float fishing = ape.getPose(Action.FISH, partialTick);
        for (int i = 0; i < 2; i++) {
            forearms[i].xRot += Mth.sin(age * 0.35F + i * 2.1F) * 0.14F * grooming;
            hands[i].zRot += Mth.sin(age * 0.5F + i * 1.7F) * 0.18F * grooming;
        }
        // Down the hole and out again.
        arms[0].xRot += Mth.sin(age * 0.14F) * 0.2F * fishing;
        hands[0].yRot += Mth.sin(age * 0.5F) * 0.15F * fishing;
    }

    /** Turns its head. Sat up straight, its neck runs the other way, so what was a turn is a tilt: {@code tilt} is how far up it sits. */
    protected final void lookAround(float yaw, float pitch, float tilt) {
        float turn = Mth.clamp(yaw, -65.0F, 65.0F) * Mth.DEG_TO_RAD;
        head.yRot += turn * Mth.cos(tilt);
        head.zRot -= turn * Mth.sin(tilt);
        head.xRot += Mth.clamp(pitch, -45.0F, 45.0F) * Mth.DEG_TO_RAD * 0.8F;
    }

    /** Where what it's holding goes, in the hollow of its right hand. */
    void translateToHand(PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        find("chest").translateAndRotate(pose);
        arms[0].translateAndRotate(pose);
        forearms[0].translateAndRotate(pose);
        hands[0].translateAndRotate(pose);
        pose.translate(0.0F, 2.5F / 16.0F, -2.5F / 16.0F);
    }
}
