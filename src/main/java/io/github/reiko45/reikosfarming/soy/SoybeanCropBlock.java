package io.github.reiko45.reikosfarming.soy;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Soybeans in the field. They grow like wheat, in eight steps (drawn in four stages: sprout, leaves, flowers, pods), from
 * Soybeans planted on farmland, and give Soybeans back, like carrots. Being a plain {@link CropBlock} in
 * {@code #minecraft:crops} is what lets right-click harvest, sickles, the Auto-Harvester, the Farm Golem, watering,
 * fertilizer, bees and diseases all work on it with no special code.
 */
public class SoybeanCropBlock extends CropBlock {
    public SoybeanCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return SoyFoods.SOYBEANS.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }
}
