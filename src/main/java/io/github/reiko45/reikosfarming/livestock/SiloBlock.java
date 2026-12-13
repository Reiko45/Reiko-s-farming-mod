package io.github.reiko45.reikosfarming.livestock;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.mice.Mice;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * A block of a silo: a round metal tower that slowly turns spare crops into Animal Feed.
 *
 * <ul>
 *   <li>Stack silo blocks to build it taller. The top block gets a domed roof, the bottom one a
 *       stone footing. Each block adds room, and all of them work at once, so a taller silo makes
 *       feed faster.</li>
 *   <li>Right-click with a crop to put the stack in; right-click again straight away to put in all
 *       of that crop you carry. Hoppers and pipes can fill it from any side.</li>
 *   <li>Right-click with an empty hand to take out a stack of feed. A hopper under it takes the
 *       feed out too, for example to carry it to a Feeding Trough.</li>
 *   <li>Broken, a block keeps its crops and feed, like a shulker box.</li>
 * </ul>
 */
public class SiloBlock extends BaseEntityBlock {
    public static final MapCodec<SiloBlock> CODEC = simpleCodec(SiloBlock::new);
    /** The side with the ladder, which faces the player who placed it. Blocks stacked on a silo line their ladders up. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** No silo above: this block has the roof. */
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    /** No silo below: this block stands on a stone footing. */
    public static final BooleanProperty BOTTOM = BooleanProperty.create("bottom");

    /** Where the walls of the top block end and the roof begins. */
    public static final int ROOF_START = 12;
    /** Height of the stone footing under the bottom block. */
    public static final int FOOTING_HEIGHT = 2;

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (int i = 0; i < SHAPES.length; i++) {
            boolean top = (i & 1) != 0;
            boolean bottom = (i & 2) != 0;
            VoxelShape shape = octagon(0, bottom ? FOOTING_HEIGHT : 0, top ? ROOF_START : 16);
            if (bottom) {
                shape = Shapes.or(shape, Block.box(0.0, 0.0, 0.0, 16.0, FOOTING_HEIGHT, 16.0));
            }
            if (top) {
                shape = Shapes.or(shape, octagon(1, ROOF_START, 14), octagon(3, 14, 15), Block.box(6.0, 15.0, 6.0, 10.0, 16.0, 10.0));
            }
            SHAPES[i] = shape;
        }
    }

    public SiloBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TOP, true).setValue(BOTTOM, true));
    }

    /**
     * An eight-sided outline, {@code inset} pixels in from the block's edges, with corners cut two
     * pixels in, in steps of one. The block model draws the same shape.
     */
    public static VoxelShape octagon(int inset, double fromY, double toY) {
        return Shapes.or(
                Block.box(2 + inset, fromY, inset, 14 - inset, toY, 16 - inset),
                Block.box(inset, fromY, 2 + inset, 16 - inset, toY, 14 - inset),
                Block.box(1 + inset, fromY, 1 + inset, 15 - inset, toY, 15 - inset));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TOP, BOTTOM);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState below = level.getBlockState(pos.below());
        BlockState above = level.getBlockState(pos.above());
        Direction facing = below.is(this) ? below.getValue(FACING)
                : above.is(this) ? above.getValue(FACING)
                : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing).setValue(TOP, !above.is(this)).setValue(BOTTOM, !below.is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.UP) {
            return state.setValue(TOP, !neighbor.is(this));
        }
        if (direction == Direction.DOWN) {
            return state.setValue(BOTTOM, !neighbor.is(this));
        }
        return state;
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
        return SHAPES[(state.getValue(TOP) ? 1 : 0) | (state.getValue(BOTTOM) ? 2 : 0)];
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SiloBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Livestock.SILO_BLOCK_ENTITY.get(), SiloBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!SiloBlockEntity.isSiloCrop(stack) || !(level.getBlockEntity(pos) instanceof SiloBlockEntity silo)) {
            // Anything else does what it normally does, such as placing another silo block on top.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        silo.markInserted(player, stack.getItem());
        if (!level.isClientSide()) {
            SiloColumn column = SiloColumn.at(level, pos);
            int moved = column.insert(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                playSound(level, pos, SoundEvents.COMPOSTER_FILL);
            }
            showStatus(player, column, moved == 0);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SiloBlockEntity silo)) {
            return InteractionResult.PASS;
        }
        // Second click straight after putting crops in: put in all of that crop you carry.
        // Holding right-click keeps doing this, so it never takes feed out by mistake.
        Item again = silo.doubleClickItem(player);
        if (again != null) {
            silo.markInserted(player, again);
            if (!level.isClientSide()) {
                if (silo.insertAllFrom(player, again) > 0) {
                    playSound(level, pos, SoundEvents.COMPOSTER_FILL);
                }
                showStatus(player, SiloColumn.at(level, pos), false, Mice.statusNote(level, pos));
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide()) {
            SiloColumn column = SiloColumn.at(level, pos);
            ItemStack feed = column.extractFeed(Integer.MAX_VALUE, false);
            if (!feed.isEmpty()) {
                player.getInventory().placeItemBackInInventory(feed);
                playSound(level, pos, SoundEvents.ITEM_PICKUP);
            }
            showStatus(player, column, false, Mice.statusNote(level, pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Shows "Silo, 3 blocks: 120 / 768 crops, 40 Animal Feed ready" above the hotbar. */
    private static void showStatus(Player player, SiloColumn column, boolean full) {
        showStatus(player, column, full, null);
    }

    /** The silo's status, and after it {@code note} (mice at the silo, or the cat that keeps them off), if there is one. */
    private static void showStatus(Player player, SiloColumn column, boolean full, @Nullable Component note) {
        MutableComponent message;
        if (column.crops() == 0 && column.feed() == 0) {
            message = Component.translatable("block.reikosfarming.silo.empty");
        } else {
            message = Component.translatable(full ? "block.reikosfarming.silo.full" : "block.reikosfarming.silo.status",
                    column.height(), column.crops(), column.capacity(), column.feed());
        }
        if (note != null) {
            message.append(" ").append(note);
        }
        player.displayClientMessage(message, true);
    }

    private static void playSound(Level level, BlockPos pos, SoundEvent sound) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8F, 0.8F + level.getRandom().nextFloat() * 0.4F);
    }

    // --- Comparators read how much feed the whole silo has ready

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return SiloColumn.at(level, pos).comparatorOutput();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SiloContents kept = stack.get(Livestock.SILO_CONTENTS.get());
        if (kept != null && !kept.isEmpty()) {
            tooltip.add(Component.translatable("block.reikosfarming.silo.holds", kept.crops(), kept.feed())
                    .withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("block.reikosfarming.silo.hint").withStyle(ChatFormatting.GRAY));
    }
}
