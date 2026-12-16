package io.github.reiko45.reikosfarming.denim;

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
 * A Cotton Gin: a wooden cabinet with a hopper on top for the bolls, a row of saws inside that pulls the fiber through iron ribs
 * and leaves the seeds behind, a crank on its side, and a box in front that the clean lint blows into.
 *
 * <ul>
 *   <li>Right-click with raw cotton to fill the hopper.</li>
 *   <li>Right-click with an empty hand to turn the crank: a few turns gin four bolls into four Cotton Lint, and about half of
 *       them give back a cotton seed.</li>
 *   <li>Sneak and right-click with an empty hand to take the lint and seed out. Hoppers fill it and empty it too.</li>
 *   <li>A Windmill on Mill Shafts above, a Water Wheel beside or a Mill Sweep turns the crank by itself.</li>
 * </ul>
 */
public class CottonGinBlock extends BaseEntityBlock {
    public static final MapCodec<CottonGinBlock> CODEC = simpleCodec(CottonGinBlock::new);
    /** Which way the lint box faces, toward the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether there's cotton in the hopper. */
    public static final BooleanProperty COTTON = BooleanProperty.create("cotton");
    /** Whether there's lint in the lint box. */
    public static final BooleanProperty LINT = BooleanProperty.create("lint");
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 11, 15), box(3, 11, 3, 13, 15, 13));

    public CottonGinBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COTTON, false).setValue(LINT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COTTON, LINT);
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
        return new CottonGinBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Denim.COTTON_GIN_BLOCK_ENTITY.get(), CrankMachineBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CottonGinBlockEntity gin)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!CottonGinBlockEntity.isCotton(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int taken = gin.addCotton(stack);
            if (taken > 0) {
                stack.consume(taken, player);
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7F, 1.1F);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.cotton_gin.hopper_full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CottonGinBlockEntity gin)) {
            return InteractionResult.PASS;
        }
        if (!player.getMainHandItem().isEmpty()) {
            // Holding something else: the gin leaves it to do what it does.
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            if (gin.getLint().isEmpty() && gin.getSeeds().isEmpty()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.cotton_gin.nothing_to_take"), true);
            } else {
                for (ItemStack taken : gin.takeOutput()) {
                    if (!taken.isEmpty()) {
                        player.getInventory().placeItemBackInInventory(taken);
                    }
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (gin.turningByItself()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.cotton_gin." + gin.getDrive().messageKey(),
                    Math.round(gin.getPower() * 100.0F)), true);
            return InteractionResult.CONSUME;
        }
        CrankMachineBlockEntity.Turn turn = gin.turnByHand();
        Component message = switch (turn) {
            case EMPTY -> Component.translatable("block.reikosfarming.cotton_gin.empty");
            case FULL -> Component.translatable("block.reikosfarming.cotton_gin.full");
            case TURNED -> Component.translatable("block.reikosfarming.cotton_gin.turned", gin.handTurnsDone(), gin.handTurns());
            case DONE -> Component.translatable("block.reikosfarming.cotton_gin.done", gin.getLint().getCount());
        };
        player.displayClientMessage(message, true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CottonGinBlockEntity gin) {
            for (ItemStack stack : gin.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full the lint box is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CottonGinBlockEntity gin) || gin.getLint().isEmpty()) {
            return 0;
        }
        ItemStack lint = gin.getLint();
        return 1 + lint.getCount() * 14 / lint.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.cotton_gin.hint").withStyle(ChatFormatting.GRAY));
    }
}
