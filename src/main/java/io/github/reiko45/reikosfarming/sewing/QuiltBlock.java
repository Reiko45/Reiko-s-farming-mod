package io.github.reiko45.reikosfarming.sewing;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A patchwork quilt in two colours: a Checkered, Striped or Star Quilt.
 *
 * <ul>
 *   <li>Placed on the floor, a chest or anything else, it lies folded in a neat pile.</li>
 *   <li>Used on a bed, it's spread over it, hanging down its sides (two halves, {@link Part#HEAD} and {@link Part#FOOT}, in the
 *       spaces over the bed). Sleeping the night under it, you wake up warm (see {@link Quilts}). Breaking the bed brings the quilt
 *       off with it; sneaking and right-clicking the bed with an empty hand folds it up and takes it back.</li>
 *   <li>A Down Pillow at the head of a bed it's spread over lies on top of its head half ({@link #PILLOW}): folding the quilt
 *       up leaves the pillow on the bed, and if the bed goes, the pillow drops too.</li>
 * </ul>
 */
public class QuiltBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<QuiltBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            QuiltPattern.CODEC.fieldOf("pattern").forGetter(QuiltBlock::pattern),
            propertiesCodec()
    ).apply(instance, QuiltBlock::new));
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** Spread over a bed, whether there's a Down Pillow on its head half (the pillow's colours are in its block entity). */
    public static final BooleanProperty PILLOW = BooleanProperty.create("pillow");
    private static final VoxelShape FOLDED_NORTH_SOUTH = box(2, 0, 3, 14, 5, 13);
    private static final VoxelShape FOLDED_EAST_WEST = box(3, 0, 2, 13, 5, 14);

    private final QuiltPattern pattern;

    public QuiltBlock(QuiltPattern pattern, Properties properties) {
        super(properties);
        this.pattern = pattern;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.FOLDED).setValue(PILLOW, false));
    }

    public QuiltPattern pattern() {
        return pattern;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, PILLOW);
    }

    /** How a quilt lies: folded in a pile, or spread over a bed's head or foot. */
    public enum Part implements StringRepresentable {
        FOLDED("folded"),
        HEAD("head"),
        FOOT("foot");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        /** The bed part a spread quilt part lies over. */
        public BedPart bedPart() {
            return this == HEAD ? BedPart.HEAD : BedPart.FOOT;
        }
    }

    /** Whether {@code state} is a quilt spread over a bed. */
    public static boolean isSpread(BlockState state) {
        return state.getBlock() instanceof QuiltBlock && state.getValue(PART) != Part.FOLDED;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(PART) != Part.FOLDED) {
            // Spread over a bed it lies in the bed's space: right-clicking it is right-clicking the bed.
            return Shapes.empty();
        }
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? FOLDED_NORTH_SOUTH : FOLDED_EAST_WEST;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Part part = state.getValue(PART);
        BlockState below = level.getBlockState(pos.below());
        if (part == Part.FOLDED) {
            return !below.isAir();
        }
        return below.getBlock() instanceof BedBlock && below.getValue(BedBlock.PART) == part.bedPart()
                && below.getValue(BedBlock.FACING) == state.getValue(FACING);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        Part part = state.getValue(PART);
        if (part != Part.FOLDED && direction == pairDirection(state)) {
            boolean paired = neighborState.getBlock() == this && neighborState.getValue(PART) == (part == Part.HEAD ? Part.FOOT : Part.HEAD)
                    && neighborState.getValue(FACING) == state.getValue(FACING);
            if (!paired) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** Which way the other half of a spread quilt lies. */
    public static Direction pairDirection(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == Part.FOOT ? facing : facing.getOpposite();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.AIR || state.getValue(PART) != Part.FOLDED;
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
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos,
            net.minecraft.world.entity.player.Player player) {
        return level.getBlockEntity(pos) instanceof FabricBlockEntity fabric ? fabric.asItem() : new ItemStack(this);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FabricBlockEntity(pos, state);
    }

    /** A pillow on the quilt's head half goes with it: it drops when the quilt goes (unless it's taken off another way first). */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && state.getValue(PILLOW) && !level.isClientSide()
                && level.getBlockEntity(pos) instanceof FabricBlockEntity fabric && fabric.getPillow() != null) {
            popResource(level, pos, PillowBlock.item(fabric.getPillow()));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.has(Sewing.DOWN_FILLED.get())) {
            tooltip.add(Component.translatable("block.reikosfarming.quilt.down_filled").withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("block.reikosfarming.quilt.hint").withStyle(ChatFormatting.GRAY));
    }
}
