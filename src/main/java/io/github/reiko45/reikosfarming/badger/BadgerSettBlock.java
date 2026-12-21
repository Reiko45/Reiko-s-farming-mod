package io.github.reiko45.reikosfarming.badger;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A badger sett: a dark hole dug into the ground, its mouth facing out ({@link #FACING}), with a heap of fresh earth thrown out
 * in front of it that grows as the clan digs ({@link #SPOIL}: none, a little, a big heap). See {@link Badgers}.
 *
 * <p>Right-click it with a shovel or a brush to sift the spoil heap for what the badgers dug up, or with an empty hand to see
 * who's home. It needs ground under it; broken, it lets its badgers out, and leaves only dirt.
 */
public class BadgerSettBlock extends BaseEntityBlock {
    public static final MapCodec<BadgerSettBlock> CODEC = simpleCodec(BadgerSettBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** How big the spoil heap in front is: 0 none, 1 a little, 2 a big heap. */
    public static final IntegerProperty SPOIL = IntegerProperty.create("spoil", 0, 2);
    /** A low mound of earth over the hole, that animals and people can walk up onto. */
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 6.0, 16.0);

    public BadgerSettBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SPOIL, 0));
    }

    /** Which heap size {@code spoil} heaps' worth of earth shows as. */
    public static int heapSize(int spoil) {
        return spoil <= 0 ? 0 : spoil < 4 ? 1 : 2;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SPOIL);
    }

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

    /** It's dug into the ground: it needs solid ground under it. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BadgerSettBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Badgers.SETT_BLOCK_ENTITY.get(), BadgerSettBlockEntity::serverTick);
    }

    /** A shovel or brush sifts the spoil heap: one heap's worth at a time, for whatever turns up in it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Badgers.SIFTERS) || !(level.getBlockEntity(pos) instanceof BadgerSettBlockEntity sett)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (level instanceof ServerLevel server) {
            if (sett.spoil() <= 0) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.badger_sett.no_spoil"), true);
                return ItemInteractionResult.sidedSuccess(false);
            }
            List<ItemStack> finds = sift(server, sett, player);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            player.displayClientMessage(finds.isEmpty() ? Component.translatable("block.reikosfarming.badger_sett.nothing_found")
                    : Component.translatable("block.reikosfarming.badger_sett.found", finds.getFirst().getHoverName()), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Sifts one heap's worth of spoil: earth flies, and whatever turns up drops on the heap in front of the hole. Returns what
     * turned up.
     */
    public static List<ItemStack> sift(ServerLevel level, BadgerSettBlockEntity sett, @Nullable Player player) {
        BlockPos pos = sett.getBlockPos();
        Direction facing = sett.getBlockState().getValue(FACING);
        Vec3 heap = Vec3.atBottomCenterOf(pos).add(facing.getStepX() * 0.6, 0.4, facing.getStepZ() * 0.6);
        List<ItemStack> finds = sett.sift(level, player);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), heap.x, heap.y, heap.z,
                10, 0.25, 0.1, 0.25, 0.0);
        level.playSound(null, pos, SoundEvents.BRUSH_GRAVEL, SoundSource.BLOCKS, 1.0F, 0.9F);
        for (ItemStack find : finds) {
            Block.popResource(level, BlockPos.containing(heap), find);
        }
        return finds;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BadgerSettBlockEntity sett)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            player.displayClientMessage(status(sett), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the sett tells you: how many of the clan are home asleep or out, how big the spoil heap is, the bugs they've eaten. */
    public static Component status(BadgerSettBlockEntity sett) {
        int spoil = sett.spoil();
        int max = BadgerSettBlockEntity.MAX_SPOIL;
        if (sett.clanSize() == 0 && !sett.isOccupied()) {
            return Component.translatable("block.reikosfarming.badger_sett.empty", spoil, max);
        }
        if (sett.isOccupied()) {
            return Component.translatable("block.reikosfarming.badger_sett.asleep", sett.insideCount(), sett.clanSize(), spoil, max,
                    sett.bugsEaten());
        }
        return Component.translatable("block.reikosfarming.badger_sett.out", sett.clanSize(), spoil, max, sett.bugsEaten());
    }

    /** Broken, it lets its badgers out, to find another sett or dig one. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof BadgerSettBlockEntity sett) {
            for (BadgerEntity badger : sett.release(serverLevel)) {
                badger.setHome(null);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.badger_sett.hint").withStyle(ChatFormatting.GRAY));
    }
}
