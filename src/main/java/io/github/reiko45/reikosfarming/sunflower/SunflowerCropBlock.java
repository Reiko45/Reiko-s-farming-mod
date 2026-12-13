package io.github.reiko45.reikosfarming.sunflower;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Sunflowers in the field, grown from Sunflower Seeds on farmland like wheat. They shoot up taller than a player before the
 * big yellow head opens, facing the morning sun (east, like vanilla's sunflowers); a ripe head is cut for its seeds. It's
 * still one block, a plain {@link CropBlock} in {@code #minecraft:crops}, so right-click harvest, sickles, the
 * Auto-Harvester, the Farm Golem, watering, fertilizer, bees and diseases all work on it; only its drawing reaches into the
 * block above.
 */
public class SunflowerCropBlock extends CropBlock {
    public SunflowerCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return Sunflowers.SUNFLOWER_SEEDS.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows: a seedling, a leafy stem, a tall stalk with a bud, the open head. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }
}
