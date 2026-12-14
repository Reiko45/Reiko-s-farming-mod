package io.github.reiko45.reikosfarming.paper;

import net.minecraft.util.StringRepresentable;

/** What a Paper Press's vat shows: nothing, clear water, or pulp, cream-coloured and thick. */
public enum PressContents implements StringRepresentable {
    EMPTY("empty"),
    WATER("water"),
    PULP("pulp");

    private final String name;

    PressContents(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
