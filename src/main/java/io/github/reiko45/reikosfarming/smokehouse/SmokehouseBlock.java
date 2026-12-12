package io.github.reiko45.reikosfarming.smokehouse;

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
import net.minecraft.util.StringUtil;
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
 * A little wooden smokehouse with a slatted door and a brick chimney, set over a campfire.
 *
 * <ul>
 *   <li>Right-click with raw meat or fish to hang it on a hook. Six things fit.</li>
 *   <li>Right-click with an empty hand to take the smoked food down, or to see how long is left.
 *       Sneak to take everything down, smoked or not.</li>
 *   <li>It only smokes with a lit campfire one or two blocks below it. Smoke rises from the
 *       chimney while it works.</li>
 *   <li>Hoppers and pipes can hang things in it and take the smoked food out.</li>
 * </ul>
 */
public class SmokehouseBlock extends BaseEntityBlock {
    public static final MapCodec<SmokehouseBlock> CODEC = simpleCodec(SmokehouseBlock::new);
    /** Which way the slatted door faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether something is smoking inside, over a lit fire: smoke curls from the chimney. */
    public static final BooleanProperty SMOKING = BooleanProperty.create("smoking");

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 13.0, 15.0),
            Block.box(0.0, 13.0, 0.0, 16.0, 15.0, 16.0));

    public SmokehouseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SMOKING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SMOKING);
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmokehouseBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Smokehouse.SMOKEHOUSE_BLOCK_ENTITY.get(), SmokehouseBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof SmokehouseBlockEntity smokehouse)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!smokehouse.canSmoke(stack) || smokehouse.freeSlot() < 0) {
            // With smoked food waiting, any click takes it down (see useWithoutItem). Otherwise the
            // item does what it normally does, such as placing a torch next to the Smokehouse.
            if (smokehouse.smokedCount() > 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (smokehouse.canSmoke(stack)) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.smokehouse.full"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide() && smokehouse.hang(stack)) {
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SmokehouseBlockEntity smokehouse)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = player.isSecondaryUseActive() ? smokehouse.takeAll() : smokehouse.takeSmoked();
            if (taken.isEmpty()) {
                player.displayClientMessage(status(level, pos, smokehouse), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.6F, 1.3F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the Smokehouse is doing, shown above the hotbar: empty, waiting for a fire, or how long is left. */
    static Component status(Level level, BlockPos pos, SmokehouseBlockEntity smokehouse) {
        if (smokehouse.smokingCount() == 0) {
            return Component.translatable("block.reikosfarming.smokehouse.empty");
        }
        if (!SmokehouseBlockEntity.hasSmoke(level, pos)) {
            return Component.translatable("block.reikosfarming.smokehouse.no_fire", smokehouse.smokingCount());
        }
        String timeLeft = StringUtil.formatTickDuration(smokehouse.longestTimeLeft(), level.tickRateManager().tickrate());
        return Component.translatable("block.reikosfarming.smokehouse.status", smokehouse.smokingCount(), timeLeft);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SmokehouseBlockEntity smokehouse) {
            Containers.dropContents(level, pos, smokehouse.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Smoke from the chimney, and a wisp through the door now and then

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SMOKING)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        // The chimney stands at the back right of the roof, seen from the door.
        Direction back = facing.getOpposite();
        Direction right = facing.getCounterClockWise();
        double x = pos.getX() + 0.5 + back.getStepX() * 0.22 + right.getStepX() * 0.22;
        double z = pos.getZ() + 0.5 + back.getStepZ() * 0.22 + right.getStepZ() * 0.22;
        double y = pos.getY() + 1.25;
        if (random.nextInt(3) == 0) {
            level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x + random.nextDouble() * 0.1 - 0.05, y,
                    z + random.nextDouble() * 0.1 - 0.05, 0.0, 0.05, 0.0);
        }
        level.addParticle(ParticleTypes.WHITE_SMOKE, x, y, z, 0.0, 0.02, 0.0);
        if (random.nextInt(4) == 0) {
            double doorX = pos.getX() + 0.5 + facing.getStepX() * 0.52 + (random.nextDouble() - 0.5) * 0.6;
            double doorZ = pos.getZ() + 0.5 + facing.getStepZ() * 0.52 + (random.nextDouble() - 0.5) * 0.6;
            level.addParticle(ParticleTypes.WHITE_SMOKE, doorX, pos.getY() + 0.45 + random.nextDouble() * 0.3, doorZ, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(40) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                    0.4F, 0.8F + random.nextFloat() * 0.2F, false);
        }
    }

    // --- Comparators read how much smoked food is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SmokehouseBlockEntity smokehouse
                ? smokehouse.smokedCount() * 15 / SmokehouseBlockEntity.SLOTS : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.smokehouse.hint").withStyle(ChatFormatting.GRAY));
    }
}
