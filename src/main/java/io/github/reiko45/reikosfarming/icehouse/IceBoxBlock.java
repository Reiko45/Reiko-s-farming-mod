package io.github.reiko45.reikosfarming.icehouse;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An open crate of thick boards lined with straw, where blocks of ice are packed away to keep.
 *
 * <ul>
 *   <li>Right-click with ice, packed ice or blue ice to pack it in (as much of the stack as fits).</li>
 *   <li>Right-click with a drink to stand it in the ice. While there's ice, it chills in half a minute.</li>
 *   <li>Right-click with an empty hand (or one holding a chilled drink) to take the chilled drinks out, or, with none, to
 *       see how much ice there is and how long it will last. Sneak to take every drink out, chilled or not.</li>
 *   <li>Where it snows the ice never melts. Elsewhere it slowly does; in a root cellar (an ice house) it lasts four times as
 *       long, and hay, wool, snow or ice packed against its sides keep it longer still.</li>
 *   <li>Hoppers put ice and drinks in, and take chilled drinks out. A comparator reads how full of ice it is.</li>
 * </ul>
 */
public class IceBoxBlock extends BaseEntityBlock {
    public static final MapCodec<IceBoxBlock> CODEC = simpleCodec(IceBoxBlock::new);
    /** How full of ice the box looks, 0 to 4. */
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);
    private static final String KEY = "block.reikosfarming.ice_box.";
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 14.0, 15.0);

    public IceBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL);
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
        return new IceBoxBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, IceHouse.ICE_BOX_BLOCK_ENTITY.get(), IceBoxBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // Holding a chilled drink counts as an empty hand: chilled drinks taken out land in the hand that took them.
        if (stack.isEmpty() || ChilledDrinks.isChilled(stack) || !(level.getBlockEntity(pos) instanceof IceBoxBlockEntity box)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (IceHouse.iceValue(stack) > 0) {
            if (!level.isClientSide()) {
                int added = box.addIce(stack, false);
                if (added == 0) {
                    player.displayClientMessage(Component.translatable(KEY + "full", IceBoxBlockEntity.capacity()), true);
                } else {
                    stack.consume(added, player);
                    level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
                    player.displayClientMessage(status(box), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (ChilledDrinks.needsChilling(stack)) {
            if (!level.isClientSide()) {
                int added = box.addDrink(stack, false);
                if (added == 0) {
                    player.displayClientMessage(Component.translatable(KEY + "no_room"), true);
                } else {
                    stack.consume(added, player);
                    level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
                    player.displayClientMessage(box.ice() > 0 ? status(box) : Component.translatable(KEY + "no_ice"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof IceBoxBlockEntity box)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = box.takeDrinks(player.isSecondaryUseActive());
            if (taken.isEmpty()) {
                player.displayClientMessage(status(box), true);
            } else {
                int count = 0;
                for (ItemStack drink : taken) {
                    count += drink.getCount();
                    player.getInventory().placeItemBackInInventory(drink);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.2F);
                player.displayClientMessage(Component.translatable(KEY + "took", count), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How much ice there is, how long it will last here, and the drinks chilling: shown above the hotbar. */
    public static Component status(IceBoxBlockEntity box) {
        List<Component> parts = new ArrayList<>();
        parts.add(Component.translatable(KEY + "ice", box.ice(), IceBoxBlockEntity.capacity()));
        if (box.ice() > 0) {
            long ticks = box.ticksLeft();
            parts.add(ticks < 0 ? Component.translatable(KEY + "wont_melt") : Component.translatable(KEY + "lasts", duration(ticks)));
        }
        Level level = box.getLevel();
        if (level != null) {
            int sides = 0;
            for (Direction side : Direction.values()) {
                if (level.getBlockState(box.getBlockPos().relative(side)).is(IceHouse.ICE_INSULATION)) {
                    sides++;
                }
            }
            if (RootCellars.isInCellar(level, box.getBlockPos())) {
                parts.add(Component.translatable(KEY + "ice_house"));
            }
            if (sides > 0) {
                parts.add(Component.translatable(KEY + "insulated", sides));
            }
        }
        int chilling = box.chillingCount();
        int chilled = box.chilledCount();
        if (chilling > 0 || chilled > 0) {
            parts.add(Component.translatable(KEY + "drinks", chilling, chilled));
        }
        MutableComponent status = Component.empty();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                status.append(Component.translatable(KEY + "separator"));
            }
            status.append(parts.get(i));
        }
        return status;
    }

    /** {@code ticks} of play as minutes or hours. */
    public static Component duration(long ticks) {
        long minutes = Math.max(1, Math.round(ticks / 1200.0));
        if (minutes < 120) {
            return Component.translatable(KEY + "minutes", minutes);
        }
        return Component.translatable(KEY + "hours", Math.round(minutes / 60.0));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof IceBoxBlockEntity box) {
            for (ItemStack stack : box.drinks()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
            for (ItemStack stack : box.iceAsItems()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full of ice it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof IceBoxBlockEntity box) || box.ice() <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.ceil(box.ice() * 15.0 / IceBoxBlockEntity.capacity()));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
