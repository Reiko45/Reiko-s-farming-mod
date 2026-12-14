package io.github.reiko45.reikosfarming.irrigation;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.block.RainCollectorBlock;
import io.github.reiko45.reikosfarming.item.WateringCanItem;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * A Water Tower Tank: an open-topped cedar tank with iron hoops that stores water. Tanks placed against each other (on
 * any side) join into one big tank, a {@link WaterTower}, and draw as one: walls only round the outside, with the water
 * level across the whole thing. Set it up on Water Tower Stands to make a tower.
 *
 * <ul>
 *   <li>Rain falling into its open top fills it, much faster than a Rain Collector, and each block holds 32 buckets.</li>
 *   <li>Pipes, sprinklers, buckets, watering cans and other mods' machines take from it like from any water tank, and
 *       pipes running to Rain Collectors bring their water in (see {@link WaterTowerTankBlockEntity}).</li>
 *   <li>A tower standing high above its sprinklers gives them pressure: they spray further (see
 *       {@link WaterTowers#pressureBonus}).</li>
 *   <li>Right-click with an empty hand to read how much it holds. Comparators read how full the whole tower is. A tank
 *       that's broken keeps its share of the water.</li>
 * </ul>
 */
public class WaterTowerTankBlock extends BaseEntityBlock {
    public static final MapCodec<WaterTowerTankBlock> CODEC = simpleCodec(WaterTowerTankBlock::new);
    public static final int MAX_LEVEL = 8;
    /** How full it looks, in eighths. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX_LEVEL);
    /** True where another tank joins it, so there's no wall on that side. */
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    /** True when there's a tank under it, so it has no floor. */
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    public static final Map<Direction, BooleanProperty> JOINS = Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST,
            Direction.SOUTH, SOUTH, Direction.WEST, WEST, Direction.DOWN, DOWN);

    public WaterTowerTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0).setValue(NORTH, false).setValue(EAST, false)
                .setValue(SOUTH, false).setValue(WEST, false).setValue(DOWN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL, NORTH, EAST, SOUTH, WEST, DOWN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Map.Entry<Direction, BooleanProperty> join : JOINS.entrySet()) {
            state = state.setValue(join.getValue(), isTank(context.getLevel().getBlockState(context.getClickedPos().relative(join.getKey()))));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        BooleanProperty join = JOINS.get(direction);
        return join == null ? state : state.setValue(join, isTank(neighborState));
    }

    private static boolean isTank(BlockState state) {
        return state.getBlock() instanceof WaterTowerTankBlock;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WaterTowerTankBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, WaterTowers.TANK_BLOCK_ENTITY.get(), WaterTowerTankBlockEntity::serverTick);
    }

    /** A new tank joins the tower beside it, and the water finds its level again. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) {
            WaterTower.at(level, pos).settle();
        }
    }

    /** A tank placed from an item brings its water with it: once that's in, the water settles. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            WaterTower.at(level, pos).settle();
        }
    }

    /** With a tank gone (it keeps its own share, on its item), the water left in the tower around it settles. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!level.isClientSide() && !newState.is(this)) {
            for (Direction side : Direction.values()) {
                if (isTank(level.getBlockState(pos.relative(side)))) {
                    WaterTower.at(level, pos.relative(side)).settle();
                }
            }
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof WateringCanItem) {
            if (!level.isClientSide()) {
                fillCan(level, pos, player, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Buckets and other mods' fluid containers.
        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            return FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Tops up a watering can from the tower. Returns how many pours went in. */
    public static int fillCan(Level level, BlockPos pos, @Nullable Player player, ItemStack can) {
        WaterTower tower = WaterTower.at(level, pos);
        int missing = WateringCanItem.CAPACITY - WateringCanItem.getWater(can);
        int pours = (int) Math.min(missing, tower.water() / RainCollectorBlock.WATER_PER_POUR);
        if (pours <= 0) {
            if (player != null) {
                player.displayClientMessage(Component.translatable(missing <= 0
                        ? "block.reikosfarming.rain_collector.can_full" : "block.reikosfarming.water_tower_tank.empty"), true);
            }
            return 0;
        }
        tower.drain(pours * RainCollectorBlock.WATER_PER_POUR, false);
        WateringCanItem.setWater(can, WateringCanItem.getWater(can) + pours);
        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        return pours;
    }

    /** An empty hand shows how much water the whole tower holds. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.displayClientMessage(status(level, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** "Water Tower: 12.5 of 288 buckets (9 tanks), catching rain". */
    public static Component status(Level level, BlockPos pos) {
        WaterTower tower = WaterTower.at(level, pos);
        boolean raining = false;
        for (WaterTowerTankBlockEntity tank : tower.tanks()) {
            if (WaterTowerTankBlockEntity.isCatchingRain(level, tank.getBlockPos())) {
                raining = true;
                break;
            }
        }
        Component line = Component.translatable("block.reikosfarming.water_tower_tank.status", buckets(tower.water()),
                tower.capacity() / 1000, tower.size());
        return raining ? Component.translatable("block.reikosfarming.water_tower_tank.raining", line) : line;
    }

    /** {@code mb} as buckets, to one decimal place, rounded down so a full tank is never shown before it is. */
    public static String buckets(long mb) {
        return String.format(Locale.ROOT, "%.1f", Math.floor(mb / 100.0) / 10.0);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        WaterTower tower = WaterTower.at(level, pos);
        return tower.capacity() <= 0 ? 0 : (int) Math.ceil(15.0 * tower.water() / tower.capacity());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int water = stack.getOrDefault(WaterTowers.TOWER_WATER.get(), 0);
        if (water > 0) {
            tooltip.add(Component.translatable("block.reikosfarming.water_tower_tank.holds", buckets(water)).withStyle(ChatFormatting.BLUE));
        }
        tooltip.add(Component.translatable("block.reikosfarming.water_tower_tank.hint", Config.WATER_TOWER_PRESSURE_HEIGHT.get())
                .withStyle(ChatFormatting.GRAY));
    }

}
