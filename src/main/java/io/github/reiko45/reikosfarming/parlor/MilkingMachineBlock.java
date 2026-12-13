package io.github.reiko45.reikosfarming.parlor;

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
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A steel bucket milker: a pail with a pulsator on its lid, and a hose with its cluster of teat cups hanging on a hook at
 * the front.
 *
 * <ul>
 *   <li>Right-click with empty buckets or glass bottles to load it. Hoppers can load it too.</li>
 *   <li>Every few seconds it puts its hose on the nearest cow, mooshroom or goat within {@code milkingMachineRadius}
 *       blocks that has milk, and fills a bucket (or up to four bottles).</li>
 *   <li>The milk goes into a chest, hopper, Butter Churn or Cheese Press under the machine, or waits in it: a milk can
 *       stands beside it, and a second when it's full.</li>
 *   <li>Right-click with an empty hand to take the milk (or see how it's going), and sneak to take the empties back.</li>
 * </ul>
 */
public class MilkingMachineBlock extends BaseEntityBlock {
    public static final MapCodec<MilkingMachineBlock> CODEC = simpleCodec(MilkingMachineBlock::new);
    /** The side the hook and its teat cups face: towards the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Milk cans standing beside it: none, one with milk waiting, two when it's full. */
    public static final IntegerProperty MILK = IntegerProperty.create("milk", 0, 2);

    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 13.0, 15.0);

    public MilkingMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MILK, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MILK);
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MilkingMachineBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? createTickerHelper(type, MilkingParlor.MILKING_MACHINE_BLOCK_ENTITY.get(), MilkingMachineBlockEntity::clientTick)
                : createTickerHelper(type, MilkingParlor.MILKING_MACHINE_BLOCK_ENTITY.get(), MilkingMachineBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof MilkingMachineBlockEntity machine)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!stack.is(Items.BUCKET) && !stack.is(Items.GLASS_BOTTLE)) {
            // Holding the milk it gives counts as an empty hand, so the next click takes more.
            return machine.milk().stream().anyMatch(milk -> ItemStack.isSameItemSameComponents(milk, stack))
                    ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int taken = machine.putContainers(stack);
            if (taken > 0) {
                stack.consume(taken, player);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.4F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            player.displayClientMessage(Component.translatable("block.reikosfarming.milking_machine.loaded", machine.buckets(),
                    machine.bottles()), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MilkingMachineBlockEntity machine)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive() && machine.hasContainers()) {
                machine.takeContainers().forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.translatable("block.reikosfarming.milking_machine.took_empties"), true);
            } else if (machine.milkSlotsUsed() > 0) {
                int count = machine.milk().stream().mapToInt(ItemStack::getCount).sum();
                machine.takeMilk().forEach(milk -> player.getInventory().placeItemBackInInventory(milk));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.0F);
                player.displayClientMessage(Component.translatable("block.reikosfarming.milking_machine.took_milk", count), true);
            } else {
                player.displayClientMessage(status((ServerLevel) level, machine), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the machine is doing, shown above the hotbar. */
    static Component status(ServerLevel level, MilkingMachineBlockEntity machine) {
        int ready = machine.milkable(level, machine.reach()).size();
        int radius = Config.MILKING_MACHINE_RADIUS.get();
        if (!machine.hasContainers()) {
            return Component.translatable("block.reikosfarming.milking_machine.no_containers", ready, radius);
        }
        return Component.translatable("block.reikosfarming.milking_machine.status", machine.buckets(), machine.bottles(), ready, radius);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MilkingMachineBlockEntity machine) {
            machine.contents().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much milk is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MilkingMachineBlockEntity machine ? machine.signal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.milking_machine.hint").withStyle(ChatFormatting.GRAY));
    }
}
