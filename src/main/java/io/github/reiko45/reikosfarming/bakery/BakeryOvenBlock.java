package io.github.reiko45.reikosfarming.bakery;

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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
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
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * A wood-fired brick oven: a domed brick hearth on a stone plinth, with an arched mouth at the front and a chimney at the
 * back. Right-click to open it: ingredients go in the grid on the left, fuel in the firebox, and whole batches of bread, pies
 * and cakes come out on the shelves on the right. Sneak and right-click with an empty hand to take everything off the shelves
 * at once. Hoppers put ingredients in from above and fuel from the sides, and take the baked goods out from below. Light it
 * with flint and steel (or a fire charge) to heat it up before the first batch goes in: bread baked in a hot oven comes out
 * better.
 */
public class BakeryOvenBlock extends BaseEntityBlock {
    public static final MapCodec<BakeryOvenBlock> CODEC = simpleCodec(BakeryOvenBlock::new);
    /** Which way the mouth faces, toward the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the fire is burning: embers glow in the mouth and smoke rises from the chimney. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 4, 16), box(1, 4, 1, 15, 14, 15), box(10, 14, 10, 14, 16, 14));

    public BakeryOvenBlock(Properties properties) {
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
        return new BakeryOvenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Bakery.BAKERY_OVEN_BLOCK_ENTITY.get(), BakeryOvenBlockEntity::serverTick);
    }

    // --- Lighting it by hand to heat it up: flint and steel, fire charges and dispensers all light blocks through this

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility itemAbility, boolean simulate) {
        if (itemAbility == ItemAbilities.FIRESTARTER_LIGHT && context.getItemInHand().canPerformAction(itemAbility)) {
            if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof BakeryOvenBlockEntity oven) || !oven.canLightByHand()) {
                return null;
            }
            if (!simulate && !context.getLevel().isClientSide()) {
                oven.lightByHand();
                if (context.getPlayer() != null) {
                    context.getPlayer().displayClientMessage(Component.translatable("block.reikosfarming.bakery_oven.preheating"), true);
                }
            }
            return state.setValue(LIT, true);
        }
        return super.getToolModifiedState(state, context, itemAbility, simulate);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.canPerformAction(ItemAbilities.FIRESTARTER_LIGHT) || !(level.getBlockEntity(pos) instanceof BakeryOvenBlockEntity oven)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (oven.canLightByHand()) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // the flint and steel lights it
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.bakery_oven.no_fuel_to_light"), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BakeryOvenBlockEntity oven)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() && player.getMainHandItem().isEmpty()) {
            List<ItemStack> taken = oven.takeBaked();
            if (taken.isEmpty()) {
                player.displayClientMessage(oven.getHeat() > 0 ? oven.describe().copy().append(Component.translatable(
                        "container.reikosfarming.bakery_oven.heat_line", oven.heatName())) : oven.describe(), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(oven, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BakeryOvenBlockEntity oven) {
            for (ItemStack stack : oven.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Smoke from the chimney, flames in the mouth, and the crackle of the fire

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        Direction back = facing.getOpposite();
        Direction right = facing.getCounterClockWise();
        double chimneyX = pos.getX() + 0.5 + back.getStepX() * 0.25 + right.getStepX() * 0.25;
        double chimneyZ = pos.getZ() + 0.5 + back.getStepZ() * 0.25 + right.getStepZ() * 0.25;
        if (random.nextInt(3) == 0) {
            level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, chimneyX, pos.getY() + 1.2, chimneyZ, 0.0, 0.05, 0.0);
        }
        level.addParticle(ParticleTypes.SMOKE, chimneyX, pos.getY() + 1.2, chimneyZ, 0.0, 0.02, 0.0);
        double mouthX = pos.getX() + 0.5 + facing.getStepX() * 0.5;
        double mouthZ = pos.getZ() + 0.5 + facing.getStepZ() * 0.5;
        double across = (random.nextDouble() - 0.5) * 0.4;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, mouthX + right.getStepX() * across, pos.getY() + 0.35, mouthZ + right.getStepZ() * across,
                    0.0, 0.0, 0.0);
        }
        if (random.nextInt(24) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                    0.6F, 0.8F + random.nextFloat() * 0.3F, false);
        }
    }

    // --- Comparators read how full the shelves are

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof BakeryOvenBlockEntity oven)) {
            return 0;
        }
        float fullness = 0.0F;
        boolean any = false;
        for (int slot = BakeryOvenBlockEntity.FIRST_OUTPUT; slot < BakeryOvenBlockEntity.SLOTS; slot++) {
            ItemStack stack = oven.getItems().getStackInSlot(slot);
            if (!stack.isEmpty()) {
                fullness += (float) stack.getCount() / stack.getMaxStackSize();
                any = true;
            }
        }
        return any ? 1 + (int) (fullness / BakeryOvenBlockEntity.OUTPUT_SLOTS * 14.0F) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.bakery_oven.hint").withStyle(ChatFormatting.GRAY));
    }
}
