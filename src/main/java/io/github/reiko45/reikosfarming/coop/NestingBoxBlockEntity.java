package io.github.reiko45.reikosfarming.coop;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The eggs in a Nesting Box. Hens lay into it (see {@link ChickenCoop#layInNest}); players and
 * hoppers take the eggs out. Four stacks of eggs fit: 64 hen's eggs.
 */
public class NestingBoxBlockEntity extends BlockEntity {
    /** How many stacks of eggs a box holds. */
    public static final int SLOTS = 4;

    private final ItemStackHandler eggs = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final IItemHandler itemHandler = new TakeOnlyHandler();

    public NestingBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ChickenCoop.NESTING_BOX_BLOCK_ENTITY.get(), pos, state);
    }

    /** For hoppers and pipes: they can take eggs out, but only hens put eggs in. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** How many eggs are in the box. */
    public int eggCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            count += eggs.getStackInSlot(slot).getCount();
        }
        return count;
    }

    /** The eggs in each slot. Don't change the stacks. */
    public List<ItemStack> contents() {
        List<ItemStack> contents = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            contents.add(eggs.getStackInSlot(slot));
        }
        return contents;
    }

    /** Puts {@code egg} in the box if all of it fits. Doesn't change {@code egg}: returns whether it went in. */
    public boolean lay(ItemStack egg) {
        if (egg.isEmpty() || !ItemHandlerHelper.insertItemStacked(eggs, egg.copy(), true).isEmpty()) {
            return false;
        }
        ItemHandlerHelper.insertItemStacked(eggs, egg.copy(), false);
        return true;
    }

    /** Takes every egg out of the box and returns them. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = eggs.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                taken.add(stack.copy());
                eggs.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        return taken;
    }

    /** Saves, updates comparators, and shows the eggs in the straw. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            int shown = NestingBoxBlock.shownEggs(eggCount());
            if (state.hasProperty(NestingBoxBlock.EGGS) && state.getValue(NestingBoxBlock.EGGS) != shown) {
                level.setBlock(worldPosition, state.setValue(NestingBoxBlock.EGGS, shown), Block.UPDATE_ALL);
            }
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Eggs", eggs.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        CompoundTag saved = tag.getCompound("Eggs");
        saved.putInt("Size", SLOTS);
        eggs.deserializeNBT(registries, saved);
    }

    /** Hands eggs out to hoppers and pipes, and takes nothing in. */
    private final class TakeOnlyHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return eggs.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return eggs.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return eggs.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
