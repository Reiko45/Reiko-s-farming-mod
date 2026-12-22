package io.github.reiko45.reikosfarming.deepsea;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Lobster Pot: a cage of laths and net with a hole in it that's easy to find from the outside. It lies on the bottom of the sea, on a rope
 * to a {@link LobsterBuoyBlock buoy} on the surface.
 *
 * <ul>
 *   <li>Use it on the water, from the shore or a boat, and it goes down to the bottom, {@code lobsterPotRope} blocks at most
 *       ({@link LobsterPotItem}).</li>
 *   <li>It needs bait: fish or shellfish, on the pot or its buoy. An empty hand on either takes the catch, or says how it's doing; crouch to
 *       take the bait back.</li>
 *   <li>Break the buoy, and it all comes up. Hoppers put bait in and take the catch out; a comparator reads how full it is.</li>
 * </ul>
 */
public class LobsterPotBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<LobsterPotBlock> CODEC = simpleCodec(LobsterPotBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final String KEY = "block.reikosfarming.lobster_pot.";
    private static final VoxelShape ALONG_X = Block.box(0.0, 0.0, 2.0, 16.0, 10.0, 14.0);
    private static final VoxelShape ALONG_Z = Block.box(2.0, 0.0, 0.0, 14.0, 10.0, 16.0);

    public LobsterPotBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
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
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    /** It's longer from side to side of its door. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LobsterPotBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, DeepSea.LOBSTER_POT_BLOCK_ENTITY.get(), LobsterPotBlockEntity::serverTick);
    }

    // --- Its buoy

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            float up = state.getValue(WATERLOGGED) ? 1.0F : 1.2F;
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.4F, up);
            tie(level, pos, placer == null ? DyeColor.ORANGE : coloursOf(placer));
        }
    }

    /** Everyone who sets pots has colours of their own, so that nobody hauls anyone else's: {@code who}'s. */
    public static DyeColor coloursOf(LivingEntity who) {
        return DyeColor.byId(Math.floorMod(who.getUUID().hashCode(), DyeColor.values().length));
    }

    /**
     * Ties the pot at {@code pos} to a buoy on top of the water over it, if there's any and the rope reaches. Returns where the buoy is, or
     * null. A pot just under the surface doesn't need one.
     */
    @Nullable
    public static BlockPos tie(Level level, BlockPos pos, DyeColor colour) {
        if (!Shores.isWater(level, pos)) {
            return null;
        }
        BlockPos top = pos;
        while (top.getY() - pos.getY() <= DeepSea.potRope() && Shores.isWater(level, top.above()) && isPassable(level, top.above())) {
            top = top.above();
        }
        if (top.equals(pos) || top.getY() - pos.getY() > DeepSea.potRope() || !level.getBlockState(top.above()).isAir() || !level.getFluidState(top).isSource()) {
            return null;
        }
        if (!level.getBlockState(top).canBeReplaced()) {
            level.destroyBlock(top, true); // the top of some kelp
        }
        level.setBlock(top, DeepSea.LOBSTER_BUOY.get().defaultBlockState().setValue(LobsterBuoyBlock.COLOUR, colour), Block.UPDATE_ALL);
        return top;
    }

    /** Whether a rope goes through {@code pos}. */
    static boolean isPassable(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** The buoy the pot at {@code pos} is tied to, or null. */
    @Nullable
    public static BlockPos buoyOver(BlockGetter level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int up = 1; up <= DeepSea.potRope(); up++) {
            BlockState state = level.getBlockState(at.move(Direction.UP));
            if (state.is(DeepSea.LOBSTER_BUOY.get())) {
                return at.immutable();
            }
            if (!Shores.isWater(level, at) || !isPassable(level, at)) {
                return null;
            }
        }
        return null;
    }

    /** The whole lot comes up to {@code to}: the pot at {@code pos}, what's in it, and its bait. */
    public static void haul(ServerLevel level, BlockPos pos, BlockPos to) {
        if (level.getBlockEntity(pos) instanceof LobsterPotBlockEntity pot) {
            for (ItemStack stack : pot.empty()) {
                Containers.dropItemStack(level, to.getX(), to.getY() + 0.5, to.getZ(), stack);
            }
            Containers.dropItemStack(level, to.getX(), to.getY() + 0.5, to.getZ(), new ItemStack(DeepSea.LOBSTER_POT_ITEM.get()));
            level.removeBlock(pos, false);
            splash(level, to);
            level.playSound(null, to, DeepSea.POT_HAUL.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        }
    }

    private static void splash(ServerLevel level, BlockPos at) {
        level.sendParticles(ParticleTypes.SPLASH, at.getX() + 0.5, at.getY() + 0.95, at.getZ() + 0.5, 20, 0.3, 0.05, 0.3, 0.1);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof LobsterPotBlockEntity pot) {
                for (ItemStack stack : pot.empty()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
                }
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
            BlockPos buoy = level.isClientSide() ? null : buoyOver(level, pos);
            if (buoy != null) {
                level.removeBlock(buoy, false);
            }
            return;
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Bait in, lobsters out: from the pot or from its buoy

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return bait(stack, level, pos, pos, player);
    }

    /** {@code player} baits the pot at {@code pos} with {@code stack}, at {@code from}. */
    static ItemInteractionResult bait(ItemStack stack, Level level, BlockPos pos, BlockPos from, Player player) {
        if (!stack.is(DeepSea.LOBSTER_FOOD) || !(level.getBlockEntity(pos) instanceof LobsterPotBlockEntity pot)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int added = pot.addBait(stack, false);
            if (added == 0) {
                player.displayClientMessage(Component.translatable(KEY + "other_bait", pot.bait().getHoverName()), true);
            } else {
                stack.consume(added, player);
                level.playSound(null, from, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.4F);
                player.displayClientMessage(status(pot), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return take(level, pos, pos, player);
    }

    /** {@code player} takes the catch out of the pot at {@code pos}, or its bait, or looks how it's doing, from {@code from}. */
    static InteractionResult take(Level level, BlockPos pos, BlockPos from, Player player) {
        if (!(level.getBlockEntity(pos) instanceof LobsterPotBlockEntity pot)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            if (player.isSecondaryUseActive() && !pot.bait().isEmpty()) {
                ItemStack bait = pot.takeBait();
                player.displayClientMessage(Component.translatable(KEY + "took_bait", bait.getCount(), bait.getHoverName()), true);
                player.getInventory().placeItemBackInInventory(bait);
                return InteractionResult.SUCCESS;
            }
            List<ItemStack> caught = pot.takeCatch();
            if (caught.isEmpty()) {
                player.displayClientMessage(status(pot), true);
            } else {
                int count = 0;
                for (ItemStack stack : caught) {
                    count += stack.getCount();
                    player.getInventory().placeItemBackInInventory(stack);
                }
                splash(server, from);
                level.playSound(null, from, DeepSea.POT_HAUL.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
                Component left = pot.bait().isEmpty() ? Component.translatable(KEY + "bait_gone") : Component.empty();
                player.displayClientMessage(Component.translatable(KEY + "took", count, left), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How the pot is doing, shown above the hotbar. */
    public static Component status(LobsterPotBlockEntity pot) {
        if (!pot.isUnderWater()) {
            return Component.translatable(KEY + "dry");
        }
        if (!pot.isInSea()) {
            return Component.translatable(KEY + "not_sea");
        }
        if (pot.isFull()) {
            return Component.translatable(KEY + "full", pot.catchCount());
        }
        if (pot.bait().isEmpty()) {
            return Component.translatable(KEY + "no_bait", pot.catchCount());
        }
        long minutes = Math.max(1, Math.round(pot.ticksToNextCatch() / 1200.0));
        return Component.translatable(KEY + "status", pot.depth(), pot.catchCount(), minutes, pot.bait().getCount(), pot.bait().getHoverName());
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof LobsterPotBlockEntity pot && pot.catchCount() > 0 ? Math.max(1, Math.min(15, pot.catchCount() * 15 / DeepSea.potCapacity())) : 0;
    }
}
