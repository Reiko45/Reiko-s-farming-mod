package io.github.reiko45.reikosfarming.hummingbird;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.wildbird.FeederBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Nectar Feeder: a glass bottle of sugar water upside down over a red dish with four yellow flowers to drink from, stood on a
 * post or a block or hung from a branch or a beam (see {@link Hummingbirds}). Right-click it with a bottle of Nectar to top it up
 * (the bottle comes back), or empty-handed to see how much is left and who comes to it.
 */
public class NectarFeederBlock extends BaseEntityBlock {
    public static final MapCodec<NectarFeederBlock> CODEC = simpleCodec(NectarFeederBlock::new);
    /** Whether it hangs from the block above; else it stands on the one below. */
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    /** How many bottles of nectar show in it: 0 empty to 4 full. */
    public static final IntegerProperty NECTAR = IntegerProperty.create("nectar", 0, NectarFeederBlockEntity.BOTTLES);
    /** How much higher a hanging feeder sits than a standing one, in sixteenths of a block. */
    public static final int HANG_LIFT = 2;

    private static final VoxelShape STANDING = shape(0);
    private static final VoxelShape HUNG = shape(HANG_LIFT);

    public NectarFeederBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HANGING, false).setValue(NECTAR, 0));
    }

    /** The dish and the bottle over it, {@code lift} sixteenths up. */
    private static VoxelShape shape(int lift) {
        return Shapes.or(Block.box(3, lift, 3, 13, lift + 3, 13), Block.box(5.5, lift + 3, 5.5, 10.5, lift + 12, 10.5));
    }

    /** How high above the bottom of the block the flower-shaped ports are, in blocks. */
    public static double portHeight(BlockState state) {
        return ((state.hasProperty(HANGING) && state.getValue(HANGING) ? HANG_LIFT : 0) + 3) / 16.0;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING, NECTAR);
    }

    /** It stands on what's below (a fence post will do) or, put up under something, hangs from it. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis() == Direction.Axis.Y) {
                BlockState state = defaultBlockState().setValue(HANGING, direction == Direction.UP);
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction toward = state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
        return Block.canSupportCenter(level, pos.relative(toward), toward.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        Direction toward = state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
        return direction == toward && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HUNG : STANDING;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NectarFeederBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Hummingbirds.NECTAR_FEEDER_BLOCK_ENTITY.get(), FeederBlockEntity::serverTick);
    }

    /** A bottle of Nectar goes in, if there's room for all of it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Hummingbirds.NECTAR.get()) || !(level.getBlockEntity(pos) instanceof NectarFeederBlockEntity feeder)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            if (feeder.hasRoomFor(NectarFeederBlockEntity.SIPS_PER_BOTTLE)) {
                feeder.add(NectarFeederBlockEntity.SIPS_PER_BOTTLE);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.nectar_feeder.full", feeder.percentFull()), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Empty-handed: how much is left and who comes. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof NectarFeederBlockEntity feeder)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(status(serverLevel, feeder), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What right-clicking {@code feeder} tells you: how full it is, which birds come and how many blossoms they've set. */
    public static Component status(ServerLevel level, NectarFeederBlockEntity feeder) {
        String key = "block.reikosfarming.nectar_feeder.";
        Component birds = feeder.describeBirds("hummingbird.reikosfarming.");
        if (feeder.isEmpty()) {
            return feeder.visitorCount() > 0 ? Component.translatable(key + "empty_birds", birds) : Component.translatable(key + "empty");
        }
        if (feeder.visitorCount() == 0) {
            return Component.translatable(key + (Hummingbirds.flowersNear(level, feeder.getBlockPos()) ? "no_birds" : "no_flowers"),
                    feeder.percentFull());
        }
        return Component.translatable(key + "status", feeder.percentFull(), birds, feeder.blossoms());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.nectar_feeder.hint").withStyle(ChatFormatting.GRAY));
    }
}
