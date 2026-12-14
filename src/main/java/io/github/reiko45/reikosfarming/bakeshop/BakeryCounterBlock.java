package io.github.reiko45.reikosfarming.bakeshop;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Bakery Counter: a glass display case on a wooden cabinet, its back half raised a step so both rows of goods show. It holds
 * six stacks of bread, pies and pastries, and sells them, one at a time, to the villagers who come by in the daytime, together with
 * what's on Bread Shelves near it (see {@link Customers}). What they pay goes into its till.
 *
 * <ul>
 *   <li>Right-click with an empty hand to empty the till; once it's empty, the same takes goods back out. See
 *       {@link BakeryDisplayBlock} for putting goods in.</li>
 *   <li>A hopper under it empties the till.</li>
 * </ul>
 */
public class BakeryCounterBlock extends BakeryDisplayBlock {
    public static final MapCodec<BakeryCounterBlock> CODEC = simpleCodec(BakeryCounterBlock::new);
    /** Clicks on the front this high up (of the block) land on the raised back row. */
    private static final double BACK_ROW_HEIGHT = 0.78;

    public BakeryCounterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected String key() {
        return "block.reikosfarming.bakery_counter.";
    }

    /**
     * The raised back row's spots are 0 to 2, the front row's 3 to 5. A click on the glass top picks the row by how far back it is;
     * a click on the front or a side, by how high.
     */
    @Override
    public int slotAt(BlockState state, BlockPos pos, Vec3 hit) {
        Direction facing = state.getValue(FACING);
        double y = hit.y - pos.getY();
        boolean back = y >= 0.99 ? depth(facing, pos, hit) >= 0.5 : y >= BACK_ROW_HEIGHT;
        return (back ? 0 : 1) * BakeryDisplayBlockEntity.PER_ROW + column(facing, pos, hit);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BakeryCounterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, BakeShop.BAKERY_COUNTER_BLOCK_ENTITY.get(),
                BakeryCounterBlockEntity::serverTick);
    }

    /** An empty hand empties the till first, then takes goods back out. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BakeryCounterBlockEntity counter)) {
            return InteractionResult.PASS;
        }
        if (counter.till() > 0) {
            if (!level.isClientSide()) {
                int sold = counter.sold();
                ItemStack emeralds = counter.emptyTill();
                player.displayClientMessage(Component.translatable(key() + "till", emeralds.getCount(), sold), true);
                player.getInventory().placeItemBackInInventory(emeralds);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.4F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void dropExtras(Level level, BlockPos pos, BakeryDisplayBlockEntity display) {
        if (display instanceof BakeryCounterBlockEntity counter && counter.till() > 0) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), counter.emptyTill());
        }
    }
}
