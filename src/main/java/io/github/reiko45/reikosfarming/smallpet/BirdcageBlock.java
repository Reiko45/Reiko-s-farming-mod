package io.github.reiko45.reikosfarming.smallpet;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Birdcage, standing or hung up, with a budgie or a canary in it. Use it and the bird sings, or whistles the tune it knows; so it does
 * when a redstone signal comes on. Sneak and use it with an empty hand to open the door. A canary that feels something coming
 * ({@link CanaryEntity#danger}) turns the cage's own signal on, the stronger on a comparator the nearer it is.
 */
public class BirdcageBlock extends BaseEntityBlock {
    public static final MapCodec<BirdcageBlock> CODEC = simpleCodec(BirdcageBlock::new);
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    /** Whether the canary in it is raising the alarm. */
    public static final BooleanProperty ALARMED = BooleanProperty.create("alarmed");
    private static final VoxelShape STANDING_SHAPE = Shapes.or(box(3.0, 0.0, 3.0, 13.0, 11.0, 13.0), box(5.0, 11.0, 5.0, 11.0, 14.0, 11.0));
    private static final VoxelShape HANGING_SHAPE = Shapes.or(box(3.0, 1.0, 3.0, 13.0, 12.0, 13.0), box(5.0, 12.0, 5.0, 11.0, 16.0, 11.0));

    public BirdcageBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HANGING, false).setValue(ALARMED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING, ALARMED);
    }

    // --- Standing or hanging

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean fromAbove = context.getClickedFace() == Direction.DOWN;
        for (boolean hanging : fromAbove ? new boolean[] {true, false} : new boolean[] {false, true}) {
            BlockState state = defaultBlockState().setValue(HANGING, hanging);
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                return state;
            }
        }
        return null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction held = state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
        return Block.canSupportCenter(level, pos.relative(held), held.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side == (state.getValue(HANGING) ? Direction.UP : Direction.DOWN) && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HANGING_SHAPE : STANDING_SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BirdcageBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, SmallPets.BIRDCAGE_BLOCK_ENTITY.get(), level.isClientSide() ? BirdcageBlockEntity::clientTick : BirdcageBlockEntity::serverTick);
    }

    // --- The bird goes where the cage goes

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        CompoundTag bird = BirdcageItem.birdIn(stack);
        if (bird != null && level.getBlockEntity(pos) instanceof BirdcageBlockEntity cage) {
            cage.putIn(bird);
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BirdcageBlockEntity cage && cage.hasBird()) {
            for (ItemStack drop : drops) {
                if (drop.getItem() instanceof BirdcageItem) {
                    BirdcageItem.putIn(drop, cage.birdTag());
                    cage.emptied();
                    break;
                }
            }
        }
        return drops;
    }

    /** Broken without its cage dropping (blown up, or by somebody in creative mode), it lets the bird out. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (player.isCreative() && level.getBlockEntity(pos) instanceof BirdcageBlockEntity cage) {
            cage.letOut();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(this);
    }

    // --- Right-clicking

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BirdcageBlockEntity cage)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive() && cage.hasBird()) {
                cage.letOut();
                level.playSound(null, pos, SmallPets.CAGE_DOOR.get(), SoundSource.BLOCKS, 0.8F, 1.2F);
            } else {
                player.displayClientMessage(cage.status(), true);
                cage.perform();
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // --- Redstone

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, BlockPos neighbourPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbour, neighbourPos, movedByPiston);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BirdcageBlockEntity cage) {
            cage.powered(level.hasNeighborSignal(pos));
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(ALARMED) ? 15 : 0;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BirdcageBlockEntity cage ? cage.comparator() : 0;
    }

    /** The bird does its piece: told to the client. */
    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        super.triggerEvent(state, level, pos, id, param);
        BlockEntity cage = level.getBlockEntity(pos);
        return cage != null && cage.triggerEvent(id, param);
    }
}
