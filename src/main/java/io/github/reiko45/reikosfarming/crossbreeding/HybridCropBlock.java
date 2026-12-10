package io.github.reiko45.reikosfarming.crossbreeding;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A hybrid crop: one of this mod's new crops that only comes from crossbreeding. It grows like
 * vanilla beetroot, in four stages, from its own seeds on farmland. Being a plain
 * {@link CropBlock} in {@code #minecraft:crops} is what lets right-click harvest, sickles, the
 * Auto-Harvester, watering, quality and diseases all work on it with no special code.
 *
 * <p>Each hybrid also has a rare shiny form, its own block and seeds, that only comes from a
 * mutation when it sprouts on Crop Sticks (see {@link Mutations}). A shiny crop sparkles and grows
 * twice as fast; its loot table, tags and the crop quality modifier give it the rest of its edge.
 */
public class HybridCropBlock extends CropBlock {
    public static final int MAX_AGE = 3;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static final VoxelShape[] SHAPE_BY_AGE = {
            Block.box(0.0, 0.0, 0.0, 16.0, 3.0, 16.0),
            Block.box(0.0, 0.0, 0.0, 16.0, 6.0, 16.0),
            Block.box(0.0, 0.0, 0.0, 16.0, 9.0, 16.0),
            Block.box(0.0, 0.0, 0.0, 16.0, 12.0, 16.0)
    };

    private final Supplier<? extends ItemLike> seeds;
    private final boolean shiny;

    public HybridCropBlock(Properties properties, Supplier<? extends ItemLike> seeds, boolean shiny) {
        super(properties);
        this.seeds = seeds;
        this.shiny = shiny;
    }

    /** Whether this is a hybrid's rare shiny form. */
    public boolean isShiny() {
        return shiny;
    }

    @Override
    protected IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return MAX_AGE;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }

    /**
     * Four stages instead of wheat's eight, so like beetroot each try is a little less likely to
     * grow: two tries in three. A shiny crop gets twice that: one try, and a second one time in three.
     */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int tries = growthTries(shiny, random);
        for (int i = 0; i < tries; i++) {
            BlockState now = i == 0 ? state : level.getBlockState(pos);
            if (!now.is(this)) {
                return; // eaten by pests, or changed by another mod's growth event
            }
            super.randomTick(now, level, pos, random);
        }
    }

    /** How many of vanilla's growth tries one random tick gives a hybrid: 2/3 on average, 4/3 when shiny. */
    public static int growthTries(boolean shiny, RandomSource random) {
        return shiny ? (random.nextInt(3) == 0 ? 2 : 1) : (random.nextInt(3) != 0 ? 1 : 0);
    }

    /**
     * A shiny crop twinkles with little gold sparkles, more of them once it is ripe. The game only
     * calls this now and then for each block near the player, like a torch's flame.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!shiny) {
            return;
        }
        int sparkles = isMaxAge(state) ? 1 + random.nextInt(2) : random.nextInt(2);
        double top = SHAPE_BY_AGE[getAge(state)].max(Direction.Axis.Y);
        for (int i = 0; i < sparkles; i++) {
            level.addParticle(ParticleTypes.WAX_ON, pos.getX() + 0.15 + random.nextDouble() * 0.7,
                    pos.getY() + 0.1 + random.nextDouble() * top, pos.getZ() + 0.15 + random.nextDouble() * 0.7,
                    0.0, 0.02, 0.0);
        }
    }

    @Override
    protected int getBonemealAgeIncrease(Level level) {
        return super.getBonemealAgeIncrease(level) / 3;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE_BY_AGE[getAge(state)];
    }
}
