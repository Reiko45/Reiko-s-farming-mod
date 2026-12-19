package io.github.reiko45.reikosfarming.gamebird;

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
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Release Pen: a little open-topped pen of wire netting on corner posts, with straw on the floor, a feeder trough at the
 * front and a nest box under a board roof at the back, where game bird poults are reared to be let out. See
 * {@link ReleasePenBlockEntity}.
 *
 * <ul>
 *   <li>Right-click with seeds, corn or berries to fill the feeder; with pheasant or partridge eggs to set them in the nest.</li>
 *   <li>Right-click with an empty hand to take the eggs the pen's hens have laid in it, or (with none) to see how it's doing;
 *       sneak to take the eggs back out of the nest.</li>
 *   <li>A hopper above fills the feeder and the nest; one below takes the laid eggs.</li>
 *   <li>Broken, it lets the poults out and drops what's in it.</li>
 * </ul>
 */
public class ReleasePenBlock extends BaseEntityBlock {
    public static final MapCodec<ReleasePenBlock> CODEC = simpleCodec(ReleasePenBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** The pen's posts and netting, as high as its roof board. */
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

    public ReleasePenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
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
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReleasePenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, GameBirds.RELEASE_PEN_BLOCK_ENTITY.get(), ReleasePenBlockEntity::serverTick);
    }

    /** Seeds go in the feeder, and game bird eggs in the nest. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ReleasePenBlockEntity pen)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean seeds = stack.is(GameBirds.FOOD);
        boolean eggs = stack.is(GameBirds.PEN_EGGS);
        if (!seeds && !eggs) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel) {
            ItemStack offered = player.hasInfiniteMaterials() ? stack.copy() : stack;
            int before = offered.getCount();
            ItemStack left = seeds ? pen.addSeeds(offered.copy()) : pen.addEggs(offered.copy());
            int taken = before - left.getCount();
            if (taken <= 0) {
                player.displayClientMessage(Component.translatable(seeds ? "block.reikosfarming.release_pen.feeder_full"
                        : "block.reikosfarming.release_pen.nest_full"), true);
                return ItemInteractionResult.CONSUME;
            }
            if (!player.hasInfiniteMaterials()) {
                stack.shrink(taken);
            }
            level.playSound(null, pos, seeds ? SoundEvents.CROP_PLANTED : SoundEvents.FROGSPAWN_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
            player.displayClientMessage(seeds ? Component.translatable("block.reikosfarming.release_pen.feeder", pen.seedCount())
                    : Component.translatable("block.reikosfarming.release_pen.nest", pen.clutchCount()), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** An empty hand takes the laid eggs (sneaking, the eggs in the nest), or says how the pen is doing. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ReleasePenBlockEntity pen)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(use(serverLevel, pen, player), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What right-clicking {@code pen} with an empty hand does for {@code player}: hands over eggs, or says how it's doing. */
    public static Component use(ServerLevel level, ReleasePenBlockEntity pen, Player player) {
        if (player.isSecondaryUseActive()) {
            ItemStack clutch = pen.takeClutch();
            if (!clutch.isEmpty()) {
                int count = clutch.getCount();
                player.getInventory().placeItemBackInInventory(clutch);
                level.playSound(null, pen.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.4F);
                return Component.translatable("block.reikosfarming.release_pen.nest_back", count);
            }
        }
        List<ItemStack> eggs = pen.takeEggs();
        if (!eggs.isEmpty()) {
            int count = eggs.stream().mapToInt(ItemStack::getCount).sum();
            eggs.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            level.playSound(null, pen.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.4F);
            return Component.translatable("block.reikosfarming.release_pen.eggs", count);
        }
        if (pen.poultCount() == 0 && pen.clutchCount() == 0 && pen.seedCount() == 0) {
            return Component.translatable("block.reikosfarming.release_pen.empty");
        }
        int hatched = Mth.clamp(pen.setTime() * 100 / Math.max(1, GameBirds.hatchTime()), 0, 99);
        return Component.translatable("block.reikosfarming.release_pen.status", pen.poultCount(), GameBirds.penCapacity(), pen.clutchCount(),
                hatched, pen.seedCount());
    }

    /** Broken, it lets the poults out and drops its seeds and eggs. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof ReleasePenBlockEntity pen) {
            pen.releaseAll(serverLevel);
            pen.contents().forEach(stack -> Block.popResource(level, pos, stack));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.release_pen.hint").withStyle(ChatFormatting.GRAY));
    }
}
