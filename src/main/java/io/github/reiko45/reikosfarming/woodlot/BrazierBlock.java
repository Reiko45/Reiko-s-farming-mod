package io.github.reiko45.reikosfarming.woodlot;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * A Charcoal Brazier: an iron fire basket on four legs, to burn charcoal under a Smokehouse, Sap Boiler, Brew Kettle or Copper
 * Still (or a Drying Rack) in place of a campfire.
 *
 * <ul>
 *   <li>Right-click with charcoal to fill the basket (16 pieces), and light it with flint and steel or a fire charge.</li>
 *   <li>Charcoal burns hotter than a campfire: whatever it heats works half as fast again (config {@code brazierHeatBonus}).
 *       Each piece burns for two minutes, and the brazier goes out when the last is gone. Hoppers can keep it topped up.</li>
 *   <li>A shovel puts it out, keeping the charcoal; sneak with an empty hand to take the charcoal back.</li>
 * </ul>
 */
public class BrazierBlock extends BaseEntityBlock {
    public static final MapCodec<BrazierBlock> CODEC = simpleCodec(BrazierBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Whether there are coals in the basket. */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(3.0, 7.0, 3.0, 13.0, 12.0, 13.0),
            Block.box(3.0, 0.0, 3.0, 5.0, 7.0, 5.0),
            Block.box(11.0, 0.0, 3.0, 13.0, 7.0, 5.0),
            Block.box(3.0, 0.0, 11.0, 5.0, 7.0, 13.0),
            Block.box(11.0, 0.0, 11.0, 13.0, 7.0, 13.0));

    public BrazierBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(FILLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, FILLED);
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
        return new BrazierBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Woodlot.BRAZIER_BLOCK_ENTITY.get(), BrazierBlockEntity::serverTick);
    }

    // --- Lighting with flint and steel, fire charges or a dispenser; putting it out with a shovel

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility itemAbility, boolean simulate) {
        if (itemAbility == ItemAbilities.FIRESTARTER_LIGHT && context.getItemInHand().canPerformAction(itemAbility)) {
            return !state.getValue(LIT) && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof BrazierBlockEntity brazier
                    && brazier.hasFuel() ? state.setValue(LIT, true).setValue(FILLED, true) : null;
        }
        if (itemAbility == ItemAbilities.SHOVEL_DOUSE && context.getItemInHand().canPerformAction(itemAbility)) {
            return state.getValue(LIT) ? state.setValue(LIT, false) : null;
        }
        return super.getToolModifiedState(state, context, itemAbility, simulate);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof BrazierBlockEntity brazier)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.canPerformAction(ItemAbilities.FIRESTARTER_LIGHT)) {
            if (!state.getValue(LIT) && brazier.hasFuel()) {
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // the flint and steel lights it
            }
            if (!level.isClientSide()) {
                player.displayClientMessage(state.getValue(LIT) ? status(level, brazier)
                        : Component.translatable("block.reikosfarming.charcoal_brazier.no_fuel"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!BrazierBlockEntity.isFuel(stack)) {
            // Anything else does what it normally does: a shovel puts a fire out, a torch is placed beside it.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int taken = brazier.addFuel(stack);
            if (taken == 0) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.charcoal_brazier.full"), true);
            } else {
                stack.consume(taken, player);
                level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
                player.displayClientMessage(status(level, brazier), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BrazierBlockEntity brazier)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack taken = player.isSecondaryUseActive() ? brazier.takeFuel() : ItemStack.EMPTY;
            if (taken.isEmpty()) {
                player.displayClientMessage(status(level, brazier), true);
            } else {
                player.getInventory().placeItemBackInInventory(taken);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the brazier holds and how long it'll burn, shown above the hotbar. */
    static Component status(Level level, BrazierBlockEntity brazier) {
        if (!brazier.hasFuel()) {
            return Component.translatable("block.reikosfarming.charcoal_brazier.empty");
        }
        String timeLeft = StringUtil.formatTickDuration(brazier.timeLeft(), level.tickRateManager().tickrate());
        return Component.translatable(brazier.isLit() ? "block.reikosfarming.charcoal_brazier.burning" : "block.reikosfarming.charcoal_brazier.cold",
                brazier.getFuel().getCount(), timeLeft);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BrazierBlockEntity brazier) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), brazier.getFuel().copy());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Hot coals burn whatever stands on them, like a campfire. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (state.getValue(LIT) && !entity.isSteppingCarefully() && entity instanceof LivingEntity) {
            entity.hurt(level.damageSources().inFire(), 1.0F);
        }
        super.stepOn(level, pos, state, entity);
    }

    // --- Flames, sparks and a little smoke

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.75;
        double z = pos.getZ() + 0.5;
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.FLAME, x + (random.nextDouble() - 0.5) * 0.4, y, z + (random.nextDouble() - 0.5) * 0.4,
                    0.0, 0.01, 0.0);
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5) * 0.3, y + 0.3, z + (random.nextDouble() - 0.5) * 0.3,
                    0.0, 0.03, 0.0);
        }
        if (random.nextInt(12) == 0) {
            level.addParticle(ParticleTypes.LAVA, x, y, z, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(25) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.0F + random.nextFloat() * 0.3F, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.charcoal_brazier.hint").withStyle(ChatFormatting.GRAY));
    }
}
