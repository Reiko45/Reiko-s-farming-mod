package io.github.reiko45.reikosfarming.rootcrop;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Saffron Crocus, grown from a corm on grass, dirt or farmland. It comes up as a tuft of grassy leaves, sets a bud, and opens a
 * lilac flower with three red threads in it: the saffron.
 *
 * <ul>
 *   <li>Saffron is picked by hand, strand by strand: each right-click on an open flower takes one Saffron, three to a flower.
 *       Once the last is picked the flower fades back to leaves and grows another. Sickles, harvesters and golems leave it be.</li>
 *   <li>It grows {@code saffronGrowthChance} of its random ticks, in daylight or under a light. It's hardy: the frost doesn't
 *       mind it. Bone meal hurries it along.</li>
 *   <li>Breaking it gives its corm back, and a grown one (not just sprouted) has made a new corm beside it
 *       {@code saffronCormChance} of the time, so a patch spreads. The threads in a broken flower are crushed and lost.</li>
 * </ul>
 */
public class SaffronCrocusBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<SaffronCrocusBlock> CODEC = simpleCodec(SaffronCrocusBlock::new);
    /** 0 a sprouting corm, 1 grassy leaves, 2 a bud, 3 in flower. */
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final int FLOWERING = 3;
    /** Where it goes back to when the last thread is picked: leaves, to bud and flower again. */
    public static final int FADED_AGE = 1;
    /** The red threads still in an open flower. */
    public static final IntegerProperty STRANDS = IntegerProperty.create("strands", 0, 3);
    public static final int MAX_STRANDS = 3;
    /** Light the leaves need to grow, like a crop. */
    public static final int MIN_LIGHT = 9;
    private static final VoxelShape SPROUT_SHAPE = box(6, 0, 6, 10, 4, 10);
    private static final VoxelShape LEAVES_SHAPE = box(4, 0, 4, 12, 8, 12);
    private static final VoxelShape FLOWER_SHAPE = box(4, 0, 4, 12, 10, 12);

    public SaffronCrocusBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(STRANDS, MAX_STRANDS));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, STRANDS);
    }

    /** Whether {@code state} is an open Saffron Crocus with a thread left to pick. */
    public static boolean hasStrands(BlockState state) {
        return state.getBlock() instanceof SaffronCrocusBlock && state.getValue(AGE) == FLOWERING && state.getValue(STRANDS) > 0;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(RootSpices.SAFFRON_CORM.get());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AGE)) {
            case 0 -> SPROUT_SHAPE;
            case FLOWERING -> FLOWER_SHAPE;
            default -> LEAVES_SHAPE;
        };
    }

    // --- Growing

    /** The crocus one stage on: an opening flower has all three threads. */
    public static BlockState grown(BlockState state) {
        int age = Math.min(FLOWERING, state.getValue(AGE) + 1);
        return state.setValue(AGE, age).setValue(STRANDS, MAX_STRANDS);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < FLOWERING;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(AGE) >= FLOWERING || level.getRawBrightness(pos.above(), 0) < MIN_LIGHT) {
            return;
        }
        if (CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.SAFFRON_GROWTH_CHANCE.get())) {
            BlockState grown = grown(state);
            level.setBlock(pos, grown, Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(grown));
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(AGE) < FLOWERING;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, grown(state), Block.UPDATE_CLIENTS);
    }

    // --- Picking, strand by strand

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!hasStrands(state)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            pickStrand(serverLevel, pos, state, player, stack -> popResource(level, pos, stack));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Picks one red thread out of an open flower: a Saffron goes to {@code dropSink}. The last thread picked, the flower fades back
     * to leaves to grow another. Returns false, changing nothing, if there's no thread to pick.
     */
    public static boolean pickStrand(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player,
            Consumer<ItemStack> dropSink) {
        if (!hasStrands(state)) {
            return false;
        }
        dropSink.accept(new ItemStack(RootSpices.SAFFRON.get()));
        int left = state.getValue(STRANDS) - 1;
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.6F, 1.6F + left * 0.15F);
        BlockState picked = left > 0 ? state.setValue(STRANDS, left) : state.setValue(AGE, FADED_AGE).setValue(STRANDS, MAX_STRANDS);
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        if (player != null && left == 0) {
            player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        }
        return true;
    }

    /** A crocus that's grown past a sprout has made a new corm beside the old one, now and then: it comes up when it's dug. */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (state.getValue(AGE) > 0 && level.getRandom().nextDouble() < Config.SAFFRON_CORM_CHANCE.get()) {
            popResource(level, pos, new ItemStack(RootSpices.SAFFRON_CORM.get()));
        }
    }
}
