package io.github.reiko45.reikosfarming.silk;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Silkworm Tray: a shallow woven bamboo tray where silkworms hatch, eat Mulberry Leaves and spin Silk Cocoons.
 *
 * <ul>
 *   <li>Right-click with Silkworm Eggs to put them on the tray, and with Mulberry Leaves to lay them out (up to 16 of each).
 *       Hoppers do both.</li>
 *   <li>The eggs hatch, the silkworms eat the leaves and grow, then spin their cocoons (see {@link SilkwormTrayBlockEntity}).
 *       Right-click with an empty hand to take the cocoons, or let a hopper underneath take them; the eggs their moths
 *       laid start the next batch. An empty hand on a tray with no cocoons says how the batch is doing.</li>
 *   <li>Sneak and right-click with an empty hand to take the spare eggs (to start another tray), or if there are none,
 *       the leaves.</li>
 * </ul>
 *
 * <p>A comparator reads how far the batch is: 0 empty, 3 eggs, 6 small silkworms, 9 big ones, 12 spinning, 15 cocoons.
 */
public class SilkwormTrayBlock extends BaseEntityBlock {
    public static final MapCodec<SilkwormTrayBlock> CODEC = simpleCodec(SilkwormTrayBlock::new);
    public static final EnumProperty<TrayStage> STAGE = EnumProperty.create("stage", TrayStage.class);
    /** Whether there are leaves laid out on the tray. */
    public static final BooleanProperty LEAVES = BooleanProperty.create("leaves");
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 4, 15);

    public SilkwormTrayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, TrayStage.EMPTY).setValue(LEAVES, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE, LEAVES);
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
        return new SilkwormTrayBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Sericulture.SILKWORM_TRAY_BLOCK_ENTITY.get(), SilkwormTrayBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof SilkwormTrayBlockEntity tray)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        boolean leaves = SilkwormTrayBlockEntity.isFood(stack);
        if (leaves || SilkwormTrayBlockEntity.isEggs(stack)) {
            if (!level.isClientSide()) {
                int taken = tray.add(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, leaves ? SoundEvents.AZALEA_LEAVES_PLACE : SoundEvents.FROGSPAWN_PLACE, SoundSource.BLOCKS,
                            0.7F, 1.2F);
                } else {
                    player.displayClientMessage(Component.translatable(leaves
                            ? "block.reikosfarming.silkworm_tray.full_of_leaves" : "block.reikosfarming.silkworm_tray.full_of_eggs"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With cocoons waiting, any click takes them. Otherwise the item does what it normally does.
        return tray.getCocoons().isEmpty() ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SilkwormTrayBlockEntity tray)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            ItemStack spares = tray.takeSpares();
            if (!spares.isEmpty()) {
                player.getInventory().placeItemBackInInventory(spares);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (!tray.getCocoons().isEmpty()) {
            player.getInventory().placeItemBackInInventory(tray.takeCocoons());
            level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(tray), true);
        return InteractionResult.CONSUME;
    }

    /** How the batch on {@code tray} is doing, for a player who looks. */
    static Component status(SilkwormTrayBlockEntity tray) {
        String key = "block.reikosfarming.silkworm_tray.";
        return switch (tray.getStage()) {
            case EMPTY -> Component.translatable(key + "empty");
            case EGGS -> Component.translatable(key + "eggs");
            case SMALL, LARGE -> tray.getLeaves().isEmpty()
                    ? Component.translatable(key + "hungry", tray.getEaten(), SilkwormTrayBlockEntity.leavesToSpin())
                    : Component.translatable(key + "eating", tray.getEaten(), SilkwormTrayBlockEntity.leavesToSpin());
            case SPINNING -> Component.translatable(key + "spinning");
            case COCOONS -> Component.translatable(key + "cocoons");
        };
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SilkwormTrayBlockEntity tray) {
            for (ItemStack stack : tray.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how far the batch is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(STAGE).ordinal() * 3;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.silkworm_tray.hint").withStyle(ChatFormatting.GRAY));
    }
}
