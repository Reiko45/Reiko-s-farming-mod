package io.github.reiko45.reikosfarming.grain;

import java.util.function.Supplier;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Rye, barley, oats or spelt in the field: grown from a grain of it like wheat from seeds, in eight steps drawn in four stages
 * (a sprout, a leafy tuft, green heads, ripe gold), and picked for more grain. Being a plain {@link CropBlock} in
 * {@code #minecraft:crops} lets right-click harvest, sickles, scythes, the Auto-Harvester, the Farm Golem, watering, fertilizer,
 * bees and diseases all work on it.
 */
public class GrainCropBlock extends CropBlock {
    private final GrainKind kind;
    private final Supplier<? extends ItemLike> grain;

    public GrainCropBlock(Properties properties, GrainKind kind, Supplier<? extends ItemLike> grain) {
        super(properties);
        this.kind = kind;
        this.grain = grain;
    }

    public GrainKind kind() {
        return kind;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return grain.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 5 ? 2 : age >= 2 ? 1 : 0;
    }
}
