package io.github.reiko45.reikosfarming.well;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.block.RainCollectorBlock;
import io.github.reiko45.reikosfarming.item.WateringCanItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A cast-iron Hand Pump, set on top of a well lined with {@link WellPipeBlock Well Pipe}. Right-click it to work the handle:
 * each stroke lifts {@code handPumpStroke} mB of water, as long as the pipes reach the water table. The water pours out of the
 * spout (it faces the way you were looking from when you put it down) into whatever is in front of it that holds water: a Water
 * Trough, a cauldron, a Rain Collector, another mod's tank. Whatever it can't pour out stays in the pump's barrel, for
 * Irrigation Pipes to carry away, or for a bucket, jug, bottle or watering can. With one of those in hand, the strokes fill it
 * instead of the spout. Sneak and right-click with an empty hand to look down the well.
 */
public class HandPumpBlock extends BaseEntityBlock {
    public static final MapCodec<HandPumpBlock> CODEC = simpleCodec(HandPumpBlock::new);
    /** Which way the spout points. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** The handle is down, at the end of a stroke. */
    public static final BooleanProperty PUMPING = BooleanProperty.create("pumping");
    private static final VoxelShape SHAPE = Shapes.or(box(3, 0, 3, 13, 2, 13), box(5, 2, 5, 11, 15, 11));
    /** How long the handle stays down after a stroke, in ticks. */
    public static final int HANDLE_DOWN = 5;
    /** What a glass bottle takes, in mB. */
    public static final int BOTTLE = 250;

    public HandPumpBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PUMPING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PUMPING);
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HandPumpBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Wells.HAND_PUMP_BLOCK_ENTITY.get(), HandPumpBlockEntity::serverTick);
    }

    /** The handle comes back up after a stroke. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(PUMPING)) {
            level.setBlock(pos, state.setValue(PUMPING, false), Block.UPDATE_CLIENTS);
        }
    }

    /** Puts the handle down for a moment: a stroke. */
    public static void pushHandle(Level level, BlockPos pos, BlockState state) {
        if (!state.getValue(PUMPING)) {
            level.setBlock(pos, state.setValue(PUMPING, true), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, state.getBlock(), HANDLE_DOWN);
    }

    // --- Using it

    /** An empty hand works the handle; sneaking, it looks down the well. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HandPumpBlockEntity pump)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive()) {
                player.displayClientMessage(pump.describe(), true);
            } else {
                pump.strokeByHand(player, true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Buckets, jugs, bottles and watering cans are filled from the barrel, a stroke at a time when it's short. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HandPumpBlockEntity pump)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof WateringCanItem) {
            if (!level.isClientSide() && !fillCan(level, pos, player, stack, pump)) {
                pump.strokeByHand(player, false);
                fillCan(level, pos, player, stack, pump);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Items.GLASS_BOTTLE)) {
            if (!level.isClientSide()) {
                if (pump.getWater() < BOTTLE) {
                    pump.strokeByHand(player, false);
                }
                if (pump.getWater() >= BOTTLE) {
                    pump.takeWater(BOTTLE, IFluidHandler.FluidAction.EXECUTE);
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player,
                            PotionContents.createItemStack(Items.POTION, Potions.WATER)));
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                    level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            if (!level.isClientSide()) {
                pump.strokeByHand(player, false);
                FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection());
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Tops up a watering can from the barrel. Returns whether any went in, or the can was already full. */
    private static boolean fillCan(Level level, BlockPos pos, Player player, ItemStack can, HandPumpBlockEntity pump) {
        int missing = WateringCanItem.CAPACITY - WateringCanItem.getWater(can);
        if (missing <= 0) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.rain_collector.can_full"), true);
            return true;
        }
        int pours = Math.min(missing, pump.getWater() / RainCollectorBlock.WATER_PER_POUR);
        if (pours <= 0) {
            return false;
        }
        pump.takeWater(pours * RainCollectorBlock.WATER_PER_POUR, IFluidHandler.FluidAction.EXECUTE);
        WateringCanItem.setWater(can, WateringCanItem.getWater(can) + pours);
        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        return true;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof HandPumpBlockEntity pump
                ? (int) Math.ceil(15.0 * pump.getWater() / HandPumpBlockEntity.CAPACITY) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.hand_pump.hint").withStyle(ChatFormatting.GRAY));
    }
}
