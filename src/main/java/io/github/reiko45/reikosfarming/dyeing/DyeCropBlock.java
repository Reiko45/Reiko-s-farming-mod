package io.github.reiko45.reikosfarming.dyeing;

import java.util.function.Supplier;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Indigo, madder or weld in the field. It grows like wheat, in eight steps (drawn in four stages: sprout, leaves, buds,
 * ripe), from its own seeds on farmland. As a plain {@link CropBlock} in {@code #minecraft:crops}, every harvester, the
 * watering can, fertilizer, bees and diseases work on it with no special code, as they do on flax and cotton.
 */
public class DyeCropBlock extends CropBlock {
    private final DyePlant plant;
    private final Supplier<? extends ItemLike> seeds;

    public DyeCropBlock(Properties properties, DyePlant plant, Supplier<? extends ItemLike> seeds) {
        super(properties);
        this.plant = plant;
        this.seeds = seeds;
    }

    public DyePlant plant() {
        return plant;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }
}
