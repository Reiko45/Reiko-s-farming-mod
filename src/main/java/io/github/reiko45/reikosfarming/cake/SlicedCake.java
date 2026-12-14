package io.github.reiko45.reikosfarming.cake;

/**
 * A cake block that's eaten or handed out a slice at a time: how many slices a whole one has and how filling each is. A Bakery
 * Counter prices a whole one by its slices, and a Cake Stand cuts slices that fill as much.
 */
public interface SlicedCake {
    /** Slices in a whole cake. */
    int slices();

    /** Hunger a slice fills. */
    int sliceNutrition();

    /** How much a slice satisfies, as a saturation modifier. */
    float sliceSaturation();

    /** Hunger the whole cake fills, all its slices. */
    default int wholeNutrition() {
        return slices() * sliceNutrition();
    }
}
