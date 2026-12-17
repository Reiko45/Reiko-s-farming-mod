package io.github.reiko45.reikosfarming.conveying;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.LevelAccessor;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One length of a Grain Auger: a steel tube with a screw (the flighting) turning inside it. A straight line of them pointing the
 * same way is one auger: its first length (the intake, with a funnel for a mouth) scoops from the block behind it, and its last
 * (the spout) hands what comes up the tube to the block in front of it.
 *
 * <ul>
 *   <li>Placed, it points away from the block it's placed against, so it takes from that block: place it against a silo's side,
 *       and then each next length against the end of the last. Sneak while placing to point it the other way.</li>
 *   <li>Sneak and right-click a length with an empty hand to point it out of the face you clicked: that's how an auger turns a
 *       corner, its spout feeding the next auger's tube. Where the next auger has nothing behind it to scoop from, the two join in
 *       an elbow instead of the one poking into the other's funnel.</li>
 *   <li>Right-click with an item to have the auger move only that; right-click with it again to move anything again. With an
 *       empty hand it tells you how it's doing.</li>
 *   <li>A redstone signal at the intake stops it, as it does a hopper.</li>
 * </ul>
 */
public class GrainAugerBlock extends BaseEntityBlock {
    public static final MapCodec<GrainAugerBlock> CODEC = simpleCodec(GrainAugerBlock::new);
    /** Which way items go up the tube: from the intake toward the spout. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Whether this is the auger's first length, with the funnel it scoops through. */
    public static final BooleanProperty INTAKE = BooleanProperty.create("intake");
    /**
     * Whether this length ends in an open spout: it's the auger's last length, and what's in front of it isn't another auger (which
     * its tube runs on into).
     */
    public static final BooleanProperty SPOUT = BooleanProperty.create("spout");
    /**
     * Which side another auger's spout feeds this intake from, when there's nothing behind it to scoop from: then it's drawn as an
     * elbow, the tube coming in from that side and turning, with no funnel. Only how it looks; it still scoops from behind.
     */
    public static final EnumProperty<FedFrom> FED_FROM = EnumProperty.create("fed_from", FedFrom.class);

