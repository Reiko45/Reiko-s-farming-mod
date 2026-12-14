package io.github.reiko45.reikosfarming.toast;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Toaster Rack: a little square iron camp toaster, a perforated plate with a wire rack leaning in on each of its four sides,
 * set right on top of a fire.
 *
 * <ul>
 *   <li>Right-click with a loaf of bread (or a sandwich) to lean it on the rack. Four fit, one to a side.</li>
 *   <li>Right-click with an empty hand to take the toast off, or to see how long is left. Sneak to take everything off.</li>
 *   <li>It only toasts over something hot and lit right below it: a campfire, fire, magma, lava, a Charcoal Brazier, or a lit
 *       furnace, smoker, Bakery Oven or Canning Stove. Wisps of steam rise while it works.</li>
 *   <li>Toast left over the fire too long burns.</li>
 *   <li>Hoppers and pipes can lean bread on it and take the toast off.</li>
 * </ul>
 */
public class ToasterRackBlock extends BaseEntityBlock {
    public static final MapCodec<ToasterRackBlock> CODEC = simpleCodec(ToasterRackBlock::new);
    /** Whether something on it is toasting over a fire: steam and crackles. */
    public static final BooleanProperty TOASTING = BooleanProperty.create("toasting");
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2.0, 0.0, 2.0, 14.0, 1.0, 14.0),
            Block.box(3.0, 1.0, 3.0, 13.0, 9.0, 13.0));

    public ToasterRackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TOASTING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TOASTING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ToasterRackBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Toasting.TOASTER_RACK_BLOCK_ENTITY.get(), ToasterRackBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof ToasterRackBlockEntity rack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        boolean toasts = rack.canToast(stack);
        if (!toasts || rack.freeSlot() < 0) {
            // With toast waiting, any click takes it off (see useWithoutItem). Otherwise the item does what it normally does.
            if (rack.toastedCount() > 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (toasts) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.toaster_rack.full"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide() && rack.put(stack)) {
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.5F, 1.5F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ToasterRackBlockEntity rack)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = player.isSecondaryUseActive() ? rack.takeAll() : rack.takeToasted();
            if (taken.isEmpty()) {
                player.displayClientMessage(status(level, pos, rack), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.5F, 1.5F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the rack is doing, shown above the hotbar: empty, waiting for a fire, or how long is left. */
    static Component status(Level level, BlockPos pos, ToasterRackBlockEntity rack) {
        if (rack.toastingCount() == 0) {
            return Component.translatable("block.reikosfarming.toaster_rack.empty");
        }
        if (!ToasterRackBlockEntity.isHeated(level, pos)) {
            return Component.translatable("block.reikosfarming.toaster_rack.no_fire", rack.toastingCount());
        }
        String timeLeft = StringUtil.formatTickDuration(rack.longestTimeLeft(), level.tickRateManager().tickrate());
        return Component.translatable("block.reikosfarming.toaster_rack.status", rack.toastingCount(), timeLeft);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ToasterRackBlockEntity rack) {
            Containers.dropContents(level, pos, rack.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Steam off the bread, and a crackle now and then

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(TOASTING)) {
            return;
        }
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
            level.addParticle(ParticleTypes.WHITE_SMOKE, x, pos.getY() + 0.6, z, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(50) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                    0.3F, 1.2F + random.nextFloat() * 0.2F, false);
        }
    }

    // --- Comparators read how much toast is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ToasterRackBlockEntity rack
                ? rack.toastedCount() * 15 / ToasterRackBlockEntity.SLOTS : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.toaster_rack.hint").withStyle(ChatFormatting.GRAY));
    }
}
