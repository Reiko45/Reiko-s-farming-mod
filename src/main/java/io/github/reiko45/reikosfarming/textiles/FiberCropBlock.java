package io.github.reiko45.reikosfarming.textiles;

import java.util.function.Supplier;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Flax or cotton in the field. It grows like wheat, in eight steps (drawn in four stages: sprout, leaves, flowers, ripe),
 * from its own seeds on farmland. Being a plain {@link CropBlock} in {@code #minecraft:crops} is what lets right-click
 * harvest, sickles, the Auto-Harvester, the Farm Golem, watering, fertilizer, bees and diseases all work on it with no
 * special code.
 */
public class FiberCropBlock extends CropBlock {
    private final FiberKind kind;
    private final Supplier<? extends ItemLike> seeds;

    public FiberCropBlock(Properties properties, FiberKind kind, Supplier<? extends ItemLike> seeds) {
        super(properties);
        this.kind = kind;
        this.seeds = seeds;
    }

    public FiberKind kind() {
        return kind;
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
