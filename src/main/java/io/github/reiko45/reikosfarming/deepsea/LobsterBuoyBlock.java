package io.github.reiko45.reikosfarming.deepsea;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.shore.Shores;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The buoy a {@link LobsterPotBlock Lobster Pot} hangs from: a float on a stick, in the colours of whoever set it. It bobs on the water with
 * its rope going down into the dark. What you do to it you do to the pot; dye paints it, and breaking it brings up the lot.
 */
public class LobsterBuoyBlock extends BaseEntityBlock implements LiquidBlockContainer {
    public static final MapCodec<LobsterBuoyBlock> CODEC = simpleCodec(LobsterBuoyBlock::new);
    public static final EnumProperty<DyeColor> COLOUR = EnumProperty.create("color", DyeColor.class);
    private static final VoxelShape SHAPE = Block.box(4.0, 6.0, 4.0, 12.0, 26.0, 12.0);

    public LobsterBuoyBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(COLOUR, DyeColor.ORANGE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOUR);
    }

    /** There's always water round it, as with kelp. */
    @Override
    protected FluidState getFluidState(BlockState state) {
        return Fluids.WATER.getSource(false);
    }

    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** It's drawn bobbing, by its block entity's renderer. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LobsterBuoyBlockEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(DeepSea.LOBSTER_POT_ITEM.get());
    }

    // --- The pot on the end of its rope

    /** The pot under the buoy at {@code pos}, or null if something has cut the rope. */
    @Nullable
    public static BlockPos potUnder(BlockGetter level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int down = 1; down <= DeepSea.potRope(); down++) {
            BlockState state = level.getBlockState(at.move(Direction.DOWN));
            if (state.is(DeepSea.LOBSTER_POT.get())) {
                return at.immutable();
            }
            if (!Shores.isWater(level, at) || !LobsterPotBlock.isPassable(level, at)) {
                return null;
            }
        }
        return null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        DyeColor dye = DyeColor.getColor(stack);
        if (dye != null) {
            if (dye == state.getValue(COLOUR)) {
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(COLOUR, dye), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        BlockPos pot = potUnder(level, pos);
        return pot == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : LobsterPotBlock.bait(stack, level, pot, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos pot = potUnder(level, pos);
        if (pot != null) {
            return LobsterPotBlock.take(level, pot, pos, player);
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.lobster_buoy.cut"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** In creative mode the pot just goes. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos pot = level.isClientSide() || !player.isCreative() ? null : potUnder(level, pos);
        if (pot != null) {
            level.removeBlock(pot, false);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            BlockPos pot = potUnder(level, pos);
            if (pot != null) {
                LobsterPotBlock.haul(server, pot, pos);
            }
        }
    }

    /** The little bell on it, when the sea's rough. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(level.isRaining() ? 40 : 300) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, DeepSea.BUOY_BELL.get(), SoundSource.BLOCKS, 0.35F, 0.9F + random.nextFloat() * 0.2F, false);
        }
    }
}
