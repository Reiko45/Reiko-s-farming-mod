package io.github.reiko45.reikosfarming.penguin;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Penguin Nest Box: a low wooden burrow with a pitched roof, a round way in and a floor of pebbles. Set it near the sea for a pair of
 * penguins to live at (see {@link Penguins}). They leave Penguin Guano in it most mornings, up to {@value #MAX_GUANO} at a time.
 *
 * <p>Right-click it with an empty hand to clean it out and see who lives there. Hoppers take the guano too.
 */
public class PenguinNestBoxBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<PenguinNestBoxBlock> CODEC = simpleCodec(PenguinNestBoxBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** How much guano there is to take out of it. */
    public static final int MAX_GUANO = 4;
    public static final IntegerProperty GUANO = IntegerProperty.create("guano", 0, MAX_GUANO);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    public PenguinNestBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(GUANO, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, GUANO);
    }

    /** Its way in faces whoever sets it down. */
    @Nullable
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
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Where a penguin stands at the box at {@code pos}: just outside, one to each side of the way in. */
    public static Vec3 door(BlockPos pos, BlockState state, int side) {
        Direction facing = state.getValue(FACING);
        Direction right = facing.getClockWise();
        double across = side == 0 ? -0.4 : 0.4;
        return Vec3.atBottomCenterOf(pos).add(facing.getStepX() * 0.95 + right.getStepX() * across, 0.0,
                facing.getStepZ() * 0.95 + right.getStepZ() * across);
    }

    // --- Guano

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            int guano = state.getValue(GUANO);
            player.displayClientMessage(status(server, pos), true);
            if (guano > 0) {
                level.setBlockAndUpdate(pos, state.setValue(GUANO, 0));
                ItemStack stack = new ItemStack(Penguins.GUANO.get(), guano);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What it says when it's looked into: that it's too far from the water, empty, or who lives there and how much guano there is. */
    public static Component status(ServerLevel level, BlockPos pos) {
        int penguins = Penguins.residents(level, pos).size();
        if (penguins > 0) {
            return Component.translatable("block.reikosfarming.penguin_nest_box.lived_in", penguins, level.getBlockState(pos).getValue(GUANO));
        }
        return Component.translatable(Penguins.isGoodSpot(level, pos)
                ? "block.reikosfarming.penguin_nest_box.empty" : "block.reikosfarming.penguin_nest_box.inland");
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(GUANO) * 15 / MAX_GUANO;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(state.getBlock())) {
            level.invalidateCapabilities(pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!newState.is(state.getBlock())) {
            if (state.getValue(GUANO) > 0) {
                popResource(level, pos, new ItemStack(Penguins.GUANO.get(), state.getValue(GUANO)));
            }
            level.invalidateCapabilities(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** The box to hoppers and pipes: they can take the guano out, and put nothing in. */
    record GuanoHandler(Level level, BlockPos pos) implements IItemHandler {
        private int guano() {
            BlockState state = level.getBlockState(pos);
            return state.is(Penguins.NEST_BOX.get()) ? state.getValue(GUANO) : 0;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            int guano = guano();
            return slot == 0 && guano > 0 ? new ItemStack(Penguins.GUANO.get(), guano) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            int taken = slot == 0 ? Math.min(amount, guano()) : 0;
            if (taken <= 0) {
                return ItemStack.EMPTY;
            }
            if (!simulate) {
                level.setBlockAndUpdate(pos, level.getBlockState(pos).setValue(GUANO, guano() - taken));
            }
            return new ItemStack(Penguins.GUANO.get(), taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_GUANO;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.penguin_nest_box.hint").withStyle(ChatFormatting.GRAY));
    }
}
