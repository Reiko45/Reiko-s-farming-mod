package io.github.reiko45.reikosfarming.chipmunk;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A chipmunk burrow: {@value #ROOM} chipmunks live in it, and it has a larder of {@value #SLOTS} stacks of the seeds and nuts they
 * bring home. Those who slept there eat one each in the morning.
 */
public class ChipmunkBurrowBlockEntity extends DenBlockEntity {
    /** How many chipmunks live in a burrow. */
    public static final int ROOM = 3;
    /** How many stacks its larder holds. */
    public static final int SLOTS = 9;

    private final NonNullList<ItemStack> larder = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new LarderItemHandler();
    /** The day its chipmunks last had breakfast. */
    private long breakfastDay = Long.MIN_VALUE;

    public ChipmunkBurrowBlockEntity(BlockPos pos, BlockState state) {
        super(Chipmunks.BURROW_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int roomFor(EntityType<?> type) {
        return type == Chipmunks.ENTITY.get() ? ROOM : 0;
    }

    @Override
    protected double doorHeight() {
        return ChipmunkBurrowBlock.TOP / 16.0;
    }

    // --- The larder

    /** What's in its larder, to take out: hoppers can empty it, but only chipmunks fill it. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public NonNullList<ItemStack> larder() {
        return larder;
    }

    /** How many seeds and nuts are in the larder. */
    public int seedCount() {
        return larder.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** Whether there's any room for {@code seeds}. */
    public boolean hasRoomFor(ItemStack seeds) {
        return larder.stream().anyMatch(stack -> stack.isEmpty()
                || ItemStack.isSameItemSameComponents(stack, seeds) && stack.getCount() < stack.getMaxStackSize());
    }

    /** Puts {@code seeds} in the larder. Returns what doesn't fit. */
    public ItemStack stash(ItemStack seeds) {
        ItemStack left = seeds.copy();
        for (int pass = 0; pass < 2; pass++) {
            for (int slot = 0; slot < SLOTS && !left.isEmpty(); slot++) {
                ItemStack stack = larder.get(slot);
                if (pass == 0 && !stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, left)) {
                    int moved = Math.min(left.getCount(), stack.getMaxStackSize() - stack.getCount());
                    stack.grow(moved);
                    left.shrink(moved);
                } else if (pass == 1 && stack.isEmpty()) {
                    larder.set(slot, left);
                    left = ItemStack.EMPTY;
                }
            }
        }
        setChanged();
        return left;
    }

    /** Takes everything out of the larder. */
    public List<ItemStack> emptyLarder() {
        List<ItemStack> out = larder.stream().filter(stack -> !stack.isEmpty()).toList();
        larder.clear();
        setChanged();
        return out;
    }

    /** One coming in empties its cheeks into the larder. */
    @Override
    protected void onEnter(Animal animal) {
        if (animal instanceof ChipmunkEntity chipmunk) {
            chipmunk.emptyCheeksInto(this);
        }
    }

    /** Everyone who slept here has a seed or a nut from the larder. */
    private void breakfast() {
        int eaten = insideCount();
        for (int slot = 0; slot < SLOTS && eaten > 0; slot++) {
            ItemStack stack = larder.get(slot);
            int bite = Math.min(eaten, stack.getCount());
            stack.shrink(bite);
            eaten -= bite;
        }
        setChanged();
    }

    // --- Each second

    static void serverTick(Level level, BlockPos pos, BlockState state, ChipmunkBurrowBlockEntity burrow) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % 20 == 0) {
            burrow.tickDen(server);
        }
    }

    /** Lets out those who are ready, by day, when nothing scary's about. */
    public void tickDen(ServerLevel level) {
        forgetTheLost(level);
        if (insideCount() == 0 || !level.isDay() || !doorIsClear(level) || Dens.isScaryNear(level, doorway(), Chipmunks.THREATS)) {
            return;
        }
        long day = Badgers.dayOf(level);
        if (breakfastDay != day) {
            if (breakfastDay != Long.MIN_VALUE) {
                breakfast();
            }
            breakfastDay = day;
        }
        releaseNext(level, doorway());
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, larder, registries);
        if (breakfastDay != Long.MIN_VALUE) {
            tag.putLong("BreakfastDay", breakfastDay);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        larder.clear();
        ContainerHelper.loadAllItems(tag, larder, registries);
        breakfastDay = tag.contains("BreakfastDay") ? tag.getLong("BreakfastDay") : Long.MIN_VALUE;
    }

    /** The larder, for hoppers and pipes: seeds come out, nothing goes in. */
    private final class LarderItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return larder.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack stack = larder.get(slot);
            if (stack.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            if (simulate) {
                return stack.copyWithCount(Math.min(amount, stack.getCount()));
            }
            ItemStack taken = stack.split(amount);
            setChanged();
            return taken;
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
