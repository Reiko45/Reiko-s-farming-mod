package io.github.reiko45.reikosfarming.pantry;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The six spots on a Pantry Shelf, three on each board. Each holds a stack of one thing to eat or keep in a kitchen (see
 * {@link #accepts}).
 */
public class PantryShelfBlockEntity extends BlockEntity {
    public static final int SLOTS = 6;
    /** Spots on each board. */
    public static final int PER_BOARD = 3;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new ShelfItemHandler();

    public PantryShelfBlockEntity(BlockPos pos, BlockState state) {
        super(Pantry.PANTRY_SHELF_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether {@code stack} goes on a Pantry Shelf: anything to eat, and anything in {@code #reikosfarming:pantry_goods}. */
    public static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && (stack.has(DataComponents.FOOD) || stack.is(Pantry.PANTRY_GOODS));
    }

    /** What's on each spot. Don't change the stacks. */
    public NonNullList<ItemStack> items() {
        return items;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** How many spots have something on them. */
    public int filledSpots() {
        int filled = 0;
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                filled++;
            }
        }
        return filled;
    }

    /**
     * Puts as much of {@code stack} on {@code slot} as fits: an empty spot, or the same thing. Doesn't change {@code stack}:
     * returns how many were put down.
     */
    public int add(int slot, ItemStack stack, boolean simulate) {
        if (!accepts(stack) || slot < 0 || slot >= SLOTS) {
            return 0;
        }
        ItemStack there = items.get(slot);
        if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack)) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), stack.getMaxStackSize() - there.getCount());
        if (taken <= 0 || simulate) {
            return Math.max(0, taken);
        }
        items.set(slot, stack.copyWithCount(there.getCount() + taken));
        changed();
        return taken;
    }

    /** Puts {@code stack} on the first spots that take it (the same thing first, then empty ones). Returns how many. */
    public int addAnywhere(ItemStack stack, boolean simulate) {
        if (!accepts(stack)) {
            return 0;
        }
        if (simulate) {
            return Math.min(stack.getCount(), countRoom(stack));
        }
        ItemStack left = stack.copy();
        for (boolean same : new boolean[] {true, false}) {
            for (int slot = 0; slot < SLOTS && !left.isEmpty(); slot++) {
                if (items.get(slot).isEmpty() == same) {
                    continue;
                }
                left.shrink(add(slot, left, false));
            }
        }
        return stack.getCount() - left.getCount();
    }

    /** How many of {@code stack} the shelf has room for, on spots with the same thing and empty ones. */
    private int countRoom(ItemStack stack) {
        int room = 0;
        for (ItemStack there : items) {
            if (there.isEmpty()) {
                room += stack.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(there, stack)) {
                room += Math.max(0, stack.getMaxStackSize() - there.getCount());
            }
        }
        return room;
    }

    /** Takes up to {@code count} off {@code slot}. */
    public ItemStack take(int slot, int count) {
        ItemStack there = items.get(slot);
        if (there.isEmpty() || count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = there.copyWithCount(Math.min(count, there.getCount()));
        items.set(slot, there.getCount() > taken.getCount() ? there.copyWithCount(there.getCount() - taken.getCount()) : ItemStack.EMPTY);
        changed();
        return taken;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, true, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    /** Players nearby see what's on the shelf. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, true, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Hoppers put things on the shelf (only what goes on one) and take anything off. */
    private final class ShelfItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int taken = add(slot, stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack there = items.get(slot);
            if (there.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            if (simulate) {
                return there.copyWithCount(Math.min(amount, there.getCount()));
            }
            return take(slot, amount);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return accepts(stack);
        }
    }
}
