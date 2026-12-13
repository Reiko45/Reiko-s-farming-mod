package io.github.reiko45.reikosfarming.grainspirits;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/** Sorghum in the field: grown from a grain of Sorghum like wheat from seeds, and picked for its red-brown heads of grain. */
public class SorghumCropBlock extends CropBlock {
    public SorghumCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return GrainSpirits.SORGHUM.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 5 ? 2 : age >= 2 ? 1 : 0;
    }
}
