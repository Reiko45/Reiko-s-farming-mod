package io.github.reiko45.reikosfarming.cookie;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Gingerbread House for the table: gingerbread walls with a door and windows, a roof iced with white piping and studded with
 * sweets, and a chimney. Flint and steel (or a fire charge) lights a candle inside, so its windows glow; sneak with an empty hand to
 * snuff it. With an empty hand, a hungry player breaks a piece off and eats it: the chimney first, then one side of the roof, then
 * the other, then the rest.
 */
public class GingerbreadHouseBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<GingerbreadHouseBlock> CODEC = simpleCodec(GingerbreadHouseBlock::new);
    public static final int PIECES = 4;
    /** How many pieces are gone. */
    public static final IntegerProperty BITES = IntegerProperty.create("bites", 0, PIECES - 1);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int NUTRITION = 3;
    public static final float SATURATION = 0.4F;
    private static final VoxelShape WALLS = Block.box(3, 0, 3, 13, 7, 13);
    private static final VoxelShape WHOLE = Shapes.or(WALLS, Block.box(2, 7, 2, 14, 13, 14));

    public GingerbreadHouseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BITES, 0).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BITES, LIT);
    }

    /** A candle inside lights the windows up. */
    public static int lightLevel(BlockState state) {
        return state.getValue(LIT) ? 8 : 0;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(BITES) >= 3 ? WALLS : WHOLE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if ((stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) && !state.getValue(LIT)) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
                if (stack.is(Items.FLINT_AND_STEEL)) {
                    level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                } else {
                    level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    stack.consume(1, player);
                }
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive() && state.getValue(LIT)) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!player.canEat(false)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            nibble(state, level, pos, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** {@code player} breaks a piece off and eats it; the last piece takes the house. */
    public static void nibble(BlockState state, LevelAccessor level, BlockPos pos, Player player) {
        player.getFoodData().eat(NUTRITION, SATURATION);
        player.awardStat(Stats.ITEM_USED.get(state.getBlock().asItem()));
        level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 1.1F);
        level.gameEvent(player, GameEvent.EAT, pos);
        int bites = state.getValue(BITES);
        if (bites < PIECES - 1) {
            level.setBlock(pos, state.setValue(BITES, bites + 1), Block.UPDATE_ALL);
        } else {
            level.removeBlock(pos, false);
            level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
        }
    }

    /** A wisp of smoke from the chimney while the candle's lit and there's still a chimney. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && state.getValue(BITES) == 0 && random.nextInt(4) == 0) {
            float[] chimney = chimney(state.getValue(FACING));
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + chimney[0] / 16.0, pos.getY() + 15.5 / 16.0, pos.getZ() + chimney[1] / 16.0,
                    0.0, 0.02, 0.0);
        }
    }

    /** Where the chimney stands, {x, z} in sixteenths, on a house facing {@code facing}: back and to the left, as seen from the door. */
    public static float[] chimney(Direction facing) {
        // Facing north: the door is on the north side and the chimney stands at x 10.5, z 9.5 (the model's numbers).
        float x = 10.5F;
        float z = 9.5F;
        return switch (facing) {
            case SOUTH -> new float[] {16 - x, 16 - z};
            case WEST -> new float[] {z, 16 - x};
            case EAST -> new float[] {16 - z, x};
            default -> new float[] {x, z};
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    // --- It sits on something solid, like a cake

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isSolid();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
