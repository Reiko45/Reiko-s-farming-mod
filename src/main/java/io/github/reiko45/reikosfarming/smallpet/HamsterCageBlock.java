package io.github.reiko45.reikosfarming.smallpet;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.growlight.GrowLightBlock;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Hamster Cage: a tray of shavings, bars, and a wheel. Put a hamster in and give it seeds, and all night it runs: a seed keeps it at it for
 * {@code hamsterWheelTime}. While the wheel turns the cage gives a redstone signal, and keeps half as many Grow Lights lit as a mill would.
 * Sneak and use it with an empty hand to have the hamster out again.
 */
public class HamsterCageBlock extends BaseEntityBlock {
    public static final MapCodec<HamsterCageBlock> CODEC = simpleCodec(HamsterCageBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether the wheel's going round. */
    public static final BooleanProperty RUNNING = BooleanProperty.create("running");
    /** How many mills the wheel's as good as. */
    public static final float WHEEL_POWER = 0.5F;
    private static final String KEY = "block.reikosfarming.hamster_cage.";
    private static final VoxelShape SHAPE = box(0.5, 0.0, 0.5, 15.5, 14.0, 15.5);

    public HamsterCageBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RUNNING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, RUNNING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
        return new HamsterCageBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, SmallPets.HAMSTER_CAGE_BLOCK_ENTITY.get(), level.isClientSide() ? HamsterCageBlockEntity::clientTick : HamsterCageBlockEntity::serverTick);
    }

    /** Whether there's a hamster running in a cage at {@code pos}. */
    public static boolean isPowering(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof HamsterCageBlock && state.getValue(RUNNING);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HamsterCageBlockEntity cage)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(SmallPets.POCKET_HAMSTER.get()) && !cage.hasHamster()) {
            if (!level.isClientSide()) {
                cage.putIn(stack);
                stack.consume(1, player);
                level.playSound(null, pos, SmallPets.CAGE_DOOR.get(), SoundSource.BLOCKS, 0.8F, 1.1F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(SmallPets.HAMSTER_GATHERS)) {
            if (!level.isClientSide()) {
                int added = cage.addSeeds(stack, false);
                if (added > 0) {
                    stack.consume(added, player);
                    level.playSound(null, pos, SmallPets.HAMSTER_STUFF.get(), SoundSource.BLOCKS, 0.6F, 0.9F);
                }
                player.displayClientMessage(status(cage), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof HamsterCageBlockEntity cage) {
            if (player.isSecondaryUseActive() && cage.hasHamster()) {
                player.getInventory().placeItemBackInInventory(cage.takeOut());
                level.playSound(null, pos, SmallPets.CAGE_DOOR.get(), SoundSource.BLOCKS, 0.8F, 0.9F);
            } else {
                player.displayClientMessage(status(cage), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How the hamster's doing, shown above the hotbar. */
    public static Component status(HamsterCageBlockEntity cage) {
        int seeds = cage.seeds().getCount();
        if (!cage.hasHamster()) {
            return Component.translatable(KEY + "empty", seeds);
        }
        return Component.translatable(KEY + (cage.isRunning() ? "running" : cage.isAwake() ? "hungry" : "asleep"), seeds);
    }

    /** Everybody out, and the seeds. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof HamsterCageBlockEntity cage) {
                cage.spill();
            }
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Redstone

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** While the wheel's turning; but not to a Grow Light, which a signal would switch off. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(RUNNING) && !(level.getBlockState(pos.relative(direction.getOpposite())).getBlock() instanceof GrowLightBlock) ? 15 : 0;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** How full its bowl is. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof HamsterCageBlockEntity cage) || cage.seeds().isEmpty()) {
            return 0;
        }
        return 1 + cage.seeds().getCount() * 14 / HamsterCageBlockEntity.SEEDS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
