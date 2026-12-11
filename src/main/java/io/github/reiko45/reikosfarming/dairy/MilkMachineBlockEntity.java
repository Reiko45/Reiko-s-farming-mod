package io.github.reiko45.reikosfarming.dairy;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What the Butter Churn and the Cheese Press have in common: milk poured in (up to
 * {@link #CAPACITY} buckets), what they made waiting to be taken out, and the empty buckets that
 * hoppers left behind.
 *
 * <p>A player pouring milk gets the empty bucket straight back. A hopper can't take one back, so
 * its empties wait in the machine until a hopper underneath (or a player breaking it) takes them.
 *
 * <p>Hoppers and pipes see three slots: 0 takes milk in, 1 gives what was made, 2 gives the empties.
 */
public abstract class MilkMachineBlockEntity extends BlockEntity {
    /** How many buckets of milk a machine holds. */
    public static final int CAPACITY = 4;
    /** Where the poured milk, what was made and the empties are kept, in {@link #slots}. */
    protected static final int OUTPUT = CAPACITY;
    protected static final int EMPTIES = CAPACITY + 1;

    /** One poured item per milk slot (in the order poured), then the output, then the empties. */
    protected final NonNullList<ItemStack> slots = NonNullList.withSize(CAPACITY + 2, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new MachineItemHandler();

    protected MilkMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Whether {@code stack} is something this machine takes in. */
    public abstract boolean accepts(ItemStack stack);

    /** Whether there's room to pour another one in right now. */
    public boolean hasRoom() {
        return milkCount() < CAPACITY;
    }

    /** The most of what it makes that can wait inside before it stops. */
    protected abstract int outputLimit();

    /** Called when what's inside changes, so the block can show it. */
    protected abstract void contentsChanged();

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** How many buckets of milk (or other things it takes) are inside. */
    public int milkCount() {
        int count = 0;
        for (int slot = 0; slot < CAPACITY; slot++) {
            if (!slots.get(slot).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /** The first thing poured in that is still waiting, or empty. */
    protected ItemStack firstMilk() {
        return slots.getFirst();
    }

    /** What was made and is waiting to be taken. Don't change the stack. */
    public ItemStack output() {
        return slots.get(OUTPUT);
    }

    /** Empty buckets (or bottles) that hoppers left behind. Don't change the stack. */
    public ItemStack empties() {
        return slots.get(EMPTIES);
    }

    /**
     * Pours one of {@code stack} in, if the machine takes it and has room. Doesn't change
     * {@code stack}: returns what is left of the one poured (an empty bucket for a milk bucket,
     * empty for an item that leaves nothing), or nothing if it didn't go in.
     */
    public Optional<ItemStack> pour(ItemStack stack) {
        if (stack.isEmpty() || !accepts(stack) || !hasRoom()) {
            return Optional.empty();
        }
        slots.set(milkCount(), stack.copyWithCount(1));
        changed();
        return Optional.of(stack.getCraftingRemainingItem());
    }

    /** Uses up the first thing poured in: the others move down, so they are used in the order poured. */
    protected void useFirstMilk() {
        for (int slot = 0; slot < CAPACITY - 1; slot++) {
            slots.set(slot, slots.get(slot + 1));
        }
        slots.set(CAPACITY - 1, ItemStack.EMPTY);
    }

    /** Uses up everything poured in. */
    protected void useAllMilk() {
        for (int slot = 0; slot < CAPACITY; slot++) {
            slots.set(slot, ItemStack.EMPTY);
        }
    }

    /** Whether {@code made} fits with what is already waiting. */
    protected boolean outputFits(ItemStack made) {
        ItemStack output = output();
        if (output.isEmpty()) {
            return made.getCount() <= Math.min(outputLimit(), made.getMaxStackSize());
        }
        return ItemStack.isSameItemSameComponents(output, made)
                && output.getCount() + made.getCount() <= Math.min(outputLimit(), output.getMaxStackSize());
    }

    /** Adds {@code made} to what is waiting. Check {@link #outputFits} first. */
    protected void addOutput(ItemStack made) {
        if (output().isEmpty()) {
            slots.set(OUTPUT, made.copy());
        } else {
            output().grow(made.getCount());
        }
    }

    /** Takes out everything that was made, and returns it. */
    public ItemStack takeOutput() {
        ItemStack taken = slots.get(OUTPUT);
        if (!taken.isEmpty()) {
            slots.set(OUTPUT, ItemStack.EMPTY);
            changed();
        }
        return taken;
    }

    /** Takes out the empty buckets that hoppers left, and returns them. */
    public ItemStack takeEmpties() {
        ItemStack taken = slots.get(EMPTIES);
        if (!taken.isEmpty()) {
            slots.set(EMPTIES, ItemStack.EMPTY);
            changed();
        }
        return taken;
    }

    /** Everything inside, to drop when the block is broken. */
    public NonNullList<ItemStack> contents() {
        return slots;
    }

    /** Saves (which also updates comparators) and lets the block show what's inside. */
    protected void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            contentsChanged();
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, slots, true, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < slots.size(); slot++) {
            slots.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, slots, registries);
    }

    /** Slot 0 takes milk in (one at a time), slot 1 gives what was made, slot 2 gives the empties. */
    private final class MachineItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 3;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return switch (slot) {
                case 0 -> milkCount() > 0 ? firstMilk() : ItemStack.EMPTY;
                case 1 -> output();
                case 2 -> empties();
                default -> ItemStack.EMPTY;
            };
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || stack.isEmpty() || !accepts(stack) || !hasRoom()) {
                return stack;
            }
            ItemStack left = stack.getCraftingRemainingItem();
            if (!left.isEmpty() && !emptiesFit(left)) {
                return stack; // nowhere to put the empty bucket
            }
            if (!simulate) {
                pour(stack);
                if (!left.isEmpty()) {
                    if (empties().isEmpty()) {
                        slots.set(EMPTIES, left);
                    } else {
                        empties().grow(left.getCount());
                    }
                    changed();
                }
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        private boolean emptiesFit(ItemStack left) {
            ItemStack empties = empties();
            return empties.isEmpty() || ItemStack.isSameItemSameComponents(empties, left)
                    && empties.getCount() + left.getCount() <= empties.getMaxStackSize();
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if ((slot != 1 && slot != 2) || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int index = slot == 1 ? OUTPUT : EMPTIES;
            ItemStack stack = slots.get(index);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            int count = Math.min(amount, stack.getCount());
            if (simulate) {
                return stack.copyWithCount(count);
            }
            ItemStack taken;
            if (count >= stack.getCount()) {
                taken = stack;
                slots.set(index, ItemStack.EMPTY);
            } else {
                taken = stack.split(count);
            }
            changed();
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? 1 : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && accepts(stack);
        }
    }
}
