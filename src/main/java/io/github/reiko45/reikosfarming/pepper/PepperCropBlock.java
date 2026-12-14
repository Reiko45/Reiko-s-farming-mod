package io.github.reiko45.reikosfarming.pepper;

import java.util.function.Supplier;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * A hot pepper plant in the field: a bushy plant grown from its seeds on farmland, that flowers white and hangs its peppers
 * green, then ripe in its own colour. It grows like wheat, in eight steps drawn in four stages. Being a plain {@link CropBlock} in
 * {@code #minecraft:crops} lets right-click harvest, sickles, the Auto-Harvester, the Farm Golem, watering, fertilizer, bees,
 * diseases and crossbreeding all work on it.
 */
public class PepperCropBlock extends CropBlock {
    private final PepperKind kind;
    private final Supplier<? extends ItemLike> seeds;

    public PepperCropBlock(Properties properties, PepperKind kind, Supplier<? extends ItemLike> seeds) {
        super(properties);
        this.kind = kind;
        this.seeds = seeds;
    }

    public PepperKind kind() {
        return kind;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows: a seedling, a leafy plant, white flowers and green peppers, ripe. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }
}
