package io.github.reiko45.reikosfarming.potato;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.PotatoBlock;

/**
 * Russet, red or purple potatoes in the field: planted on farmland from a potato (or a chitted one, a few steps on), grown in eight
 * steps drawn in four stages like other potatoes (shoots, a leafy plant, one in flower, one dying back over its potatoes), and
 * lifted ripe for two to five more. Being a plain potato crop in {@code #minecraft:crops} lets right-click harvest, sickles, the
 * Auto-Harvester, the Farm Golem, watering, fertilizer, bees, crop quality and diseases all work on it.
 */
public class PotatoCropBlock extends PotatoBlock {
    private final PotatoVariety variety;

    public PotatoCropBlock(Properties properties, PotatoVariety variety) {
        super(properties);
        this.variety = variety;
    }

    public PotatoVariety variety() {
        return variety;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return variety.potato();
    }

    /** Which of the four drawn stages an age (0 to 7) shows, as for vanilla potatoes. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }
}
