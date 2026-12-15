package io.github.reiko45.reikosfarming.heirloom;

import net.minecraft.util.StringRepresentable;

/**
 * What saved seed gets better at, a little at a time, over the generations it's grown and saved again. See {@link Heirlooms}.
 */
public enum HeirloomTrait implements StringRepresentable {
    /** Shrugs off blight, pests and frost: grown somewhere cold, dry or sick, the hardy plants are the ones whose seed is saved. */
    HARDINESS("hardiness"),
    /** Bigger harvests: grown on fertilized or rich soil, the biggest plants give the seed. */
    SIZE("size"),
    /** Better-tasting produce, more often silver and gold: pollinated by bees or butterflies, or a harvest that came out silver or gold. */
    FLAVOR("flavor");

    private final String name;

    HeirloomTrait(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public String translationKey() {
        return "heirloom.reikosfarming.trait." + name;
    }
}
