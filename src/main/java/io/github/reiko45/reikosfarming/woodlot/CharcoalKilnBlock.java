package io.github.reiko45.reikosfarming.woodlot;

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
import net.minecraft.util.StringUtil;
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
 * A steel ring kiln, the kind charcoal burners carry into a coppice woodland: a squat drum with a conical lid, an air port at
 * its foot and two chimneys at the back.
 *
 * <ul>
 *   <li>Right-click with logs or Firewood to stack them in, up to 32 pieces.</li>
 *   <li>Light it with flint and steel or a fire charge (a dispenser can too). It smokes for two minutes while the wood chars,
 *       then goes out by itself.</li>
 *   <li>Right-click with an empty hand to take out the charcoal and Wood Ash, or to see how it's doing. Sneak to take the
 *       wood back out of a cold kiln.</li>
 *   <li>Hoppers and pipes load wood while it's cold and take the charcoal and ash out.</li>
 * </ul>
 */
public class CharcoalKilnBlock extends BaseEntityBlock {
    public static final MapCodec<CharcoalKilnBlock> CODEC = simpleCodec(CharcoalKilnBlock::new);
    /** Which way the air port faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the wood inside is smouldering: the port glows and smoke pours from the chimneys. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 11.0, 15.0),
            Block.box(2.0, 11.0, 2.0, 14.0, 14.0, 14.0));

    public CharcoalKilnBlock(Properties properties) {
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
        return new CharcoalKilnBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Woodlot.CHARCOAL_KILN_BLOCK_ENTITY.get(), CharcoalKilnBlockEntity::serverTick);
    }

    // --- Lighting: flint and steel, fire charges and dispensers all light blocks through this

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility itemAbility, boolean simulate) {
        if (itemAbility == ItemAbilities.FIRESTARTER_LIGHT && context.getItemInHand().canPerformAction(itemAbility)) {
            return context.getLevel().getBlockEntity(context.getClickedPos()) instanceof CharcoalKilnBlockEntity kiln
                    && kiln.readiness() == CharcoalKilnBlockEntity.Ready.READY ? state.setValue(LIT, true) : null;
        }
        return super.getToolModifiedState(state, context, itemAbility, simulate);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CharcoalKilnBlockEntity kiln)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.canPerformAction(ItemAbilities.FIRESTARTER_LIGHT)) {
            CharcoalKilnBlockEntity.Ready ready = kiln.readiness();
            if (ready == CharcoalKilnBlockEntity.Ready.READY) {
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // the flint and steel lights it
            }
            if (!level.isClientSide()) {
                player.displayClientMessage(ready == CharcoalKilnBlockEntity.Ready.BURNING ? status(level, kiln)
                        : Component.translatable("block.reikosfarming.charcoal_kiln.cannot_light." + ready.name().toLowerCase(java.util.Locale.ROOT)), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!kiln.isWood(stack)) {
            // Anything else does what it normally does: a shovel puts a fire out, a torch is placed beside it.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            if (kiln.isLit()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.charcoal_kiln.burning_cannot_load"), true);
            } else {
                int taken = kiln.addWood(stack);
                if (taken == 0) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.charcoal_kiln.full",
                            CharcoalKilnBlockEntity.capacity()), true);
                } else {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
                    player.displayClientMessage(status(level, kiln), true);
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CharcoalKilnBlockEntity kiln)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = kiln.takeOutput();
            if (taken.isEmpty() && player.isSecondaryUseActive()) {
                taken = kiln.takeWood();
            }
            if (taken.isEmpty()) {
                player.displayClientMessage(status(level, kiln), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, 0.9F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the kiln is doing, shown above the hotbar. */
    static Component status(Level level, CharcoalKilnBlockEntity kiln) {
        int wood = kiln.woodCount();
        if (kiln.isLit()) {
            String timeLeft = StringUtil.formatTickDuration(kiln.timeLeft(), level.tickRateManager().tickrate());
            return Component.translatable("block.reikosfarming.charcoal_kiln.burning", wood, timeLeft);
        }
        if (wood == 0) {
            return Component.translatable("block.reikosfarming.charcoal_kiln.empty");
        }
        return Component.translatable("block.reikosfarming.charcoal_kiln.loaded", wood, CharcoalKilnBlockEntity.capacity());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CharcoalKilnBlockEntity kiln) {
            kiln.contents().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Smoke from the chimneys, and a glow at the port

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        Direction back = facing.getOpposite();
        // The chimneys stand at the two back corners, seen from the port.
        for (Direction side : new Direction[] {facing.getClockWise(), facing.getCounterClockWise()}) {
            double x = pos.getX() + 0.5 + back.getStepX() * 0.39 + side.getStepX() * 0.39;
            double z = pos.getZ() + 0.5 + back.getStepZ() * 0.39 + side.getStepZ() * 0.39;
            double y = pos.getY() + 1.2;
            if (random.nextInt(3) == 0) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x + random.nextDouble() * 0.06 - 0.03, y,
                        z + random.nextDouble() * 0.06 - 0.03, 0.0, 0.05, 0.0);
            }
            level.addParticle(ParticleTypes.WHITE_SMOKE, x, y, z, 0.0, 0.03, 0.0);
        }
        // Wisps from under the lid.
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.15 + random.nextDouble() * 0.7, pos.getY() + 0.72,
                    pos.getZ() + 0.15 + random.nextDouble() * 0.7, 0.0, 0.01, 0.0);
        }
        // A flicker at the port.
        if (random.nextInt(4) == 0) {
            double x = pos.getX() + 0.5 + facing.getStepX() * 0.5 + (random.nextDouble() - 0.5) * 0.2;
            double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.5 + (random.nextDouble() - 0.5) * 0.2;
            level.addParticle(ParticleTypes.SMALL_FLAME, x, pos.getY() + 0.1, z, 0.0, 0.005, 0.0);
        }
        if (random.nextInt(30) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                    0.5F, 0.7F + random.nextFloat() * 0.2F, false);
        }
    }

    // --- Comparators read how much charcoal is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CharcoalKilnBlockEntity kiln) || kiln.getCharcoal().isEmpty()) {
            return 0;
        }
        return Math.max(1, kiln.getCharcoal().getCount() * 15 / kiln.getCharcoal().getMaxStackSize());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.charcoal_kiln.hint").withStyle(ChatFormatting.GRAY));
    }
}
