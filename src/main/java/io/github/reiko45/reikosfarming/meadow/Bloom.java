package io.github.reiko45.reikosfarming.meadow;

import java.util.function.Supplier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * What a wildflower sprout will bloom into: one of the five wildflowers, or one of the meadow flowers vanilla already has.
 * A Meadow Seed Mix sows any of them; a flower's own mix sows only that flower.
 */
public enum Bloom implements StringRepresentable {
    CLOVER("clover", () -> Meadows.flower(WildflowerKind.CLOVER)),
    LAVENDER("lavender", () -> Meadows.flower(WildflowerKind.LAVENDER)),
    HEATHER("heather", () -> Meadows.flower(WildflowerKind.HEATHER)),
    BUCKWHEAT("buckwheat", () -> Meadows.flower(WildflowerKind.BUCKWHEAT)),
    FIREWEED("fireweed", () -> Meadows.flower(WildflowerKind.FIREWEED)),
    DANDELION("dandelion", () -> Blocks.DANDELION),
    POPPY("poppy", () -> Blocks.POPPY),
    CORNFLOWER("cornflower", () -> Blocks.CORNFLOWER),
    OXEYE_DAISY("oxeye_daisy", () -> Blocks.OXEYE_DAISY),
    AZURE_BLUET("azure_bluet", () -> Blocks.AZURE_BLUET),
    ALLIUM("allium", () -> Blocks.ALLIUM);

    private final String name;
    private final Supplier<Block> flower;

    Bloom(String name, Supplier<Block> flower) {
        this.name = name;
        this.flower = flower;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The flower a sprout of this kind opens into. */
    public Block flower() {
        return flower.get();
    }

    /** The sprout of one of the five wildflowers. */
    public static Bloom of(WildflowerKind kind) {
        return values()[kind.ordinal()];
    }
}
