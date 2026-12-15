package io.github.reiko45.reikosfarming.smithy;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Blacksmith's Forge: a brick hearth with a bed of coals in a fire pit on top, a brick hood and chimney over the back of it,
 * and a leather bellows lying on the hearth beside the fire. Right-click to open it: metal goes in the two slots at the top,
 * coal or charcoal in the firebox, and what's forged comes out on the right. Sneak and right-click it with an empty hand to
 * pump the bellows, which makes the fire roar white hot for a while.
 */
public class ForgeBlock extends BaseEntityBlock {
    public static final MapCodec<ForgeBlock> CODEC = simpleCodec(ForgeBlock::new);
    /** Which way the fire pit's opening faces, toward the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the fire is burning: the coals glow, and the forge gives light. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** The hearth, with the hood and chimney at the back (the block's north side faces the player, so the back is south). */
    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES[facing.get2DDataValue()] = Shapes.or(Block.box(0, 0, 0, 16, 11, 16), rotated(facing, 1, 11, 10, 15, 16, 16),
                    rotated(facing, 11.5, 11, 1.5, 14.5, 13, 8.5));
        }
    }

    public ForgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    /** A box given for a forge facing north, turned to face {@code facing}. */
    private static VoxelShape rotated(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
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
        return new ForgeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Smithy.FORGE_BLOCK_ENTITY.get(), ForgeBlockEntity::serverTick);
    }

    /** Right-click opens the forge; sneak and right-click with an empty hand pumps the bellows. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ForgeBlockEntity forge)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            forge.pumpBellows(player);
        } else if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(forge, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ForgeBlockEntity forge) {
            for (int slot = 0; slot < ForgeBlockEntity.SLOTS; slot++) {
                ItemStack stack = forge.getItems().getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Smoke up the chimney, flames off the coals, and the odd spark

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        Direction back = facing.getOpposite();
        double chimneyX = pos.getX() + 0.5 + back.getStepX() * 0.31;
        double chimneyZ = pos.getZ() + 0.5 + back.getStepZ() * 0.31;
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, chimneyX, pos.getY() + 1.55, chimneyZ, 0.0, 0.04, 0.0);
        }
        double fireX = pos.getX() + 0.5 + facing.getStepX() * 0.12;
        double fireZ = pos.getZ() + 0.5 + facing.getStepZ() * 0.12;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, fireX + (random.nextDouble() - 0.5) * 0.4, pos.getY() + 0.72,
                    fireZ + (random.nextDouble() - 0.5) * 0.4, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(8) == 0) {
            level.addParticle(ParticleTypes.LAVA, fireX, pos.getY() + 0.7, fireZ, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(24) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                    0.9F, 0.8F + random.nextFloat() * 0.2F, false);
        }
    }

    // --- Comparators read how far along the work is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ForgeBlockEntity forge)) {
            return 0;
        }
        ItemStack output = forge.getItems().getStackInSlot(ForgeBlockEntity.OUTPUT);
        return output.isEmpty() ? 0 : 1 + output.getCount() * 14 / output.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.blacksmith_forge.hint").withStyle(ChatFormatting.GRAY));
    }
}
