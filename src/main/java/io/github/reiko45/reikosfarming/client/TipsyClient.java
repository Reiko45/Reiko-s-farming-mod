package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * What being Tipsy looks like from inside: the view rolls and sways, slowly, more at each level, and your steps wander from
 * side to side while you walk. {@code tipsyWobble} in the common config turns it off.
 */
public final class TipsyClient {
    /** Most the view rolls at Tipsy I, in degrees; twice that at II and three times at III. */
    private static final float ROLL = 2.5F;
    private static final float YAW = 1.5F;
    private static final float PITCH = 0.8F;
    /** How far your steps wander sideways at Tipsy I, as a share of a full sidestep. */
    private static final float STAGGER = 0.25F;

    private TipsyClient() {
    }

    /** How strongly the local player wobbles: 0 when they're not Tipsy (or the wobble is off), 1 to 3 by level. */
    private static float strength(@Nullable Player player) {
        if (player == null || !Config.TIPSY_WOBBLE.get()) {
            return 0.0F;
        }
        MobEffectInstance tipsy = player.getEffect(Drinks.TIPSY);
        if (tipsy == null) {
            return 0.0F;
        }
        // Eases in over the first two seconds and out over the last, so it doesn't snap on and off.
        float ease = tipsy.isInfiniteDuration() ? 1.0F : Mth.clamp(tipsy.getDuration() / 40.0F, 0.0F, 1.0F);
        return (tipsy.getAmplifier() + 1) * ease;
    }

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Player player = Minecraft.getInstance().player;
        float strength = strength(player);
        if (strength <= 0.0F) {
            return;
        }
        double t = player.tickCount + event.getPartialTick();
        event.setRoll(event.getRoll() + (float) (Math.sin(t * 0.07) * ROLL * strength));
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 0.031) * YAW * strength));
        event.setPitch(event.getPitch() + (float) (Math.cos(t * 0.053) * PITCH * strength));
    }

    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (player != Minecraft.getInstance().player) {
            return;
        }
        float strength = strength(player);
        Input input = event.getInput();
        if (strength <= 0.0F || input.forwardImpulse == 0.0F) {
            return;
        }
        float stagger = (float) Math.sin(player.tickCount * 0.045) * STAGGER * strength;
        input.leftImpulse = Mth.clamp(input.leftImpulse + stagger, -1.0F, 1.0F);
    }
}
