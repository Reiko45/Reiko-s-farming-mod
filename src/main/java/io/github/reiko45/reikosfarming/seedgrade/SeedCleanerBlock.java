package io.github.reiko45.reikosfarming.seedgrade;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.mill.CrankMachineBlockEntity;
import java.util.List;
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
 * A Seed Cleaner: a fanning mill. A wooden case on legs with a hopper on top, a fan drum at the back turned by a crank on its side,
 * and sloping screens inside that let the seed down through three spouts in front: Select, plain and screenings.
 *
 * <ul>
 *   <li>Right-click with seeds to fill the hopper.</li>
 *   <li>Right-click with an empty hand to turn the crank: a couple of turns sort eight seeds.</li>
 *   <li>Sneak and right-click with an empty hand to take out the sorted seed. Hoppers fill it and empty it too.</li>
 *   <li>A Windmill on Mill Shafts above, a Water Wheel beside or a Mill Sweep turns the crank by itself.</li>
 * </ul>
 */
public class SeedCleanerBlock extends BaseEntityBlock {
    public static final MapCodec<SeedCleanerBlock> CODEC = simpleCodec(SeedCleanerBlock::new);
    /** Which way the spouts face, toward the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether there's seed in the hopper. */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 12, 15), box(3, 12, 3, 13, 16, 13));

    public SeedCleanerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FILLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FILLED);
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
        return new SeedCleanerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, SeedGrading.SEED_CLEANER_BLOCK_ENTITY.get(), CrankMachineBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof SeedCleanerBlockEntity cleaner)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!SeedGrading.canGrade(stack)) {
            if (SeedGrading.isSelect(stack) && !level.isClientSide()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.seed_cleaner.already_select"), true);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int taken = cleaner.addSeed(stack);
            if (taken > 0) {
                stack.consume(taken, player);
                level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.7F, 1.2F);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.seed_cleaner.hopper_full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SeedCleanerBlockEntity cleaner)) {
            return InteractionResult.PASS;
        }
        if (!player.getMainHandItem().isEmpty()) {
            // Holding something else: the cleaner leaves it to do what it does.
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            if (!cleaner.hasSorted()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.seed_cleaner.nothing_to_take"), true);
            } else {
                for (ItemStack taken : cleaner.takeSorted()) {
                    player.getInventory().placeItemBackInInventory(taken);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (cleaner.turningByItself()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.seed_cleaner." + cleaner.getDrive().messageKey(),
                    Math.round(cleaner.getPower() * 100.0F)), true);
            return InteractionResult.CONSUME;
        }
        CrankMachineBlockEntity.Turn turn = cleaner.turnByHand();
        Component message = switch (turn) {
            case EMPTY -> Component.translatable("block.reikosfarming.seed_cleaner.empty");
            case FULL -> Component.translatable("block.reikosfarming.seed_cleaner.full");
            case TURNED -> Component.translatable("block.reikosfarming.seed_cleaner.turned", cleaner.handTurnsDone(), cleaner.handTurns());
            case DONE -> Component.translatable("block.reikosfarming.seed_cleaner.done", cleaner.getSelect().getCount(),
                    cleaner.getPlain().getCount(), cleaner.getScreenings().getCount());
        };
        player.displayClientMessage(message, true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SeedCleanerBlockEntity cleaner) {
            for (ItemStack stack : cleaner.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much sorted seed is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SeedCleanerBlockEntity cleaner) || !cleaner.hasSorted()) {
            return 0;
        }
        int sorted = cleaner.getSelect().getCount() + cleaner.getPlain().getCount() + cleaner.getScreenings().getCount();
        return 1 + Math.min(14, sorted * 14 / 192);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.seed_cleaner.hint").withStyle(ChatFormatting.GRAY));
    }
}
