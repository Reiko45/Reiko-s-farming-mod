package io.github.reiko45.reikosfarming.rootcrop;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ginger, turmeric, wasabi or sugar beets in the field: planted on farmland, grown in eight steps drawn in four stages (a sprout, a
 * young plant, a full one, one ready to lift), and dug up ripe for more. Being a plain {@link CropBlock} in {@code #minecraft:crops}
 * lets right-click harvest, sickles, the Auto-Harvester, the Farm Golem, watering, fertilizer, bees and diseases all work on it.
 *
 * <p>How fast it grows where it is, on top of all that, is {@link RootCrops#pace}: none at all for ginger and turmeric in the snow,
 * or for wasabi with no water beside it; slower for wasabi in the open sun and sugar beets in the heat; faster for sugar beets in
 * the cool. A pace over one gives it a second try at growing now and then.
 */
public class RootCropBlock extends CropBlock {
    private final RootCrop kind;

    public RootCropBlock(Properties properties, RootCrop kind) {
        super(properties);
        this.kind = kind;
    }

    public RootCrop kind() {
        return kind;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return kind.planted();
    }

    /** Which of the four drawn stages an age (0 to 7) shows. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        double pace = RootCrops.pace(level, pos, kind);
        int tries = (int) pace;
        if (random.nextDouble() < pace - tries) {
            tries++;
        }
        for (int i = 0; i < tries; i++) {
            BlockState now = level.getBlockState(pos);
            if (!now.is(this) || isMaxAge(now)) {
                return;
            }
            super.randomTick(now, level, pos, random);
        }
    }
}