    private static final Map<Direction, VoxelShape> TUBES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> FUNNELS = new EnumMap<>(Direction.class);
    /** The tube from the middle of the length on to its front, for an elbow. */
    private static final Map<Direction, VoxelShape> HALF_TUBES = new EnumMap<>(Direction.class);
    /** The stub of an elbow, from the side it's fed from in to the middle. */
    private static final Map<Direction, VoxelShape> STUBS = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            TUBES.put(facing, along(facing, 4, 0, 12, 16));
            FUNNELS.put(facing, Shapes.or(along(facing, 1, 0, 15, 2), along(facing, 2, 2, 14, 4), along(facing, 3, 4, 13, 6)));
            HALF_TUBES.put(facing, along(facing, 4, 4, 12, 16));
            STUBS.put(facing, along(facing.getOpposite(), 4, 0, 12, 4));
        }
    }

    public GrainAugerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(INTAKE, true).setValue(SPOUT, true)
                .setValue(FED_FROM, FedFrom.NONE));
    }

    /**
     * A box square across the tube ({@code across1} to {@code across2} sixteenths) from {@code along1} to {@code along2} sixteenths
     * along it, measured from the intake end, for an auger pointing {@code facing}.
     */
    static VoxelShape along(Direction facing, double across1, double along1, double across2, double along2) {
        return switch (facing) {
            case UP -> box(across1, along1, across1, across2, along2, across2);
            case DOWN -> box(across1, 16 - along2, across1, across2, 16 - along1, across2);
            case SOUTH -> box(across1, across1, along1, across2, across2, along2);
            case NORTH -> box(across1, across1, 16 - along2, across2, across2, 16 - along1);
            case EAST -> box(along1, across1, across1, along2, across2, across2);
            case WEST -> box(16 - along2, across1, across1, 16 - along1, across2, across2);
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, INTAKE, SPOUT, FED_FROM);
    }

    // --- Placing and joining up

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        if (context.getPlayer() != null && context.getPlayer().isSecondaryUseActive()) {
            facing = facing.getOpposite();
        }
        return joined(context.getLevel(), context.getClickedPos(), defaultBlockState().setValue(FACING, facing));
    }

    /** {@code state} with its intake, spout and elbow set by the blocks round it. */
    public static BlockState joined(LevelAccessor level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        BlockState behind = level.getBlockState(pos.relative(facing.getOpposite()));
        boolean intake = !continues(behind, facing);
        FedFrom fedFrom = FedFrom.NONE;
        if (intake && behind.isAir()) {
            for (Direction side : Direction.values()) {
                if (side.getAxis() != facing.getAxis() && pointsInto(level.getBlockState(pos.relative(side)), side)) {
                    fedFrom = FedFrom.of(side);
                    break;
                }
            }
        }
        return state.setValue(INTAKE, intake)
                .setValue(SPOUT, !(level.getBlockState(pos.relative(facing)).getBlock() instanceof GrainAugerBlock))
                .setValue(FED_FROM, fedFrom);
    }

    /** Whether {@code state}, on the {@code side} side of a length, is an auger whose spout points into that length. */
    private static boolean pointsInto(BlockState state, Direction side) {
        return state.getBlock() instanceof GrainAugerBlock && state.getValue(FACING) == side.getOpposite();
    }

    /** Whether {@code state} is a length of auger pointing {@code facing}, so the same auger goes on through it. */
    public static boolean continues(BlockState state, Direction facing) {
        return state.getBlock() instanceof GrainAugerBlock && state.getValue(FACING) == facing;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return joined(level, pos, state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        FedFrom fedFrom = state.getValue(FED_FROM);
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)))
                .setValue(FED_FROM, fedFrom == FedFrom.NONE ? fedFrom : FedFrom.of(rotation.rotate(fedFrom.direction())));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        FedFrom fedFrom = state.getValue(FED_FROM);
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(FED_FROM, fedFrom == FedFrom.NONE ? fedFrom : FedFrom.of(mirror.mirror(fedFrom.direction())));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        FedFrom fedFrom = state.getValue(FED_FROM);
        if (fedFrom != FedFrom.NONE) {
            return Shapes.or(HALF_TUBES.get(facing), STUBS.get(fedFrom.direction().getOpposite()));
        }
        return state.getValue(INTAKE) ? Shapes.or(TUBES.get(facing), FUNNELS.get(facing)) : TUBES.get(facing);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GrainAugerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Conveying.GRAIN_AUGER_BLOCK_ENTITY.get(), GrainAugerBlockEntity::serverTick);
    }

    // --- Right-clicking

    /** With an item: the auger moves only that from now on, or anything again if it already moved only that. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || stack.is(Conveying.GRAIN_AUGER_ITEM.get()) || stack.is(Conveying.CONVEYOR_BELT_ITEM.get())) {
            // Another length or a belt is being placed against it.
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        GrainAugerBlockEntity intake = GrainAugerBlockEntity.intakeOf(level, pos);
        if (intake == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            if (intake.toggleFilter(stack)) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.grain_auger.filter_set", stack.getHoverName()), true);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.grain_auger.filter_cleared"), true);
            }
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.2F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** With an empty hand: how the auger is doing; sneaking, it points out of the face clicked. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) {
            Direction face = hit.getDirection();
            if (face == state.getValue(FACING)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                GrainAugerBlockEntity before = GrainAugerBlockEntity.intakeOf(level, pos);
                level.setBlock(pos, joined(level, pos, state.setValue(FACING, face)), Block.UPDATE_ALL);
                if (before != null) {
                    // What was on its way up the old auger carries on up whichever auger its intake is part of now.
                    before.handOverIfNotIntake();
                }
                level.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide()) {
            GrainAugerBlockEntity intake = GrainAugerBlockEntity.intakeOf(level, pos);
            player.displayClientMessage(intake != null ? intake.describe()
                    : Component.translatable("block.reikosfarming.grain_auger.too_long", GrainAugerBlockEntity.MAX_LENGTH), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Whatever was on its way up the tube spills out when the intake is broken. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof GrainAugerBlockEntity auger) {
            for (ItemStack stack : auger.takeEverything()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.grain_auger.hint").withStyle(ChatFormatting.GRAY));
    }
}
