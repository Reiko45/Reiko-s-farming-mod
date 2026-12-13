package io.github.reiko45.reikosfarming.stable;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.care.AnimalCare;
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
import net.minecraft.world.entity.animal.horse.AbstractHorse;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Horse Stall: a spruce manger on legs against a tall back board, with a hay rack above it, a name plate on its front
 * and a hook for a brush. It goes against the back wall of a stall, its manger facing in. The horse that lives at it
 * (see {@link Stables}) eats from the manger and is groomed by the brush.
 *
 * <ul>
 *   <li>Right-click with hay bales, Animal Feed or wheat to fill the manger. Hoppers and pipes can fill it too.</li>
 *   <li>Right-click with a Grooming Brush to hang it on the hook.</li>
 *   <li>Right-click with an empty hand to see how the horse is doing, how fast it is, and what's in the manger.</li>
 *   <li>Sneak and right-click with an empty hand to take the brush down, or with no brush, to move the horse out.</li>
 *   <li>Comparators read how full the manger is.</li>
 * </ul>
 */
public class HorseStallBlock extends BaseEntityBlock {
    public static final MapCodec<HorseStallBlock> CODEC = simpleCodec(HorseStallBlock::new);
    /** Which way the manger's front faces: into the stall. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** How full the manger looks: empty, low, half full, heaped. */
    public static final IntegerProperty HAY = IntegerProperty.create("hay", 0, 3);
    /** Whether a brush hangs on its hook. */
    public static final BooleanProperty BRUSH = BooleanProperty.create("brush");

    /** The back board and the manger, for a stall facing north; turned for the others. */
    private static final double[][] BOXES = {{0.0, 0.0, 14.0, 16.0, 16.0, 16.0}, {1.0, 0.0, 4.0, 15.0, 12.0, 14.0}};
    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] box : BOXES) {
                shape = Shapes.or(shape, turned(box, facing));
            }
            SHAPES[facing.get2DDataValue()] = shape;
        }
    }

    public HorseStallBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HAY, 0).setValue(BRUSH, false));
    }

    /** {@code box}, given for a stall facing north, turned to face {@code facing}, the way its model is turned. */
    private static VoxelShape turned(double[] box, Direction facing) {
        double x1 = box[0];
        double y1 = box[1];
        double z1 = box[2];
        double x2 = box[3];
        double y2 = box[4];
        double z2 = box[5];
        return switch (facing) {
            case SOUTH -> Block.box(16.0 - x2, y1, 16.0 - z2, 16.0 - x1, y2, 16.0 - z1);
            case EAST -> Block.box(16.0 - z2, y1, x1, 16.0 - z1, y2, x2);
            case WEST -> Block.box(z1, y1, 16.0 - x2, z2, y2, 16.0 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    /** How full the manger looks with {@code meals} in it. */
    public static int hayLevel(int meals) {
        if (meals <= 0) {
            return 0;
        }
        return meals <= HorseStallBlockEntity.CAPACITY / 4 ? 1 : meals <= HorseStallBlockEntity.CAPACITY * 2 / 3 ? 2 : 3;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HAY, BRUSH);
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
        return new HorseStallBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Stables.HORSE_STALL_BLOCK_ENTITY.get(), HorseStallBlockEntity::serverTick);
    }

    // --- Right-clicking

    /** Food fills the manger, and a brush goes on the hook. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!(level.getBlockEntity(pos) instanceof HorseStallBlockEntity stall)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(AnimalCare.BRUSHES)) {
            if (!level.isClientSide()) {
                if (stall.hangBrush(stack)) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
                    player.displayClientMessage(Component.translatable("block.reikosfarming.horse_stall.brush_hung"), true);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.horse_stall.brush_already"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (Stables.mealsIn(stack) <= 0) {
            // Anything else does what it normally does, such as placing a fence next to the stall.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int moved = stall.insertFood(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            player.displayClientMessage(Component.translatable(moved > 0 ? "block.reikosfarming.horse_stall.filled"
                    : "block.reikosfarming.horse_stall.manger_full", stall.meals(), HorseStallBlockEntity.CAPACITY), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * An empty hand asks how the horse is doing. Sneaking, it takes the brush down, or with none, moves the horse out.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HorseStallBlockEntity stall)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (player.isSecondaryUseActive()) {
                if (!stall.brush().isEmpty()) {
                    player.getInventory().placeItemBackInInventory(stall.takeBrush());
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
                    player.displayClientMessage(Component.translatable("block.reikosfarming.horse_stall.brush_taken"), true);
                } else if (stall.isTaken()) {
                    String name = stall.horseName();
                    stall.letGo(serverLevel);
                    player.displayClientMessage(Component.translatable("block.reikosfarming.horse_stall.moved_out", name), true);
                }
            } else {
                status(serverLevel, stall).forEach(line -> player.displayClientMessage(line, false));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the stall tells a player who right-clicks it: how its horse is doing and how fast it is, and the manger. */
    public static List<Component> status(ServerLevel level, HorseStallBlockEntity stall) {
        AbstractHorse horse = stall.horse(level);
        Component horseLine;
        if (horse != null) {
            MutableComponent line = AnimalCare.enabled() && AnimalCare.isCaredFor(horse)
                    ? AnimalCare.status(horse).copy() : horse.getDisplayName().copy();
            horseLine = line.append(" ").append(Stables.stats(horse));
        } else if (stall.isTaken()) {
            horseLine = Component.translatable("block.reikosfarming.horse_stall.away", stall.horseName());
        } else {
            horseLine = Component.translatable("block.reikosfarming.horse_stall.empty", Stables.radius());
        }
        Component brush = stall.brush().isEmpty()
                ? Component.translatable("block.reikosfarming.horse_stall.no_brush")
                : Component.translatable("block.reikosfarming.horse_stall.brush",
                        stall.brush().getMaxDamage() - stall.brush().getDamageValue(), stall.brush().getMaxDamage());
        Component manger = Component.translatable("block.reikosfarming.horse_stall.manger", stall.meals(), HorseStallBlockEntity.CAPACITY, brush)
                .withStyle(ChatFormatting.GRAY);
        return List.of(horseLine, manger);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HorseStallBlockEntity stall) {
            stall.drops().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
            if (level instanceof ServerLevel serverLevel) {
                stall.letGo(serverLevel);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full the manger is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof HorseStallBlockEntity stall) || stall.meals() == 0) {
            return 0;
        }
        return 1 + stall.meals() * 14 / HorseStallBlockEntity.CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.horse_stall.hint").withStyle(ChatFormatting.GRAY));
    }
}
