package io.github.reiko45.reikosfarming.sake;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/** Rice in the field: grown from a grain of Rice like wheat from seeds, and picked for a handful of Rice. */
public class RiceCropBlock extends CropBlock {
    public RiceCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return SakeBrewing.RICE.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 5 ? 2 : age >= 2 ? 1 : 0;
    }
}
