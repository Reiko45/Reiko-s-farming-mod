package io.github.reiko45.reikosfarming.plains;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;

/**
 * A Termite Mound: a crooked spire of baked red earth, up to {@value #MAX_HEIGHT} blocks high. Its termites build it up again, as long
 * as the bottom of it is left standing on earth ({@code termiteMoundGrowthChance}). Break it up for Termite Soil; Silk Touch takes a
 * piece whole, to start one somewhere else.
 *
 * <p>There are up to {@value #FULL} helpings of {@linkplain Rainforest#TERMITES termites} in every block of it: poke a stick down it and
 * draw it out for one. More hatch by and by ({@code termiteRegrowChance}).
 */
public class TermiteMoundBlock extends Block {
    public static final MapCodec<TermiteMoundBlock> CODEC = simpleCodec(TermiteMoundBlock::new);
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** How many helpings of termites there are in it. */
    public static final int FULL = 3;
    public static final IntegerProperty TERMITES = IntegerProperty.create("termites", 0, FULL);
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
        registerDefaultState(stateDefinition.any().setValue(PART, Part.TIP).setValue(TERMITES, 0));
    }

    @Override
    protected MapCodec<TermiteMoundBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, TERMITES);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case BASE -> BASE_SHAPE;
            case MIDDLE -> MIDDLE_SHAPE;
            case TIP -> TIP_SHAPE;
        };
    }

    /** {@code mound} as the part it is at {@code pos}. */
    private BlockState fitted(BlockState mound, BlockGetter level, BlockPos pos) {
        Part part = !level.getBlockState(pos.above()).is(this) ? Part.TIP : level.getBlockState(pos.below()).is(this) ? Part.MIDDLE : Part.BASE;
        return mound.setValue(PART, part);
    }

    /** One that's put down has a few termites in it, to get it going. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return fitted(defaultBlockState().setValue(TERMITES, 1), context.getLevel(), context.getClickedPos());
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
        return canSurvive(state, level, pos) ? fitted(state, level, pos) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    // --- Its termites

    /** How many helpings of termites there are in the mound at {@code pos}: 0 if there's none there. */
    public static int termites(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof TermiteMoundBlock ? state.getValue(TERMITES) : 0;
    }

    /** Takes a helping of termites out of the mound at {@code pos}. Returns whether there was one. */
    public static boolean take(ServerLevel level, BlockPos pos) {
        int termites = termites(level, pos);
        if (termites <= 0) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        level.setBlock(pos, state.setValue(TERMITES, termites - 1), UPDATE_CLIENTS);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.35, 0.25, 0.35, 0.02);
        return true;
    }

    /** A stick poked down it comes out covered in termites. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!stack.is(Tags.Items.RODS_WOODEN) || state.getValue(TERMITES) == 0) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level instanceof ServerLevel server && take(server, pos)) {
            popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(Rainforest.TERMITES.get()));
            level.playSound(null, pos, SoundEvents.ROOTED_DIRT_HIT, SoundSource.BLOCKS, 0.8F, 1.3F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    // --- How it grows

    /** The tip has builders at work on it, and any part with room for more termites has some hatching. */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(PART) == Part.TIP || state.getValue(TERMITES) < FULL;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int termites = state.getValue(TERMITES);
        if (termites < FULL && random.nextDouble() < Rainforest.termiteRegrowChance()) {
            level.setBlock(pos, state.setValue(TERMITES, termites + 1), UPDATE_CLIENTS);
        }
        if (state.getValue(PART) == Part.TIP && random.nextDouble() < Plains.moundGrowthChance()) {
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
