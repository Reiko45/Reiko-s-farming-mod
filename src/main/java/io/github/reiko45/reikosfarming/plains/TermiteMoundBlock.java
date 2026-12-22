package io.github.reiko45.reikosfarming.plains;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Termite Mound: a crooked spire of baked red earth, up to {@value #MAX_HEIGHT} blocks high. Its termites build it up again, as long
 * as the bottom of it is left standing on earth ({@code termiteMoundGrowthChance}). Break it up for Termite Soil; Silk Touch takes a
 * piece whole, to start one somewhere else.
 */
public class TermiteMoundBlock extends Block {
    public static final MapCodec<TermiteMoundBlock> CODEC = simpleCodec(TermiteMoundBlock::new);
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** How high its termites build it. */
    public static final int MAX_HEIGHT = 4;
    private static final VoxelShape BASE_SHAPE = box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
    private static final VoxelShape MIDDLE_SHAPE = box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);
    private static final VoxelShape TIP_SHAPE = Shapes.or(box(3.0, 0.0, 3.0, 13.0, 7.0, 13.0), box(5.0, 7.0, 5.0, 11.0, 14.0, 11.0));

    /** Which part of the spire a block is: worked out from what's above and below it. */
    public enum Part implements StringRepresentable {
        TIP("tip"),
        MIDDLE("middle"),
        BASE("base");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public TermiteMoundBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.TIP));
    }

    @Override
    protected MapCodec<TermiteMoundBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case BASE -> BASE_SHAPE;
            case MIDDLE -> MIDDLE_SHAPE;
            case TIP -> TIP_SHAPE;
        };
    }

    /** What part a mound block at {@code pos} is. */
    private BlockState fitted(BlockGetter level, BlockPos pos) {
        Part part = !level.getBlockState(pos.above()).is(this) ? Part.TIP : level.getBlockState(pos.below()).is(this) ? Part.MIDDLE : Part.BASE;
        return defaultBlockState().setValue(PART, part);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return fitted(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(this) || below.isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction.getAxis() != Direction.Axis.Y) {
            return state;
        }
        return canSurvive(state, level, pos) ? fitted(level, pos) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Only the tip has anyone at work on it. */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(PART) == Part.TIP;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < Plains.moundGrowthChance()) {
            build(level, pos);
        }
    }

    /** The termites build the mound with its tip at {@code pos} one block higher, if it isn't done yet. Returns whether they did. */
    public boolean build(ServerLevel level, BlockPos pos) {
        int height = 1;
        while (height < MAX_HEIGHT && level.getBlockState(pos.below(height)).is(this)) {
            height++;
        }
        if (height >= MAX_HEIGHT || !level.getBlockState(pos.below(height)).is(Plains.TERMITE_GROUND) || !level.getBlockState(pos.above()).isAir()) {
            return false;
        }
        return level.setBlock(pos.above(), defaultBlockState(), UPDATE_ALL);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.termite_mound.hint").withStyle(ChatFormatting.GRAY));
    }
}
