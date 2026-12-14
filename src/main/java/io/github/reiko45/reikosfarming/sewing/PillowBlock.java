package io.github.reiko45.reikosfarming.sewing;

import com.mojang.serialization.MapCodec;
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
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Down Pillow: a plump cushion of cloth stuffed with Goose Down, in the colours of its cloth, with piping round its seams in the
 * trim colour.
 *
 * <ul>
 *   <li>Placed on the floor, a bench or anything else, it's a cushion ({@link Part#FLOOR}).</li>
 *   <li>Used on a bed, it lies at the head of the bed ({@link Part#BED}, in the space over the bed's head half). Sleeping the night
 *       on it, you wake up {@link WellRestedEffect well rested} (see {@link Pillows}). Breaking the bed brings the pillow off with
 *       it; sneaking and right-clicking the bed with an empty hand takes it back. A quilt spread over the bed after it keeps it at
 *       its head (see {@link QuiltBlock#PILLOW}).</li>
 * </ul>
 */
public class PillowBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<PillowBlock> CODEC = simpleCodec(PillowBlock::new);
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    private static final VoxelShape FLOOR_NORTH_SOUTH = box(2, 0, 4, 14, 4.5, 12);
    private static final VoxelShape FLOOR_EAST_WEST = box(4, 0, 2, 12, 4.5, 14);

    public PillowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.FLOOR));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    /** Where a pillow lies: as a cushion on whatever's under it, or at the head of a bed. */
    public enum Part implements StringRepresentable {
        FLOOR("floor"),
        BED("bed");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** Whether {@code state} is a pillow lying at the head of a bed. */
    public static boolean isOnBed(BlockState state) {
        return state.getBlock() instanceof PillowBlock && state.getValue(PART) == Part.BED;
    }

    /** A Down Pillow in {@code colors}. */
    public static ItemStack item(FabricColors colors) {
        ItemStack stack = new ItemStack(Sewing.PILLOW_ITEM.get());
        stack.set(Sewing.FABRIC_COLORS.get(), colors);
        return stack;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(PART) == Part.BED) {
            // At the head of a bed it lies in the bed's space: right-clicking it is right-clicking the bed.
            return Shapes.empty();
        }
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? FLOOR_NORTH_SOUTH : FLOOR_EAST_WEST;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (state.getValue(PART) == Part.FLOOR) {
            return !below.isAir();
        }
        return below.getBlock() instanceof BedBlock && below.getValue(BedBlock.PART) == BedPart.HEAD
                && below.getValue(BedBlock.FACING) == state.getValue(FACING);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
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

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.down_pillow.hint").withStyle(ChatFormatting.GRAY));
    }
}
