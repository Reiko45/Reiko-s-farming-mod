package io.github.reiko45.reikosfarming.raptor;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.raptor.NestingPlatformBlockEntity.Catch;
import io.github.reiko45.reikosfarming.swallow.SwallowNestBlock;
import io.github.reiko45.reikosfarming.swallow.SwallowNestBlock.Brood;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Nesting Platform: a square of boards on the top of a tall post, for hawks and eagles to nest on (see {@link Raptors}). The
 * birds build it up with sticks into a big nest; right-click it with sticks to help. Empty-handed, take the feathers they've
 * moulted there and any fish an eagle left; with nothing there to take, it tells you who lives on it, or what's wrong with where
 * it stands.
 */
public class NestingPlatformBlock extends BaseEntityBlock {
    public static final MapCodec<NestingPlatformBlock> CODEC = simpleCodec(NestingPlatformBlock::new);
    /** How built up the nest is: 0 bare boards to 3 finished. */
    public static final IntegerProperty NEST = IntegerProperty.create("nest", 0, 3);
    /** What's in the nest. */
    public static final EnumProperty<Brood> BROOD = SwallowNestBlock.BROOD;
    /** How high the boards are, and how much each step of the nest adds, in sixteenths of a block. */
    public static final int BOARDS = 3;
    public static final int NEST_STEP = 2;

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (int nest = 0; nest < SHAPES.length; nest++) {
            SHAPES[nest] = Block.box(0, 0, 0, 16, BOARDS + nest * NEST_STEP, 16);
        }
    }

    public NestingPlatformBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NEST, 0).setValue(BROOD, Brood.NONE));
    }

    /** How high above the bottom of the block a bird sits, in blocks. */
    public static double top(BlockState state) {
        return (BOARDS + (state.hasProperty(NEST) ? state.getValue(NEST) : 0) * NEST_STEP) / 16.0;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NEST, BROOD);
    }

    /** It stands on the top of a post, or anything with a middle to hold it up. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(NEST)];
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
        return new NestingPlatformBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Raptors.NESTING_PLATFORM_BLOCK_ENTITY.get(), NestingPlatformBlockEntity::serverTick);
    }

    /** Sticks build the nest up. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.STICK) || !(level.getBlockEntity(pos) instanceof NestingPlatformBlockEntity nest)
                || nest.sticks() >= NestingPlatformBlockEntity.MAX_STICKS) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            stack.consume(nest.addSticks(1), player);
            level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 0.8F, 0.8F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Empty-handed: what's lying in the nest comes away; with nothing there, who lives here. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof NestingPlatformBlockEntity nest)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (nest.litter().isEmpty()) {
                player.displayClientMessage(status(serverLevel, nest), true);
            } else {
                for (ItemStack stack : nest.takeLitter()) {
                    if (!player.addItem(stack)) {
                        player.drop(stack, false);
                    }
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.2F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * What right-clicking {@code nest} tells you: with no birds, which would come here or what's wrong with the spot; with birds,
     * who they are, how the nest or the brood is doing, and what they've caught.
     */
    public static Component status(ServerLevel level, NestingPlatformBlockEntity nest) {
        String key = "block.reikosfarming.nesting_platform.";
        if (nest.residentCount() == 0) {
            Raptors.Site site = Raptors.siteOf(level, nest.getBlockPos());
            if (site.kind() != null && Raptors.isTaken(level, nest.getBlockPos())) {
                return Component.translatable(key + "too_near");
            }
            return Component.translatable(key + "site." + site.getSerializedName());
        }
        String birds = "raptor.reikosfarming." + nest.kind().getSerializedName() + (nest.residentCount() == 1 ? ".one" : ".pair");
        MutableComponent status = Component.translatable(birds).append(" ").append(switch (nest.brood()) {
            case EGGS -> Component.translatable(key + "eggs", nest.broodSize());
            case CHICKS -> Component.translatable(key + "chicks", nest.broodSize(), nest.chickGrowth());
            case NONE -> nest.sticks() < NestingPlatformBlockEntity.MAX_STICKS
                    ? Component.translatable(key + "building", nest.sticks(), NestingPlatformBlockEntity.MAX_STICKS)
                    : Component.translatable(key + "built");
        });
        return status.append(" ").append(nest.kind() == RaptorEntity.Kind.BALD_EAGLE
                ? Component.translatable(key + "caught_fish", nest.caught(Catch.MOUSE), nest.caught(Catch.MOLE), nest.caught(Catch.FISH))
                : Component.translatable(key + "caught", nest.caught(Catch.MOUSE), nest.caught(Catch.MOLE)));
    }

    /** Broken, it drops its sticks and what's lying in it, and its chicks fledge early; eggs are lost. The birds look for another. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof NestingPlatformBlockEntity nest) {
            nest.fledge(serverLevel);
            if (nest.sticks() > 0) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Items.STICK, nest.sticks()));
            }
            nest.takeLitter().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.nesting_platform.hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("block.reikosfarming.nesting_platform.hint.eagles").withStyle(ChatFormatting.GRAY));
    }
}
