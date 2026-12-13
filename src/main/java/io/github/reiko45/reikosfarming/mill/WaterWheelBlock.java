package io.github.reiko45.reikosfarming.mill;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The hub of a water wheel: a wooden wheel three blocks across with eight paddles, turned by running water, on an axle
 * that turns a Grain Mill, an Oil Press, a Cane Press or a Turning Bin, like a Windmill does from above.
 *
 * <ul>
 *   <li>Its axle points away from the player who places it (or into the block it's placed against): put the mill there,
 *       right beside the hub, or lay Mill Shafts on their side in a straight line from the axle to the mill.</li>
 *   <li>The wheel turns upright in a 3x3 square across the axle, which has to be clear of anything solid. Water running
 *       under it, through the three blocks below the hub, turns it; so does a waterfall down one side of it. Still
 *       water doesn't, and nor does a stream running along the axle: the wheel must face across it.</li>
 *   <li>Right-click it with an empty hand to see how the water is.</li>
 * </ul>
 */
public class WaterWheelBlock extends BaseEntityBlock {
    public static final MapCodec<WaterWheelBlock> CODEC = simpleCodec(WaterWheelBlock::new);
    /** Which way its axle points: towards the machine it turns. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape ALONG_Z = Shapes.or(box(6, 6, 0, 10, 10, 16), box(3, 3, 4, 13, 13, 12));
    private static final VoxelShape ALONG_X = Shapes.or(box(0, 6, 6, 16, 10, 10), box(4, 3, 3, 12, 13, 13));

    public WaterWheelBlock(Properties properties) {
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

    /** The axle points into the block it's placed against, or the way the player looks. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction facing = face.getAxis().isHorizontal() ? face.getOpposite() : context.getHorizontalDirection();
        return defaultBlockState().setValue(FACING, facing);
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
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WaterWheelBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? createTickerHelper(type, Milling.WATER_WHEEL_BLOCK_ENTITY.get(), WaterWheelBlockEntity::clientTick)
                : createTickerHelper(type, Milling.WATER_WHEEL_BLOCK_ENTITY.get(), WaterWheelBlockEntity::serverTick);
    }

    /** Tells the player how the water is, and which machine the wheel turns. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WaterWheelBlockEntity wheel)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        player.displayClientMessage(describe(level, pos, wheel), true);
        return InteractionResult.CONSUME;
    }

    /** How the water is at {@code wheel}, and which machine it turns, for telling the player. */
    public static Component describe(Level level, BlockPos pos, WaterWheelBlockEntity wheel) {
        WaterWheelBlockEntity.Flow flow = wheel.measureFlow();
        return switch (flow.status()) {
            case TURNING -> {
                String machine = MillPower.machineKey(MillPower.machineTurnedBy(level, pos, wheel.getFacing()));
                yield Component.translatable("block.reikosfarming.water_wheel.turning" + (machine.isEmpty() ? "" : "_" + machine),
                        WindmillBlock.percent(flow.speed()));
            }
            case BLOCKED -> Component.translatable("block.reikosfarming.water_wheel.blocked");
            case DRY -> Component.translatable("block.reikosfarming.water_wheel.dry");
            case ALONG_AXLE -> Component.translatable("block.reikosfarming.water_wheel.along_axle");
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.water_wheel.hint").withStyle(ChatFormatting.GRAY));
    }
}
