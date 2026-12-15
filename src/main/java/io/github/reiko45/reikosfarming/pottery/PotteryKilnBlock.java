package io.github.reiko45.reikosfarming.pottery;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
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
 * A little brick bottle kiln: a firebox at the front with an iron door, the firing chamber above it, and a chimney on top.
 *
 * <ul>
 *   <li>Right-click with greenware (or clay balls, clay, or dyed terracotta) to put it on a shelf: six shelves of four. Sneak to
 *       put in as many as fit.</li>
 *   <li>Right-click with fuel to fill the firebox. While there's anything to fire, the kiln burns, and each shelf fires through
 *       (greenware in half a minute, clay in twenty seconds), all of a shelf at once.</li>
 *   <li>Right-click with an empty hand to take out what's fired, or to see how it's doing. Sneak to take everything out.</li>
 *   <li>Hoppers put things to fire in from above and fuel from the sides, and take what's fired out from below.</li>
 * </ul>
 */
public class PotteryKilnBlock extends BaseEntityBlock {
    public static final MapCodec<PotteryKilnBlock> CODEC = simpleCodec(PotteryKilnBlock::new);
    /** Which way the firebox door faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether a fire burns in the firebox. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 13.0, 15.0),
            Block.box(3.0, 13.0, 3.0, 13.0, 15.0, 13.0),
            Block.box(6.0, 15.0, 6.0, 10.0, 16.0, 10.0));

    public PotteryKilnBlock(Properties properties) {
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
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PotteryKilnBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Pottery.POTTERY_KILN_BLOCK_ENTITY.get(), PotteryKilnBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PotteryKilnBlockEntity kiln)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        boolean ware = kiln.isFireable(stack);
        if (!ware && !kiln.isFuel(stack)) {
            // Anything else does what it normally does.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int taken = ware ? kiln.addWare(stack, player.isSecondaryUseActive()) : kiln.addFuel(stack);
            if (taken == 0) {
                player.displayClientMessage(Component.translatable(ware ? "block.reikosfarming.pottery_kiln.full"
                        : "block.reikosfarming.pottery_kiln.firebox_full"), true);
            } else {
                stack.consume(taken, player);
                level.playSound(null, pos, ware ? SoundEvents.DECORATED_POT_INSERT : SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.7F, 1.0F);
                player.displayClientMessage(status(kiln), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PotteryKilnBlockEntity kiln)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = player.isSecondaryUseActive() ? kiln.takeAll() : kiln.takeFired();
            if (taken.isEmpty()) {
                player.displayClientMessage(status(kiln), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.DECORATED_POT_HIT, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the kiln is doing, shown above the hotbar. */
    static Component status(PotteryKilnBlockEntity kiln) {
        int unfired = kiln.unfiredCount();
        int fired = kiln.firedCount();
        if (unfired > 0 && kiln.isLit()) {
            return Component.translatable("block.reikosfarming.pottery_kiln.firing", unfired, Math.round(kiln.progressFraction() * 100));
        }
        if (unfired > 0) {
            return Component.translatable(kiln.getFuel().isEmpty() ? "block.reikosfarming.pottery_kiln.needs_fuel"
                    : "block.reikosfarming.pottery_kiln.loaded", unfired);
        }
        if (fired > 0) {
            return Component.translatable("block.reikosfarming.pottery_kiln.done", fired);
        }
        return Component.translatable("block.reikosfarming.pottery_kiln.empty");
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PotteryKilnBlockEntity kiln) {
            kiln.contents().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Smoke from the chimney, and a glow at the firebox door

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        if (random.nextInt(2) == 0) {
            level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x + random.nextDouble() * 0.1 - 0.05, pos.getY() + 1.05,
                    z + random.nextDouble() * 0.1 - 0.05, 0.0, 0.04, 0.0);
        }
        Direction facing = state.getValue(FACING);
        if (random.nextInt(3) == 0) {
            double fx = x + facing.getStepX() * 0.45 + (random.nextDouble() - 0.5) * 0.25;
            double fz = z + facing.getStepZ() * 0.45 + (random.nextDouble() - 0.5) * 0.25;
            level.addParticle(ParticleTypes.FLAME, fx, pos.getY() + 0.15, fz, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(25) == 0) {
            level.playLocalSound(x, pos.getY() + 0.5, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 0.9F, false);
        }
    }

    // --- Comparators read how many shelves are fired

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof PotteryKilnBlockEntity kiln)) {
            return 0;
        }
        int fired = 0;
        for (int shelf = 0; shelf < PotteryKilnBlockEntity.SHELVES; shelf++) {
            if (kiln.isFired(shelf)) {
                fired++;
            }
        }
        return fired == 0 ? 0 : Math.max(1, fired * 15 / PotteryKilnBlockEntity.SHELVES);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.pottery_kiln.hint").withStyle(ChatFormatting.GRAY));
    }
}
