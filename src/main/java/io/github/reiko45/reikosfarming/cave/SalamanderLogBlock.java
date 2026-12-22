package io.github.reiko45.reikosfarming.cave;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Salamander Log: a rotten hollow log, thick with moss, open at both ends. Somewhere damp, salamanders creep into it by and by, up to
 * {@value #ROOM} of them (see {@link CaveAnimals}): cave salamanders under the ground, fire salamanders in the woods.
 */
public class SalamanderLogBlock extends Block {
    public static final MapCodec<SalamanderLogBlock> CODEC = simpleCodec(SalamanderLogBlock::new);
    /** Which way the hollow runs. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** How many salamanders live in one. */
    public static final int ROOM = 3;
    /** How near water has to be, in blocks. */
    public static final int WATER_REACH = 6;
    private static final VoxelShape ALONG_X = Shapes.or(Block.box(0, 0, 1, 16, 1, 15), Block.box(0, 1, 1, 16, 11, 3), Block.box(0, 1, 13, 16, 11, 15), Block.box(0, 11, 1, 16, 13, 15));
    private static final VoxelShape ALONG_Z = Shapes.or(Block.box(1, 0, 0, 15, 1, 16), Block.box(1, 1, 0, 3, 11, 16), Block.box(13, 1, 0, 15, 11, 16), Block.box(1, 11, 0, 15, 13, 16));

    public SalamanderLogBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
                ? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Whether something at {@code at} is in the hollow of the log at {@code pos}. */
    public static boolean isInside(BlockPos pos, Vec3 at) {
        return Math.abs(at.x - pos.getX() - 0.5) < 0.3 && Math.abs(at.z - pos.getZ() - 0.5) < 0.3 && at.y >= pos.getY() - 0.01 && at.y < pos.getY() + 0.7;
    }

    public static List<SalamanderEntity> residents(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(SalamanderEntity.class, new AABB(pos).inflate(SalamanderEntity.RANGE + 20.0),
                salamander -> salamander.isAlive() && pos.equals(salamander.getHome()));
    }

    /** Whether it's damp enough at {@code pos}: there's water near, mud or moss right by it, or it's raining on it. */
    public static boolean isDamp(ServerLevel level, BlockPos pos) {
        return level.isRainingAt(pos.above()) || Shores.nearest(level, pos, WATER_REACH, 3, at -> Shores.isWater(level, at)) != null
                || Shores.nearest(level, pos, 2, 1, at -> level.getBlockState(at).is(CaveAnimals.DAMP_GROUND)) != null;
    }

    /** What it says when it's looked into: how many live in it, or why none do. */
    public static Component status(ServerLevel level, BlockPos pos) {
        int salamanders = residents(level, pos).size();
        return salamanders > 0 ? Component.translatable("block.reikosfarming.salamander_log.lived_in", salamanders)
                : Component.translatable("block.reikosfarming.salamander_log." + (isDamp(level, pos) ? "empty" : "dry"));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(status(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.salamander_log.hint").withStyle(ChatFormatting.GRAY));
    }
}
