package io.github.reiko45.reikosfarming.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** How toucans and macaws fly: laid out flat, their legs drawn up and their wings bending at the wrist as they beat. */
final class BirdFlight {
    private BirdFlight() {
    }

    /** {@code beat} goes from -1, wings right down, to 1, wings right up. */
    static void fly(ModelPart body, ModelPart tail, ModelPart head, ModelPart[] legs, ModelPart[] wings, ModelPart[] tips, float beat) {
        body.xRot = 1.35F;
        head.y += 3.6F;
        head.z -= 3.4F;
        tail.xRot = 0.05F;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            wings[i].zRot = (-0.1F - beat * 0.75F) * side;
            tips[i].zRot = (0.15F - beat * 0.35F + Math.abs(beat) * 0.1F) * side;
            tips[i].yRot = 0.2F * side;
            legs[i].y -= 3.0F;
            legs[i].z += 1.0F;
            legs[i].xRot = 1.3F;
        }
    }

    /** How far up the wings are, {@code flap} along their beat and beating {@code speed} (0 to 1) hard: -1 to 1. */
    static float beat(float flap, float speed) {
        return Mth.sin(flap) * speed;
    }
}
