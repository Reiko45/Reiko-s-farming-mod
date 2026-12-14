package io.github.reiko45.reikosfarming.florist;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;

/**
 * The six cut flowers grown for bouquets, one of each colour. Each grows from its own seeds, bulb or tuber on farmland, is cut
 * with shears for more blooms, and makes a dye of its colour.
 */
public enum CutFlowerKind implements StringRepresentable {
    /** Big red pompom dahlias, grown from a tuber. */
    DAHLIA("dahlia", "dahlia_tuber", 0xC4233A, DyeColor.RED),
    /** Ruffled orange marigolds. */
    MARIGOLD("marigold", "marigold_seeds", 0xF08C1A, DyeColor.ORANGE),
    /** Tall white lilies, grown from a bulb. */
    LILY("lily", "lily_bulb", 0xF4F0E2, DyeColor.WHITE),
    /** Frilly pink carnations. */
    CARNATION("carnation", "carnation_seeds", 0xF08EB0, DyeColor.PINK),
    /** Spires of blue delphiniums. */
    DELPHINIUM("delphinium", "delphinium_seeds", 0x4C6FD9, DyeColor.BLUE),
    /** Purple sweet peas, climbing their stakes. */
    SWEET_PEA("sweet_pea", "sweet_pea_seeds", 0xA466CC, DyeColor.PURPLE);

    private final String name;
    private final String seedName;
    private final int color;
    private final DyeColor dye;

    CutFlowerKind(String name, String seedName, int color, DyeColor dye) {
        this.name = name;
        this.seedName = seedName;
        this.color = color;
        this.dye = dye;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The id of what's planted: seeds, a bulb or a tuber. */
    public String seedName() {
        return seedName;
    }

    /** Its petals' colour, as 0xRRGGBB: what it brings to a bouquet or a wreath. */
    public int color() {
        return color;
    }

    /** The dye it crafts into. */
    public DyeColor dye() {
        return dye;
    }

    /**
     * Wild flowers of the same colour, which now and then give this flower's seeds when picked: block tag
     * {@code reikosfarming:gives_<flower>_seeds}.
     */
    public TagKey<Block> wildFlowers() {
        return BlockTags.create(ReikosFarming.id("gives_" + name + "_seeds"));
    }
}
