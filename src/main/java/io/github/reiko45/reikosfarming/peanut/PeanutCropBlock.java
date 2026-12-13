package io.github.reiko45.reikosfarming.peanut;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Peanuts in the field: a low, bushy plant grown from a Peanut planted on farmland, like a potato, that flowers yellow and
 * pushes its pods down into the soil. Being a plain {@link CropBlock} in
 * {@code #minecraft:crops} lets right-click harvest, sickles, the Auto-Harvester, the Farm Golem, watering, fertilizer, bees
 * and diseases all work on it.
 */
public class PeanutCropBlock extends CropBlock {
    public PeanutCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return Peanuts.PEANUT.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows: a sprout, a leafy clump, a flowering bush, a bush ready to dig. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }
}
