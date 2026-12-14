package io.github.reiko45.reikosfarming.planter;

import io.github.reiko45.reikosfarming.Config;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A kitchen herb growing from its seeds: a low leafy plant that fills out and bushes up, in eight steps drawn in four stages.
 * Being a plain {@link CropBlock} in {@code #minecraft:crops} lets right-click harvest, sickles, the Auto-Harvester, the Farm
 * Golem, watering, fertilizer, bees and diseases all work on it.
 *
 * <p>Herbs love a pot: in a Window Box or Planter each growth roll gets a second try ({@code planterHerbBonus}). Ripe mint creeps
 * into an empty Window Box or Planter right beside its own ({@code mintSpreads}).
 */
public class HerbCropBlock extends CropBlock {
    /** Chance, each random tick, that ripe mint tries to creep next door. */
    public static final float MINT_SPREAD_CHANCE = 0.2F;

    private final HerbKind kind;
    private final Supplier<? extends ItemLike> seeds;

    public HerbCropBlock(Properties properties, HerbKind kind, Supplier<? extends ItemLike> seeds) {
        super(properties);
        this.kind = kind;
        this.seeds = seeds;
    }

    public HerbKind kind() {
        return kind;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows: seedling, young plant, leafy, ripe. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }

    /** Whether the herb at {@code pos} grows in a Window Box or Planter. */
    public static boolean inPlanter(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).getBlock() instanceof PlanterBlock;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return kind == HerbKind.MINT || super.isRandomlyTicking(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isMaxAge(state)) {
            if (kind == HerbKind.MINT && Config.MINT_SPREADS.get() && random.nextFloat() < MINT_SPREAD_CHANCE) {
                spread(level, pos, random);
            }
            return;
        }
        super.randomTick(state, level, pos, random);
        if (inPlanter(level, pos) && random.nextDouble() < Config.PLANTER_HERB_BONUS.get()) {
            BlockState now = level.getBlockState(pos);
            if (now.is(this) && !isMaxAge(now)) {
                super.randomTick(now, level, pos, random);
            }
        }
    }

    /**
     * Ripe mint creeps into the Window Box or Planter on one side of its own, if that's empty and the mint could grow there.
     * Returns whether it spread.
     */
    public boolean spread(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!inPlanter(level, pos)) {
            return false;
        }
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos next = pos.relative(side);
        BlockState sprout = getStateForAge(0);
        if (!level.isEmptyBlock(next) || !(level.getBlockState(next.below()).getBlock() instanceof PlanterBlock)
                || !sprout.canSurvive(level, next)) {
            return false;
        }
        level.setBlock(next, sprout, Block.UPDATE_ALL);
        return true;
    }
}
