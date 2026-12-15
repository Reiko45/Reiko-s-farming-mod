package io.github.reiko45.reikosfarming.growlight;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.mill.MillPower;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * A Grow Light: a flat copper lamp with a panel of pink-violet lights, fixed against the block it was placed on and shining
 * away from it. It lights up when a Windmill or a Water Wheel turns it (see {@link GrowLightNetwork}); a redstone signal
 * switches it off. Right-click it with an empty hand to see what powers its string of lights.
 */
public class GrowLightBlock extends BaseEntityBlock {
    public static final MapCodec<GrowLightBlock> CODEC = simpleCodec(GrowLightBlock::new);
    /** The way it shines. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Whether it's lit. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Whether a redstone signal switches it off. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    /** The pink-violet glow of its lights, for the motes in its beam. */
    private static final DustParticleOptions GLOW = new DustParticleOptions(new Vector3f(0.85F, 0.35F, 0.95F), 0.6F);

    private static final VoxelShape DOWN = box(1, 13, 1, 15, 16, 15);
    private static final VoxelShape UP = box(1, 0, 1, 15, 3, 15);
    private static final VoxelShape NORTH = box(1, 1, 13, 15, 15, 16);
    private static final VoxelShape SOUTH = box(1, 1, 0, 15, 15, 3);
    private static final VoxelShape WEST = box(13, 1, 1, 16, 15, 15);
    private static final VoxelShape EAST = box(0, 1, 1, 3, 15, 15);

    public GrowLightBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(LIT, false).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, POWERED);
    }

    /** Fixed against the face it's placed on, shining away from it: under a ceiling, it shines down. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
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
        return switch (state.getValue(FACING)) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GrowLightBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, GrowLights.GROW_LIGHT_BLOCK_ENTITY.get(), GrowLightBlockEntity::serverTick);
    }

    /** A redstone signal switches it off at once; it comes back on at the string's next look, if there's power. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (level.isClientSide()) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            BlockState now = state.setValue(POWERED, powered);
            if (powered) {
                now = now.setValue(LIT, false);
                GrowLightNetwork.setLit(level, pos, false);
            }
            level.setBlock(pos, now, Block.UPDATE_ALL);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(status(GrowLightNetwork.survey(level, pos), state), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What its string of lights is running on, and how many of them are lit. */
    public static Component status(GrowLightNetwork.Survey survey, BlockState state) {
        String key = "block.reikosfarming.grow_light.";
        if (survey.feeds() == 0) {
            return Component.translatable(key + "no_power", survey.size());
        }
        Component source = Component.translatable(key + (survey.source() == MillPower.Source.WATER_WHEEL
                ? "water" : survey.source() == MillPower.Source.SWEEP ? "sweep" : "wind"));
        Component lit = Component.translatable(key + "lit", survey.lit().size(), survey.size(), source,
                Math.round(survey.power() * 100), survey.capacity());
        if (state.getValue(POWERED)) {
            return Component.translatable(key + "switched_off", lit);
        }
        return lit;
    }

    /** Motes of pink-violet light drift in a lit light's beam. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) || random.nextInt(5) != 0) {
            return;
        }
        Direction facing = state.getValue(FACING);
        double along = 0.6 + random.nextDouble() * 2.0;
        double x = pos.getX() + 0.5 + facing.getStepX() * along + (facing.getAxis() == Direction.Axis.X ? 0 : random.nextDouble() * 2.0 - 1.0);
        double y = pos.getY() + 0.5 + facing.getStepY() * along + (facing.getAxis() == Direction.Axis.Y ? 0 : random.nextDouble() * 2.0 - 1.0);
        double z = pos.getZ() + 0.5 + facing.getStepZ() * along + (facing.getAxis() == Direction.Axis.Z ? 0 : random.nextDouble() * 2.0 - 1.0);
        level.addParticle(GLOW, x, y, z, 0.0, 0.0, 0.0);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.grow_light.hint").withStyle(ChatFormatting.GRAY));
    }
}
