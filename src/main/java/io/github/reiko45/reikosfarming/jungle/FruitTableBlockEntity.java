package io.github.reiko45.reikosfarming.jungle;

import java.util.function.Predicate;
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
import net.neoforged.neoforge.items.IItemHandler;

/** What's laid out on a Fruit Table: five small heaps of fruit and nuts, and how much of it the jungle's animals have had. */
public class FruitTableBlockEntity extends BlockEntity {
    /** How many heaps there's room for, and how many pieces in each. */
    public static final int HEAPS = 5;
    public static final int HEAP_SIZE = 16;

    private final NonNullList<ItemStack> heaps = NonNullList.withSize(HEAPS, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new TableItemHandler();
    private int taken;

    public FruitTableBlockEntity(BlockPos pos, BlockState state) {
        super(Jungles.FRUIT_TABLE_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Its heaps, some of them empty. Don't change the stacks. */
    public NonNullList<ItemStack> heaps() {
        return heaps;
    }

    /** How many pieces are on it. */
    public int count() {
        return heaps.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** How many pieces the animals have had off it. */
    public int taken() {
        return taken;
    }

    /** Whether there's anything on it that {@code wants} takes. */
    public boolean has(Predicate<ItemStack> wants) {
        return heaps.stream().anyMatch(stack -> !stack.isEmpty() && wants.test(stack));
    }

    /** Puts as much of {@code stack} on it as fits, and leaves {@code stack} as it is. Returns how many went on. */
    public int add(ItemStack stack) {
        if (!stack.is(Jungles.FRUIT_TABLE_FOOD)) {
            return 0;
        }
        int left = stack.getCount();
        for (boolean fresh : new boolean[] {false, true}) {
            for (int slot = 0; slot < HEAPS && left > 0; slot++) {
                ItemStack there = heaps.get(slot);
                if (there.isEmpty() != fresh || !fresh && !ItemStack.isSameItemSameComponents(there, stack)) {
                    continue;
                }
                int moved = Math.min(left, limit(stack) - there.getCount());
                if (moved > 0) {
                    heaps.set(slot, stack.copyWithCount(there.getCount() + moved));
                    left -= moved;
                }
            }
        }
        int moved = stack.getCount() - left;
        if (moved > 0) {
            changed();
        }
        return moved;
    }

    private static int limit(ItemStack stack) {
        return Math.min(HEAP_SIZE, stack.getMaxStackSize());
    }

    /** An animal helps itself to one piece that {@code wants} takes, from a heap picked at random. Returns it, or nothing. */
    public ItemStack take(Predicate<ItemStack> wants) {
        int choices = (int) heaps.stream().filter(stack -> !stack.isEmpty() && wants.test(stack)).count();
        if (choices == 0 || level == null) {
            return ItemStack.EMPTY;
        }
        int pick = level.getRandom().nextInt(choices);
        for (int slot = 0; slot < HEAPS; slot++) {
            ItemStack there = heaps.get(slot);
            if (!there.isEmpty() && wants.test(there) && pick-- == 0) {
                ItemStack piece = there.copyWithCount(1);
                heaps.set(slot, there.getCount() > 1 ? there.copyWithCount(there.getCount() - 1) : ItemStack.EMPTY);
                taken++;
                changed();
                return piece;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Clears it: hands back everything on it. */
    public NonNullList<ItemStack> clear() {
        NonNullList<ItemStack> out = NonNullList.create();
        for (int slot = 0; slot < HEAPS; slot++) {
            if (!heaps.get(slot).isEmpty()) {
                out.add(heaps.get(slot));
                heaps.set(slot, ItemStack.EMPTY);
            }
        }
        changed();
        return out;
    }

    /** Saves, and shows everyone what's on it now. Not while it's being broken. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide() && !isRemoved()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, heaps, registries);
        tag.putInt("Taken", taken);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        heaps.replaceAll(stack -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, heaps, registries);
        taken = tag.getInt("Taken");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Hoppers lay fruit out on it, and don't take it away again. */
    private final class TableItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return HEAPS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return heaps.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            ItemStack there = heaps.get(slot);
            if (!isItemValid(slot, stack) || !there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack)) {
                return stack;
            }
            int moved = Math.min(limit(stack) - there.getCount(), stack.getCount());
            if (moved <= 0) {
                return stack;
            }
            if (!simulate) {
                heaps.set(slot, stack.copyWithCount(there.getCount() + moved));
                changed();
            }
            return stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return HEAP_SIZE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Jungles.FRUIT_TABLE_FOOD);
        }
    }
}
