package io.github.reiko45.reikosfarming.songbird;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.songbird.SongbirdEntity.Species;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Bird Feeder: a little wooden tray with a post at each corner holding up a pitched roof, set on a fence post or a block, or
 * hung by a cord from a branch or a beam (see {@link Songbirds}). Right-click it with bird food to fill it (up to a stack of one
 * food), or empty-handed to see what's in it and which birds come; crouch and right-click empty-handed to take the food out.
 * Hoppers can fill it too. The seed heaped in the tray shows how full it is.
 */
public class BirdFeederBlock extends BaseEntityBlock {
    public static final MapCodec<BirdFeederBlock> CODEC = simpleCodec(BirdFeederBlock::new);
    /** Whether it hangs from the block above; else it stands on the one below. */
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    /** Which way its roof ridge runs. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** How full the tray is: 0 empty to 3 full. */
    public static final IntegerProperty FOOD = IntegerProperty.create("food", 0, 3);
    /** How much higher a hanging feeder sits than a standing one, in sixteenths of a block. */
    public static final int HANG_LIFT = 2;

    private static final VoxelShape STANDING = shape(0);
    private static final VoxelShape HUNG = shape(HANG_LIFT);

    public BirdFeederBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HANGING, false).setValue(AXIS, Direction.Axis.X).setValue(FOOD, 0));
    }

    /** The tray with its rim, the four corner posts and the roof, {@code lift} sixteenths up. */
    private static VoxelShape shape(int lift) {
        return Shapes.or(Block.box(2, lift, 2, 14, lift + 2, 14),
                Block.box(2, lift + 2, 2, 3, lift + 9, 3), Block.box(13, lift + 2, 2, 14, lift + 9, 3),
                Block.box(2, lift + 2, 13, 3, lift + 9, 14), Block.box(13, lift + 2, 13, 14, lift + 9, 14),
                Block.box(1, lift + 9, 1, 15, lift + 13, 15));
    }

    /** How high above the bottom of the block a bird stands to eat: on the rim of the tray, in blocks. */
    public static double trayTop(BlockState state) {
        return ((state.hasProperty(HANGING) && state.getValue(HANGING) ? HANG_LIFT : 0) + 2) / 16.0;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING, AXIS, FOOD);
    }

    /** It stands on what's below (a fence post will do) or, put up under something, hangs from it; its roof runs across your view. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction.Axis axis = context.getHorizontalDirection().getClockWise().getAxis();
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis() == Direction.Axis.Y) {
                BlockState state = defaultBlockState().setValue(HANGING, direction == Direction.UP).setValue(AXIS, axis);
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
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
                ? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X)
                : state;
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
        return new BirdFeederBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Songbirds.BIRD_FEEDER_BLOCK_ENTITY.get(), BirdFeederBlockEntity::serverTick);
    }

    /** Bird food goes in; anything else does what it would do anyway. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BirdFeederBlockEntity feeder) || !stack.is(Songbirds.FEEDER_FOOD)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!feeder.accepts(stack) || feeder.food().getCount() >= BirdFeederBlockEntity.CAPACITY) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable(feeder.food().getCount() >= BirdFeederBlockEntity.CAPACITY
                        ? "block.reikosfarming.bird_feeder.full" : "block.reikosfarming.bird_feeder.other_food",
                        feeder.food().getHoverName()), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide()) {
            ItemStack left = feeder.fill(player.getAbilities().instabuild ? stack.copy() : stack);
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, left);
            }
            level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.8F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Empty-handed: what's in it and who comes. Crouching: the food comes out. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BirdFeederBlockEntity feeder)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (player.isShiftKeyDown() && !feeder.food().isEmpty()) {
                ItemStack food = feeder.empty();
                if (!player.addItem(food)) {
                    player.drop(food, false);
                }
                level.playSound(null, pos, SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.BLOCKS, 0.8F, 1.0F);
            } else {
                player.displayClientMessage(status(serverLevel, feeder), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What right-clicking {@code feeder} tells you: how much food is in it, which birds come and how many bugs they've eaten. */
    public static Component status(ServerLevel level, BirdFeederBlockEntity feeder) {
        ItemStack food = feeder.food();
        if (food.isEmpty()) {
            return Component.translatable(feeder.visitorCount() > 0 ? "block.reikosfarming.bird_feeder.empty_birds"
                    : "block.reikosfarming.bird_feeder.empty", birds(feeder));
        }
        if (feeder.visitorCount() == 0 && Songbirds.speciesFor(level, feeder).isEmpty()) {
            return Component.translatable("block.reikosfarming.bird_feeder.no_takers", food.getCount(), food.getHoverName());
        }
        return Component.translatable("block.reikosfarming.bird_feeder.status", food.getCount(), food.getHoverName(), birds(feeder),
                feeder.pestsEaten());
    }

    /** "2 cardinals, 1 blue jay", or "no birds yet". */
    private static Component birds(BirdFeederBlockEntity feeder) {
        Map<Species, Integer> counts = feeder.counts();
        if (counts.isEmpty()) {
            return Component.translatable("block.reikosfarming.bird_feeder.no_birds");
        }
        MutableComponent list = Component.empty();
        boolean first = true;
        for (Map.Entry<Species, Integer> entry : counts.entrySet()) {
            if (!first) {
                list.append(", ");
            }
            first = false;
            list.append(Component.translatable("songbird.reikosfarming." + entry.getKey().getSerializedName()
                    + (entry.getValue() == 1 ? ".one" : ".many"), entry.getValue()));
        }
        return list;
    }

    /** Broken, it drops its food. Its birds find another feeder or, in a day, fly off. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BirdFeederBlockEntity feeder && !feeder.food().isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), feeder.empty());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.bird_feeder.hint").withStyle(ChatFormatting.GRAY));
    }
}
