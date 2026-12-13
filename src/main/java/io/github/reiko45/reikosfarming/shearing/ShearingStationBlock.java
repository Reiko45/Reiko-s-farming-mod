package io.github.reiko45.reikosfarming.shearing;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A plank wool bin with a post at the back, and a pair of shears hanging on the post's hook.
 *
 * <ul>
 *   <li>Right-click with shears to hang them on the hook. Hoppers can put them in too.</li>
 *   <li>Every two seconds it shears the nearest grown sheep with wool within {@code shearingStationRadius}
 *       blocks, wearing the shears down. Unbreaking makes them last longer.</li>
 *   <li>The wool drops into a chest, hopper, Weaving Loom or Dye Vat under the station, or waits in its bin.</li>
 *   <li>Right-click with an empty hand to take the wool (or see how it's going), and sneak to take the shears back.</li>
 * </ul>
 */
public class ShearingStationBlock extends BaseEntityBlock {
    public static final MapCodec<ShearingStationBlock> CODEC = simpleCodec(ShearingStationBlock::new);
    /** The side the bin's open front faces: towards the player who placed it. The post stands at the back. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether shears hang on the hook. */
    public static final BooleanProperty HAS_SHEARS = BooleanProperty.create("shears");
    /** How full the bin looks: empty, some wool, or full. */
    public static final IntegerProperty WOOL = IntegerProperty.create("wool", 0, 2);

    private static final VoxelShape BIN = Block.box(1.0, 0.0, 1.0, 15.0, 8.0, 15.0);
    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            // The post at the back, opposite the front.
            Direction back = facing.getOpposite();
            double x = 8 + back.getStepX() * 4.5;
            double z = 8 + back.getStepZ() * 4.5;
            SHAPES[facing.get2DDataValue()] = Shapes.or(BIN, Block.box(x - 1.5, 0.0, z - 1.5, x + 1.5, 16.0, z + 1.5));
        }
    }

    public ShearingStationBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HAS_SHEARS, false).setValue(WOOL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HAS_SHEARS, WOOL);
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
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShearingStationBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Shearing.SHEARING_STATION_BLOCK_ENTITY.get(), ShearingStationBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof ShearingStationBlockEntity station)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!Shearing.isShears(stack)) {
            // Holding the wool it gives counts as an empty hand, so the next click takes more.
            return station.wool().stream().anyMatch(wool -> ItemStack.isSameItemSameComponents(wool, stack))
                    ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            if (station.putShears(stack)) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 0.8F, 1.2F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                player.displayClientMessage(Component.translatable("block.reikosfarming.shearing_station.hung",
                        Config.SHEARING_STATION_RADIUS.get()), true);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.shearing_station.has_shears"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ShearingStationBlockEntity station)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive() && station.hasShears()) {
                player.getInventory().placeItemBackInInventory(station.takeShears());
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.translatable("block.reikosfarming.shearing_station.took_shears"), true);
            } else if (station.woolCount() > 0) {
                int count = station.woolCount();
                station.takeWool().forEach(wool -> player.getInventory().placeItemBackInInventory(wool));
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.translatable("block.reikosfarming.shearing_station.took_wool", count), true);
            } else {
                player.displayClientMessage(status((ServerLevel) level, station), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the station is doing, shown above the hotbar. */
    static Component status(ServerLevel level, ShearingStationBlockEntity station) {
        if (!station.hasShears()) {
            return Component.translatable("block.reikosfarming.shearing_station.no_shears");
        }
        ItemStack shears = station.getShears();
        int usesLeft = shears.getMaxDamage() - shears.getDamageValue();
        int ready = station.shearable(level, station.reach()).size();
        return Component.translatable("block.reikosfarming.shearing_station.status", usesLeft, ready,
                Config.SHEARING_STATION_RADIUS.get());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ShearingStationBlockEntity station) {
            station.contents().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full the bin is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ShearingStationBlockEntity station ? station.signal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.shearing_station.hint").withStyle(ChatFormatting.GRAY));
    }
}
