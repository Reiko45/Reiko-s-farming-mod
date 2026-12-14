package io.github.reiko45.reikosfarming.paper;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Hemp in the field: grown from Hemp Seeds on farmland, like wheat, in eight steps drawn in four stages (a sprout, a leafy
 * stem, a tall plant with its narrow fingered leaves, and stalks ripe and taller than a player can reach, gone pale gold).
 * Being a plain {@link CropBlock} in {@code #minecraft:crops} lets right-click harvest, sickles, scythes, the Auto-Harvester,
 * the Farm Golem, watering, fertilizer, bees and diseases all work on it.
 */
public class HempCropBlock extends CropBlock {
    public HempCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return Papermaking.HEMP_SEEDS.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }
}
