package io.github.reiko45.reikosfarming.spread;

import java.util.function.Supplier;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Chickpeas or garlic in the field: grown from a chickpea or a clove of garlic planted on farmland, in eight steps drawn in four
 * stages (a sprout, a young plant, a full one, one ready to pick), and picked for more. Being a plain {@link CropBlock} in
 * {@code #minecraft:crops} lets right-click harvest, sickles, the Auto-Harvester, the Farm Golem, watering, fertilizer, bees and
 * diseases all work on it.
 */
public class SpreadCropBlock extends CropBlock {
    private final SpreadCrop kind;
    private final Supplier<? extends ItemLike> seed;

    public SpreadCropBlock(Properties properties, SpreadCrop kind, Supplier<? extends ItemLike> seed) {
        super(properties);
        this.kind = kind;
        this.seed = seed;
    }

    public SpreadCrop kind() {
        return kind;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seed.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }
}
