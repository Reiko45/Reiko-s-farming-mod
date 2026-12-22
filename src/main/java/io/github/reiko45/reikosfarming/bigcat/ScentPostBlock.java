package io.github.reiko45.reikosfarming.bigcat;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Scent Post: a post with a rag of big cat smell tied round it. Deer, rabbits, boar, foxes, raccoons and the like
 * ({@link BigCats#SCENT_POST_DETERS}) won't stay within {@code scentPostRadius} blocks of it ({@link AvoidScentGoal}). The smell
 * fades over {@code scentPostDays} days; more Big Cat Dung freshens it up.
 */
public class ScentPostBlock extends Block {
    public static final MapCodec<ScentPostBlock> CODEC = simpleCodec(ScentPostBlock::new);
    /** How strong it smells, from {@value #FRESH} down to nothing at all. */
    public static final int FRESH = 4;
    public static final IntegerProperty SCENT = IntegerProperty.create("scent", 0, FRESH);
    /** How many random ticks a block gets in a day, about, at the usual speed. */
    private static final double RANDOM_TICKS_A_DAY = 24000.0 * 3.0 / 4096.0;
    private static final VoxelShape SHAPE = box(5.0, 0.0, 5.0, 11.0, 16.0, 11.0);

    public ScentPostBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SCENT, FRESH));
    }

    @Override
    protected MapCodec<ScentPostBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SCENT);
    }

    /** Whether it still smells of anything. */
    public static boolean smells(BlockState state) {
        return state.getValue(SCENT) > 0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** The smell fades a step at a time. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < FRESH / (BigCats.scentDays() * RANDOM_TICKS_A_DAY)) {
            fade(state, level, pos);
        }
    }

    /** It smells a step less strongly. */
    public static void fade(BlockState state, Level level, BlockPos pos) {
        if (smells(state)) {
            level.setBlockAndUpdate(pos, state.setValue(SCENT, state.getValue(SCENT) - 1));
        }
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return smells(state);
    }

    /** Big Cat Dung makes it smell as good as new. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!stack.is(BigCats.DUNG.get()) || state.getValue(SCENT) >= FRESH) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide()) {
            BlockState fresh = state.setValue(SCENT, FRESH);
            level.setBlockAndUpdate(pos, fresh);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, fresh));
            level.playSound(null, pos, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** A whiff of it now and then, more while it's fresh. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(8) < state.getValue(SCENT)) {
            level.addParticle(ParticleTypes.MYCELIUM, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.5 + random.nextDouble() * 0.6,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.01, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("block.reikosfarming.scent_post.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
