package io.github.reiko45.reikosfarming.frog;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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
 * A Pond Lamp: a lantern hung from a post on the bank, out over a frog pond. It lights by itself at dusk and draws moths and
 * midges in from all round, and the frogs and tadpoles under it feed on them: tadpoles grow, and frogs that have fed come into
 * breeding condition, until the pond holds {@code pondLampMaxFrogs} (see {@link PondLampBlockEntity}). It goes out at dawn.
 * The lantern hangs on the side it faces.
 */
public class PondLampBlock extends BaseEntityBlock {
    public static final MapCodec<PondLampBlock> CODEC = simpleCodec(PondLampBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final String KEY = "block.reikosfarming.pond_lamp.";
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        // Facing north: the post at the back (south), the arm over the top, and the lantern hanging out in front of it.
        double[][] boxes = {{7, 0, 12, 9, 16, 14}, {7.5, 14, 6, 8.5, 15, 12}, {5, 4, 5, 11, 13, 11}};
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] box : boxes) {
                shape = Shapes.or(shape, rotated(box, facing));
            }
            SHAPES.put(facing, shape);
        }
    }

    /** A box laid out facing north, turned to face {@code facing}. */
    private static VoxelShape rotated(double[] box, Direction facing) {
        double x1 = box[0];
        double z1 = box[2];
        double x2 = box[3];
        double z2 = box[5];
        return switch (facing) {
            case EAST -> Block.box(16 - z2, box[1], x1, 16 - z1, box[4], x2);
            case SOUTH -> Block.box(16 - x2, box[1], 16 - z2, 16 - x1, box[4], 16 - z1);
            case WEST -> Block.box(z1, box[1], 16 - x2, z2, box[4], 16 - x1);
            default -> Block.box(x1, box[1], z1, x2, box[4], z2);
        };
    }

    public PondLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection())
                .setValue(LIT, PondLampBlockEntity.isNight(context.getLevel()));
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
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PondLampBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, FrogPonds.POND_LAMP_BLOCK_ENTITY.get(), PondLampBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof PondLampBlockEntity lamp) {
            player.displayClientMessage(lamp.status(server), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Moths and midges dancing round the lantern while it's lit. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) || random.nextInt(3) != 0) {
            return;
        }
        // Round the lantern, which hangs in the middle of the block.
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.2;
        double y = pos.getY() + 0.5 + (random.nextDouble() - 0.3) * 0.9;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.2;
        level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, (random.nextDouble() - 0.5) * 0.04, 0.02, (random.nextDouble() - 0.5) * 0.04);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
