package io.github.reiko45.reikosfarming.critter;

/** An animal that sits, creeps, springs and curls up, for the client to draw it doing so. Each is how far into it it is, 0 to 1. */
public interface Lounger {
    float getSleep(float partialTick);

    float getSitting(float partialTick);

    /** Down low, creeping or hiding. */
    float getCrouch(float partialTick);

    /** Through the air at full stretch. */
    float getSpring(float partialTick);

    /** Whether it's creeping up on something, the end of its tail twitching. */
    boolean isStalking();

    /** Its ears pricked at something nobody else hears. */
    default float getListening(float partialTick) {
        return 0.0F;
    }

    default float getDigging(float partialTick) {
        return 0.0F;
    }

    /** Its ears flat out to the sides, so as not to be seen. */
    default float getFlattened(float partialTick) {
        return 0.0F;
    }
}
