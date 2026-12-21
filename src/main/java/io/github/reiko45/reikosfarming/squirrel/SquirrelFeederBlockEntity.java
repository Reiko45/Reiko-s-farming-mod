package io.github.reiko45.reikosfarming.squirrel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Squirrel Feeder's insides: the acorns and nuts in its tray (four stacks, of any kind), how many squirrels have taken away
 * and how many of those have come up as saplings.
 */
public class SquirrelFeederBlockEntity extends BlockEntity {
    public static final int SLOTS = 4;

    private final NonNullList<ItemStack> nuts = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new FeederItemHandler();
    private int taken;
    private int saplings;

    public SquirrelFeederBlockEntity(BlockPos pos, BlockState state) {
        super(Squirrels.FEEDER_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public NonNullList<ItemStack> nuts() {
        return nuts;
    }

    public boolean hasNuts() {
        return nuts.stream().anyMatch(stack -> !stack.isEmpty());
    }

    /** How many nuts are in it. */
    public int nutCount() {
        return nuts.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** How many nuts squirrels have taken from it. */
    public int taken() {
        return taken;
    }

    /** How many of the nuts taken from it have come up as saplings. */
    public int saplings() {
        return saplings;
    }

    /** Puts as much of {@code stack} in as fits, if it's a nut. Returns how many went in. */
    public int insert(ItemStack stack, boolean simulate) {
        if (!Squirrels.isNut(stack)) {
            return 0;
        }
        int left = stack.getCount();
        for (int slot = 0; slot < SLOTS && left > 0; slot++) {
            ItemStack there = nuts.get(slot);
            if (there.isEmpty()) {
                int moved = Math.min(left, stack.getMaxStackSize());
                if (!simulate) {
                    nuts.set(slot, stack.copyWithCount(moved));
                }
                left -= moved;
            } else if (ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < there.getMaxStackSize()) {
                int moved = Math.min(left, there.getMaxStackSize() - there.getCount());
                if (!simulate) {
                    there.grow(moved);
                }
                left -= moved;
            }
        }
        int moved = stack.getCount() - left;
        if (moved > 0 && !simulate) {
            changed();
        }
        return moved;
    }

    /** A squirrel takes one nut from it (from a slot chosen at random among those with any). Returns it, or nothing. */
    public ItemStack takeNut() {
        int filled = (int) nuts.stream().filter(stack -> !stack.isEmpty()).count();
        if (filled == 0 || level == null) {
            return ItemStack.EMPTY;
        }
        int pick = level.getRandom().nextInt(filled);
        for (ItemStack stack : nuts) {
            if (!stack.isEmpty() && pick-- == 0) {
                ItemStack nut = stack.split(1);
                taken++;
                changed();
                return nut;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Hands back everything in it, and empties it. */
    public NonNullList<ItemStack> empty() {
        NonNullList<ItemStack> out = NonNullList.create();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!nuts.get(slot).isEmpty()) {
                out.add(nuts.get(slot));
                nuts.set(slot, ItemStack.EMPTY);
            }
        }
        changed();
        return out;
    }

    /** One of the nuts taken from it came up as a sapling. */
    public void recordSapling() {
        saplings++;
        setChanged();
    }

    /** Saves, and shows nuts in the tray or none. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.is(Squirrels.FEEDER.get()) && state.getValue(SquirrelFeederBlock.STOCKED) != hasNuts()) {
            level.setBlock(getBlockPos(), state.setValue(SquirrelFeederBlock.STOCKED, hasNuts()), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, nuts, registries);
        tag.putInt("Taken", taken);
        tag.putInt("Saplings", saplings);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            nuts.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, nuts, registries);
        taken = tag.getInt("Taken");
        saplings = tag.getInt("Saplings");
    }

    /** Hoppers fill it with nuts, and can take them out again. */
    private final class FeederItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return nuts.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            ItemStack there = nuts.get(slot);
            if (!Squirrels.isNut(stack) || !there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack)) {
                return stack;
            }
            int room = stack.getMaxStackSize() - there.getCount();
            int moved = Math.min(room, stack.getCount());
            if (moved <= 0) {
                return stack;
            }
            if (!simulate) {
                nuts.set(slot, there.isEmpty() ? stack.copyWithCount(moved) : there.copyWithCount(there.getCount() + moved));
                changed();
            }
            return stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack there = nuts.get(slot);
            if (there.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack out = there.copyWithCount(Math.min(amount, there.getCount()));
            if (!simulate) {
                nuts.set(slot, there.getCount() > out.getCount() ? there.copyWithCount(there.getCount() - out.getCount()) : ItemStack.EMPTY);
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
            return Squirrels.isNut(stack);
        }
    }
}
