package io.github.reiko45.reikosfarming.savanna;

/** An animal that likes a roll in the mud. See {@link WallowGoal}. */
public interface Wallower {
    /** Whether it's caked in mud. Works on the client too. */
    boolean isMuddy();

    /** Whether it's hot enough for a wallow, and it hasn't had one. */
    boolean wantsMud();

    /** It gets down in the mud, or up again. */
    void setWallowing(boolean wallowing);

    /** It gets up from its wallow, caked in mud. */
    void getMuddy();
}
