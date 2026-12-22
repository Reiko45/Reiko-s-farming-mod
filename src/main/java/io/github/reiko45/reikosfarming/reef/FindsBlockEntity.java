package io.github.reiko45.reikosfarming.reef;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** What has turned up in an Octopus Pot or a Tide Pool: see {@link FindsBlock}. Things only ever come out of it by hand or hopper. */
public class FindsBlockEntity extends BlockEntity {
    public static final int SLOTS = 3;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final IItemHandler handler = new Handler();

    public FindsBlockEntity(BlockPos pos, BlockState state) {
        super(ReefLife.FINDS_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler handler() {
        return handler;
    }

    public NonNullList<ItemStack> items() {
        return items;
    }

    /** How many different things there are in it. */
    public int count() {
        return (int) items.stream().filter(stack -> !stack.isEmpty()).count();
    }

    /** {@code found} is left in it. Returns whether there was room. */
    public boolean leave(ItemStack found) {
        if (found.isEmpty()) {
            return false;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack there = items.get(slot);
            if (there.isEmpty()) {
                items.set(slot, found.copy());
            } else if (ItemStack.isSameItemSameComponents(there, found) && there.getCount() + found.getCount() <= there.getMaxStackSize()) {
                there.grow(found.getCount());
            } else {
                continue;
            }
            changed();
            return true;
        }
        return false;
    }

    /** Hands back all there is in it, and empties it. */
    public NonNullList<ItemStack> empty() {
        NonNullList<ItemStack> out = NonNullList.create();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!items.get(slot).isEmpty()) {
                out.add(items.get(slot));
                items.set(slot, ItemStack.EMPTY);
            }
        }
        changed();
        return out;
    }

    /** Saves, and shows how much there is in it. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.getBlock() instanceof FindsBlock && state.getValue(FindsBlock.FINDS) != count()) {
            level.setBlock(getBlockPos(), state.setValue(FindsBlock.FINDS, count()), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    /** Hoppers take things out, and put nothing in. */
    private final class Handler implements IItemHandler {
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
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack there = items.get(slot);
            if (there.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack out = there.copyWithCount(Math.min(amount, there.getCount()));
            if (!simulate) {
                items.set(slot, there.copyWithCount(there.getCount() - out.getCount()));
                changed();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
