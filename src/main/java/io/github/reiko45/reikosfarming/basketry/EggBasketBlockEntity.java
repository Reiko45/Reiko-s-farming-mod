package io.github.reiko45.reikosfarming.basketry;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The eggs in an Egg Basket: {@value #SIZE} stacks. The days stand still for them: each new day moves their laying day on with
 * it, as a Bread Box does for bread. Broken, the basket keeps its eggs, and the day it last brought them up to date, so they keep
 * fresh while it's carried too.
 */
public class EggBasketBlockEntity extends BlockEntity {
    public static final int SIZE = 4;
    private static final int UNSET = Integer.MIN_VALUE;
    private static final int INTERVAL = 20;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int lastDay = UNSET;
    private boolean contentsChanged;
    private int clock;
    private final IItemHandler handler = new Handler();

    public EggBasketBlockEntity(BlockPos pos, BlockState state) {
        super(Basketry.EGG_BASKET_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers put eggs in from above and the sides, and take them out below. */
    public IItemHandler getItemHandler(@Nullable Direction side) {
        return handler;
    }

    /** Whether {@code stack} goes in an Egg Basket: an egg that hasn't gone off. */
    public static boolean isEgg(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Basketry.EGG_BASKET_EGGS) && !stack.is(Basketry.ROTTEN_EGG.get());
    }

    public List<ItemStack> getEggs() {
        List<ItemStack> eggs = new ArrayList<>();
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                eggs.add(stack);
            }
        }
        return eggs;
    }

    /** How many eggs it holds. */
    public int count() {
        int count = 0;
        for (ItemStack stack : items) {
            count += stack.getCount();
        }
        return count;
    }

    /** Puts as much of {@code stack} in as fits, and returns what's left. */
    public ItemStack add(ItemStack stack) {
        if (!isEgg(stack)) {
            return stack;
        }
        ItemStack left = stack.copy();
        // Onto a stack of the same eggs first, then into an empty slot.
        for (boolean empty : new boolean[] {false, true}) {
            for (int slot = 0; slot < SIZE && !left.isEmpty(); slot++) {
                if (items.get(slot).isEmpty() == empty) {
                    left = handler.insertItem(slot, left, false);
                }
            }
        }
        return left;
    }

    /** Takes the last stack of eggs out, or nothing if it's empty. */
    public ItemStack takeStack() {
        for (int slot = SIZE - 1; slot >= 0; slot--) {
            if (!items.get(slot).isEmpty()) {
                ItemStack taken = items.get(slot);
                items.set(slot, ItemStack.EMPTY);
                changed();
                return taken;
            }
        }
        return ItemStack.EMPTY;
    }

    private void changed() {
        contentsChanged = true;
        setChanged();
        if (level != null && !level.isClientSide()) {
            tickOn(EggFreshness.today(level));
            BlockState state = getBlockState();
            int shown = levelFor(count());
            if (state.hasProperty(EggBasketBlock.EGGS) && state.getValue(EggBasketBlock.EGGS) != shown) {
                level.setBlock(worldPosition, state.setValue(EggBasketBlock.EGGS, shown), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** How full it looks: 0 when empty, otherwise 1 to 4 quarters, rounded up. */
    public static int levelFor(int eggs) {
        int capacity = SIZE * 16;
        return eggs <= 0 ? 0 : Math.min(EggBasketBlock.MAX_EGGS, (eggs * EggBasketBlock.MAX_EGGS + capacity - 1) / capacity);
    }

    // --- Keeping them fresh

    public static void serverTick(Level level, BlockPos pos, BlockState state, EggBasketBlockEntity basket) {
        if (++basket.clock >= INTERVAL) {
            basket.clock = 0;
            basket.tickOn(EggFreshness.today(level));
        }
    }

    /** Moves the eggs' laying days on with the days that have gone by, and marks eggs that have just gone in. */
    public void tickOn(int today) {
        if (lastDay == UNSET) {
            lastDay = today;
        } else if (today != lastDay) {
            int gone = today - lastDay;
            lastDay = today;
            if (gone > 0) {
                items.forEach(stack -> EggFreshness.keepFresh(stack, gone));
            }
            setChanged();
        }
        if (contentsChanged) {
            contentsChanged = false;
            for (int slot = 0; slot < SIZE; slot++) {
                ItemStack replacement = EggFreshness.checked(items.get(slot), today);
                if (replacement != null) {
                    items.set(slot, replacement);
                }
            }
        }
    }

    // --- Carried off whole

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        input.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        Integer day = input.get(Basketry.BASKET_DAY.get());
        lastDay = day == null ? UNSET : day;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        if (lastDay != UNSET) {
            components.set(Basketry.BASKET_DAY.get(), lastDay);
        } else if (level != null) {
            components.set(Basketry.BASKET_DAY.get(), EggFreshness.today(level));
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Items");
        tag.remove("LastDay");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        if (lastDay != UNSET) {
            tag.putInt("LastDay", lastDay);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        lastDay = tag.contains("LastDay") ? tag.getInt("LastDay") : UNSET;
    }

    /** Eggs only, a stack of each kind (and age) to a slot. */
    private final class Handler implements IItemHandler {
        @Override
        public int getSlots() {
            return SIZE;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isEgg(stack)) {
                return stack;
            }
            // An egg nobody has seen yet is marked fresh as it goes in, so it stacks with the others laid today.
            ItemStack egg = stack;
            if (level != null && EggFreshness.goesOff(stack) && !stack.has(Basketry.LAID_DAY.get())) {
                egg = stack.copy();
                egg.set(Basketry.LAID_DAY.get(), EggFreshness.today(level));
            }
            ItemStack there = items.get(slot);
            if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, egg)) {
                return stack;
            }
            int limit = Math.min(getSlotLimit(slot), egg.getMaxStackSize());
            int room = limit - there.getCount();
            if (room <= 0) {
                return stack;
            }
            int moved = Math.min(room, stack.getCount());
            if (!simulate) {
                items.set(slot, egg.copyWithCount(there.getCount() + moved));
                changed();
            }
            return moved >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack there = items.get(slot);
            if (there.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, there.getCount());
            ItemStack out = there.copyWithCount(taken);
            if (!simulate) {
                there.shrink(taken);
                if (there.isEmpty()) {
                    items.set(slot, ItemStack.EMPTY);
                }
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
            return isEgg(stack);
        }
    }
}
