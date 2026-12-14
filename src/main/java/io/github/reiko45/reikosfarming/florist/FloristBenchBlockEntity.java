package io.github.reiko45.reikosfarming.florist;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The flowers laid out on a Florist's Bench, one of each stack, in the order they were laid down (up to {@value Arrangement#MAX}).
 * Tying them with paper or string makes a bouquet of them all, and binding them onto vines or leaves a wreath.
 */
public class FloristBenchBlockEntity extends BlockEntity {
    /** The fewest flowers in a bouquet. */
    public static final int BOUQUET_MIN = 3;
    /** The fewest flowers in a wreath. */
    public static final int WREATH_MIN = 4;

    private final NonNullList<ItemStack> flowers = NonNullList.withSize(Arrangement.MAX, ItemStack.EMPTY);

    public FloristBenchBlockEntity(BlockPos pos, BlockState state) {
        super(Floristry.FLORIST_BENCH_BLOCK_ENTITY.get(), pos, state);
    }

    /** The flowers on the bench, in order, with empty stacks after the last. */
    public NonNullList<ItemStack> flowers() {
        return flowers;
    }

    /** How many flowers are on the bench. */
    public int count() {
        int count = 0;
        for (ItemStack flower : flowers) {
            if (!flower.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /** Lays one of {@code stack} on the bench, if it's a flower and there's room. Returns whether it did (it doesn't shrink the stack). */
    public boolean lay(ItemStack stack) {
        int count = count();
        if (!Floristry.isFloristFlower(stack) || count >= Arrangement.MAX) {
            return false;
        }
        flowers.set(count, stack.copyWithCount(1));
        changed();
        return true;
    }

    /** Takes the last flower laid down back off the bench, or returns an empty stack if there are none. */
    public ItemStack takeLast() {
        int count = count();
        if (count == 0) {
            return ItemStack.EMPTY;
        }
        ItemStack flower = flowers.get(count - 1);
        flowers.set(count - 1, ItemStack.EMPTY);
        changed();
        return flower;
    }

    /**
     * Makes every flower on the bench into a bouquet, or a wreath, and clears the bench. Returns an empty stack (and changes
     * nothing) if there are too few flowers: {@value #BOUQUET_MIN} for a bouquet, {@value #WREATH_MIN} for a wreath.
     */
    public ItemStack arrange(boolean wreath) {
        if (count() < (wreath ? WREATH_MIN : BOUQUET_MIN)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = new ItemStack(wreath ? Floristry.WREATH_ITEM.get() : Floristry.BOUQUET.get());
        result.set(Floristry.ARRANGEMENT.get(), Arrangement.of(flowers));
        for (int i = 0; i < flowers.size(); i++) {
            flowers.set(i, ItemStack.EMPTY);
        }
        changed();
        return result;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, flowers, true, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int i = 0; i < flowers.size(); i++) {
            flowers.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, flowers, registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
