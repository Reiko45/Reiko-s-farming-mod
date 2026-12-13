package io.github.reiko45.reikosfarming.compost;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Turning Bin: an eight-sided wooden drum on a stand, with a crank to turn it. It's the Compost Bin's upgrade: the
 * same scraps make twice the Fertilizer, it holds four batches at once, and Manure from round a Feeding Trough makes it
 * rot three times as fast (see {@link TurningBinBlockEntity}).
 *
 * <ul>
 *   <li>Right-click with crops, scraps or Manure to put them in; hoppers and pipes fill it from any side too.</li>
 *   <li>Right-click with an empty hand to turn the drum: it airs the pile for a minute, so it rots at full speed, and
 *       hands over any Fertilizer that's ready. A redstone pulse turns it too, and a Windmill on Mill Shafts above or a
 *       Water Wheel beside it keeps it turning by itself. A hopper underneath takes the Fertilizer out.</li>
 * </ul>
 */
public class TurningBinBlock extends BaseEntityBlock {
    public static final MapCodec<TurningBinBlock> CODEC = simpleCodec(TurningBinBlock::new);
    /** Which way the front faces; the drum's axle runs across it, the crank on the right. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** A batch with Manure in it is rotting: it steams. */
    public static final BooleanProperty HOT = BooleanProperty.create("hot");
    /** A windmill above or a water wheel beside is turning the drum. */
    public static final BooleanProperty WIND = BooleanProperty.create("wind");
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 3, 15), box(2, 3, 2, 14, 14.5, 14));

    public TurningBinBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HOT, false).setValue(WIND, false)
                .setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HOT, WIND, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** The stand is drawn as a block; the drum, which turns, by {@code TurningBinRenderer}. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurningBinBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? createTickerHelper(type, Composting.TURNING_BIN_BLOCK_ENTITY.get(), TurningBinBlockEntity::clientTick)
                : createTickerHelper(type, Composting.TURNING_BIN_BLOCK_ENTITY.get(), TurningBinBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // turn it, see useWithoutItem
        }
        if (!TurningBinBlockEntity.composts(stack) || !(level.getBlockEntity(pos) instanceof TurningBinBlockEntity bin)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int taken = bin.add(stack, false);
            if (taken > 0) {
                stack.consume(taken, player);
                level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                player.displayClientMessage(bin.status(), true);
            } else {
                player.displayClientMessage(Component.translatable(stack.is(Composting.MANURE.get())
                        && bin.getMatter() + TurningBinBlockEntity.POINTS_PER_ITEM <= TurningBinBlockEntity.MAX_MATTER
                        ? "block.reikosfarming.turning_bin.full_of_manure" : "block.reikosfarming.turning_bin.full_of_scraps"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** An empty hand turns the drum, and takes out any Fertilizer that's ready. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TurningBinBlockEntity bin)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        bin.turn();
        ItemStack fertilizer = bin.takeFertilizer();
        if (!fertilizer.isEmpty()) {
            player.getInventory().placeItemBackInInventory(fertilizer);
            level.playSound(null, pos, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        player.displayClientMessage(bin.status(), true);
        return InteractionResult.CONSUME;
    }

    // --- Redstone: a rising edge turns the drum

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        if (level.isClientSide()) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            if (powered && level.getBlockEntity(pos) instanceof TurningBinBlockEntity bin) {
                bin.turn();
            }
        }
    }

    /** A hot batch steams out of the drum. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(HOT) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.95,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.02, 0.0);
        }
    }

    /** Breaking it spills the Fertilizer; the half-rotted pile is lost. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TurningBinBlockEntity bin) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), bin.takeFertilizer());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much Fertilizer is ready

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof TurningBinBlockEntity bin) || bin.getFertilizer() <= 0) {
            return 0;
        }
        return 1 + bin.getFertilizer() * 14 / TurningBinBlockEntity.MAX_FERTILIZER;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.turning_bin.hint").withStyle(ChatFormatting.GRAY));
    }
}
