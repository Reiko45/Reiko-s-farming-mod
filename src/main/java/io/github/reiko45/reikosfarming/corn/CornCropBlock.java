package io.github.reiko45.reikosfarming.corn;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Corn in the field. It grows like wheat, in eight steps (drawn in four stages: a sprout, leafy stalks, tall stalks with
 * tassels, and stalks with ears), from Corn planted on farmland, and gives Corn back, like carrots. Being a plain
 * {@link CropBlock} in {@code #minecraft:crops} is what lets right-click harvest, sickles, the Auto-Harvester, the Farm Golem,
 * watering, fertilizer, bees and diseases all work on it with no special code.
 */
public class CornCropBlock extends CropBlock {
    public CornCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return CornDrying.CORN.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }
}
