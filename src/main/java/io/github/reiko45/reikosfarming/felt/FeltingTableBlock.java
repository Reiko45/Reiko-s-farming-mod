package io.github.reiko45.reikosfarming.felt;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.mill.CrankMachineBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A plank table with a ribbed reed mat on top and a wooden rolling pin, for felting wool and fiber.
 *
 * <ul>
 *   <li>Right-click with wool, Llama Fiber, Yak Fiber, Bison Wool or rabbit fur (anything with a {@link FeltingRecipe}) to lay
 *       it out on the mat; hoppers load it too.</li>
 *   <li>Wet it: a water bucket wets four batches, a water bottle one, and pipes or a pump fill it too.</li>
 *   <li>Roll it with an empty hand until it mats into felt, or let a Windmill above, a Water Wheel beside or a Mill Sweep work
 *       the table by itself, like a fulling mill.</li>
 *   <li>Right-click with an empty hand to take the felt, or let a hopper underneath take it. Sneak to take everything off.</li>
 * </ul>
 */
public class FeltingTableBlock extends BaseEntityBlock {
    public static final MapCodec<FeltingTableBlock> CODEC = simpleCodec(FeltingTableBlock::new);
    /** Which way the felter stands: the rolling pin lies across in front of them. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether there's water on the mat for a batch: the mat shows dark and wet. */
    public static final BooleanProperty WET = BooleanProperty.create("wet");

    private static final String KEY = "block.reikosfarming.felting_table.";
    private static final VoxelShape SHAPE = Shapes.or(
            box(1, 11, 1, 15, 14, 15),
            box(1.5, 0, 1.5, 3.5, 11, 3.5),
            box(12.5, 0, 1.5, 14.5, 11, 3.5),
            box(1.5, 0, 12.5, 3.5, 11, 14.5),
            box(12.5, 0, 12.5, 14.5, 11, 14.5));

    public FeltingTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WET, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WET);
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
        return new FeltingTableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? createTickerHelper(type, Felting.FELTING_TABLE_BLOCK_ENTITY.get(), FeltingTableBlockEntity::clientTick)
                : createTickerHelper(type, Felting.FELTING_TABLE_BLOCK_ENTITY.get(), FeltingTableBlockEntity::serverTick);
    }

    /** Lets the rolling pin's block event through to the block entity. */
    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        super.triggerEvent(state, level, pos, id, param);
        BlockEntity table = level.getBlockEntity(pos);
        return table != null && table.triggerEvent(id, param);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof FeltingTableBlockEntity table)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Items.WATER_BUCKET) || isWaterBottle(stack)) {
            if (!level.isClientSide()) {
                boolean bucket = stack.is(Items.WATER_BUCKET);
                int amount = bucket ? FeltingTableBlockEntity.CAPACITY : FeltingTableBlockEntity.WATER_PER_BATCH;
                if (table.getWater() + amount <= FeltingTableBlockEntity.CAPACITY) {
                    table.addWater(amount);
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player,
                            new ItemStack(bucket ? Items.BUCKET : Items.GLASS_BOTTLE)));
                    level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                    player.displayClientMessage(Component.translatable(KEY + "watered",
                            table.getWater() / FeltingTableBlockEntity.WATER_PER_BATCH), true);
                } else {
                    player.displayClientMessage(Component.translatable(KEY + "water_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (table.canFelt(stack)) {
            if (!level.isClientSide()) {
                int taken = table.addFiber(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable(KEY + "full_of_fiber"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With felt waiting, any click takes it. Otherwise the item does what it normally does.
        return table.getFelt().isEmpty()
                ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static boolean isWaterBottle(ItemStack stack) {
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FeltingTableBlockEntity table)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = table.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (!table.getFelt().isEmpty()) {
            player.getInventory().placeItemBackInInventory(table.takeFelt());
            level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
            return InteractionResult.CONSUME;
        }
        if (table.turningByItself()) {
            player.displayClientMessage(Component.translatable(KEY + table.getDrive().messageKey(),
                    Math.round(table.getPower() * 100.0F)), true);
            return InteractionResult.CONSUME;
        }
        FeltingTableBlockEntity.Problem problem = table.problem();
        CrankMachineBlockEntity.Turn turn = table.turnByHand();
        Component message = switch (turn) {
            case EMPTY, FULL -> problem(problem, table);
            case TURNED -> Component.translatable(KEY + "rolled", table.handTurnsDone(), table.handTurns());
            case DONE -> Component.translatable(KEY + "done", table.getFelt().getCount());
        };
        player.displayClientMessage(message, true);
        return InteractionResult.CONSUME;
    }

    /** What to tell a player who tried to roll the table but couldn't. */
    private static Component problem(FeltingTableBlockEntity.Problem problem, FeltingTableBlockEntity table) {
        return switch (problem) {
            case EMPTY, NONE -> Component.translatable(KEY + "empty");
            case NOT_ENOUGH -> Component.translatable(KEY + "not_enough", table.batchSize());
            case DRY -> Component.translatable(KEY + "dry");
            case FULL -> Component.translatable(KEY + "felt_full");
        };
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FeltingTableBlockEntity table) {
            for (ItemStack stack : table.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much felt is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof FeltingTableBlockEntity table) || table.getFelt().isEmpty()) {
            return 0;
        }
        ItemStack felt = table.getFelt();
        return 1 + felt.getCount() * 14 / felt.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
