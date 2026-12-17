package io.github.reiko45.reikosfarming.conveying;

import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A length of Conveyor Belt that sends what comes onto it one of three ways: straight on, or off to its left or its right. A
 * {@link BeltSorterBlock Belt Sorter} sends each item the way it's been set to; a {@link BeltSplitterBlock Belt Splitter} shares
 * them out between every way that has something to take them.
 *
 * <ul>
 *   <li>Placed, it runs away from you, like a belt. Things come onto it from behind (a belt or an auger), from above (a hopper, or
 *       dropped on it), and from below; its sides and its front are its ways out.</li>
 *   <li>Each lot runs to the middle, turns there, and leaves straight out through its side: onto a belt there (which curves round
 *       from it, or runs straight on away from it), into a block with an item handler, into a cart parked there, or off the edge
 *       onto the floor.</li>
 *   <li>Sneak and right-click with an empty hand to turn it a quarter round; right-click with an empty hand to take what's on it.</li>
 * </ul>
 */
public abstract class BeltDividerBlock extends BaseEntityBlock {
    /** Which way it runs: its front, the way straight on. */
    public static final DirectionProperty FACING = ConveyorBeltBlock.FACING;
    /** The belt, and a post at each corner: what you bump into. The frame over its ways out is too high to walk into. */
    private static final VoxelShape COLLISION = Shapes.or(box(0, 0, 0, 16, ConveyorBeltBlock.HEIGHT, 16),
            box(0, 0, 0, 2, 13, 2), box(14, 0, 0, 16, 13, 2), box(0, 0, 14, 2, 13, 16), box(14, 0, 14, 16, 13, 16));
    /** How hard it pulls something standing on it along, each tick, as a belt does. */
    private static final double PULL = 0.2;

    protected BeltDividerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    /** Whether one of these, in {@code state}, hands things on to the block on its side {@code toward}: its front or either side. */
    public static boolean handsOnToward(BlockState state, Direction toward) {
        Direction facing = state.getValue(FACING);
        return toward == facing || toward == facing.getClockWise() || toward == facing.getCounterClockWise();
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    /** The belt, its posts, and the bars over its ways out. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.or(COLLISION, frame(state.getValue(FACING)));
    }

    /** The bars over its ways out, for one facing {@code facing}. */
    protected abstract VoxelShape frame(Direction facing);

    /**
     * A box given in sixteenths for a divider facing north (its left being west), turned to face {@code facing}, as the blockstate
     * turns its model.
     */
    protected static VoxelShape turned(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        double[][] corners = {{x1, z1}, {x2, z2}};
        double minX = 16;
        double minZ = 16;
        double maxX = 0;
        double maxZ = 0;
        for (double[] corner : corners) {
            double x = corner[0];
            double z = corner[1];
            double[] turned = switch (facing) {
                case EAST -> new double[] {16 - z, x};
                case SOUTH -> new double[] {16 - x, 16 - z};
                case WEST -> new double[] {z, 16 - x};
                default -> new double[] {x, z};
            };
            minX = Math.min(minX, turned[0]);
            maxX = Math.max(maxX, turned[0]);
            minZ = Math.min(minZ, turned[1]);
            maxZ = Math.max(maxZ, turned[1]);
        }
        return box(minX, y1, minZ, maxX, y2, maxZ);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, blockEntityType(),
                level.isClientSide() ? ConveyorBeltBlockEntity::clientTick : ConveyorBeltBlockEntity::serverTick);
    }

    /** The block entity type of this kind of divider. */
    protected abstract BlockEntityType<? extends ConveyorBeltBlockEntity> blockEntityType();

    /** Whether {@code local} (a point in the block, 0 to 1 across) is on the right-hand half of a divider facing {@code facing}. */
    public static boolean onRightHalf(Direction facing, Vec3 local) {
        Direction right = facing.getClockWise();
        return (local.x - 0.5) * right.getStepX() + (local.z - 0.5) * right.getStepZ() >= 0.0;
    }

    // --- Things standing on it

    /** Carries an animal or player standing on it straight on, as a belt does, unless they're sneaking. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof LivingEntity && !entity.isSteppingCarefully() && Config.CONVEYORS_CARRY_MOBS.get()) {
            Vec3 along = Vec3.atLowerCornerOf(state.getValue(FACING).getNormal());
            Vec3 motion = entity.getDeltaMovement();
            double speed = motion.dot(along);
            if (speed < PULL) {
                entity.setDeltaMovement(motion.add(along.scale(PULL - speed)));
            }
        }
        super.stepOn(level, pos, state, entity);
    }

    // --- Right-clicking

    /**
     * With an empty hand: takes everything off it, or with nothing on it says what it does. Sneaking, turns it a quarter round.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ConveyorBeltBlockEntity belt)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            level.setBlock(pos, state.setValue(FACING, state.getValue(FACING).getClockWise()), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            return InteractionResult.CONSUME;
        }
        List<ItemStack> taken = belt.takeEverything();
        if (taken.isEmpty()) {
            player.displayClientMessage(describe(belt), true);
        } else {
            for (ItemStack stack : taken) {
                player.getInventory().placeItemBackInInventory(stack);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
        return InteractionResult.CONSUME;
    }

    /** What it tells a player who right-clicks it with an empty hand while nothing's on it. */
    protected abstract Component describe(ConveyorBeltBlockEntity belt);

    /** What was on it falls off when it's broken. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ConveyorBeltBlockEntity belt) {
            for (ItemStack stack : belt.takeEverything()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
