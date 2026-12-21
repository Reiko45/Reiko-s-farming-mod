package io.github.reiko45.reikosfarming.otter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * An Otter Holt's insides: the otters that live there (a pair and their pups), and the larder of fish they bring home and
 * leave in it, for you to take.
 */
public class OtterHoltBlockEntity extends BlockEntity {
    /** The most otters a holt houses. */
    public static final int MAX_FAMILY = 4;
    /** How many stacks its larder holds. */
    public static final int SLOTS = 9;
    /** How many blocks of water must lie in front of it, within {@value #WATER_REACH} blocks, for it to be by the water. */
    public static final int WATER_NEEDED = 6;
    public static final int WATER_REACH = 4;
    /** How long a holt waits for an otter that's away before it gives up on it, in ticks: two days. */
    public static final int FORGET_TIME = 48000;

    private final NonNullList<ItemStack> larder = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new LarderItemHandler();
    private final Map<UUID, Long> residents = new LinkedHashMap<>();
    private int brought;

    public OtterHoltBlockEntity(BlockPos pos, BlockState state) {
        super(Otters.HOLT_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public NonNullList<ItemStack> larder() {
        return larder;
    }

    // --- Where it is

    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(OtterHoltBlock.FACING) ? state.getValue(OtterHoltBlock.FACING) : Direction.NORTH;
    }

    /** Whether it's by the water: enough water in front of its mouth for otters to fish and play in. */
    public boolean isWaterside() {
        if (level == null) {
            return false;
        }
        BlockPos front = getBlockPos().relative(facing(), WATER_REACH);
        int water = 0;
        for (BlockPos pos : BlockPos.betweenClosed(front.offset(-WATER_REACH, -2, -WATER_REACH), front.offset(WATER_REACH, 1, WATER_REACH))) {
            if (level.getFluidState(pos).is(FluidTags.WATER) && ++water >= WATER_NEEDED) {
                return true;
            }
        }
        return false;
    }

    // --- Who lives here

    public int residentCount() {
        return residents.size();
    }

    public boolean hasRoom() {
        return residents.size() < MAX_FAMILY;
    }

    /** Whether no otters live here yet and it's by the water, ready for one to move in. */
    public boolean isVacant() {
        return residents.isEmpty() && isWaterside();
    }

    public boolean isHomeOf(OtterEntity otter) {
        return residents.containsKey(otter.getUUID());
    }

    /** Makes {@code otter} live here, if there's room. Returns whether it does now. */
    public boolean takeIn(OtterEntity otter) {
        if (!isHomeOf(otter) && !hasRoom()) {
            return false;
        }
        residents.put(otter.getUUID(), level != null ? level.getGameTime() : 0L);
        otter.setHome(getBlockPos());
        setChanged();
        return true;
    }

    public void forget(UUID otter) {
        if (residents.remove(otter) != null) {
            setChanged();
        }
    }

    /** {@code otter}, which lives here, is about. */
    public void saw(OtterEntity otter) {
        if (level != null && residents.containsKey(otter.getUUID())) {
            residents.put(otter.getUUID(), level.getGameTime());
        }
    }

    // --- The larder

    /** How many fish its otters have brought home. */
    public int brought() {
        return brought;
    }

    public int fishCount() {
        return larder.stream().mapToInt(ItemStack::getCount).sum();
    }

    public boolean hasFish() {
        return larder.stream().anyMatch(stack -> !stack.isEmpty());
    }

    /** Whether there's room in the larder for {@code fish}. */
    public boolean hasRoomFor(ItemStack fish) {
        for (ItemStack there : larder) {
            if (there.isEmpty() || ItemStack.isSameItemSameComponents(there, fish) && there.getCount() < there.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    /** An otter leaves {@code fish} (one) in the larder. Returns whether there was room. */
    public boolean store(ItemStack fish) {
        if (fish.isEmpty()) {
            return false;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack there = larder.get(slot);
            if (there.isEmpty()) {
                larder.set(slot, fish.copyWithCount(1));
            } else if (ItemStack.isSameItemSameComponents(there, fish) && there.getCount() < there.getMaxStackSize()) {
                there.grow(1);
            } else {
                continue;
            }
            brought++;
            changed();
            return true;
        }
        return false;
    }

    /** Hands back everything in the larder, and empties it. */
    public NonNullList<ItemStack> empty() {
        NonNullList<ItemStack> out = NonNullList.create();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!larder.get(slot).isEmpty()) {
                out.add(larder.get(slot));
                larder.set(slot, ItemStack.EMPTY);
            }
        }
        changed();
        return out;
    }

    // --- Each tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, OtterHoltBlockEntity holt) {
        if (level.getGameTime() % 100 != 0 || !(level instanceof ServerLevel)) {
            return;
        }
        long now = level.getGameTime();
        if (holt.residents.entrySet().removeIf(entry -> now - entry.getValue() > FORGET_TIME)) {
            holt.setChanged();
        }
    }

    /** Saves, and shows fish at the mouth of the holt or none. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.is(Otters.HOLT.get()) && state.getValue(OtterHoltBlock.STOCKED) != hasFish()) {
            level.setBlock(getBlockPos(), state.setValue(OtterHoltBlock.STOCKED, hasFish()), 3);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, larder, registries);
        ListTag family = new ListTag();
        for (Map.Entry<UUID, Long> entry : residents.entrySet()) {
            CompoundTag resident = new CompoundTag();
            resident.putUUID("Id", entry.getKey());
            resident.putLong("Seen", entry.getValue());
            family.add(resident);
        }
        tag.put("Family", family);
        tag.putInt("Brought", brought);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            larder.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, larder, registries);
        residents.clear();
        for (Tag entry : tag.getList("Family", Tag.TAG_COMPOUND)) {
            CompoundTag resident = (CompoundTag) entry;
            if (resident.hasUUID("Id")) {
                residents.put(resident.getUUID("Id"), resident.getLong("Seen"));
            }
        }
        brought = tag.getInt("Brought");
    }

    /** Hoppers take the fish out of the larder. */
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
            ItemStack there = larder.get(slot);
            if (there.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack out = there.copyWithCount(Math.min(amount, there.getCount()));
            if (!simulate) {
                larder.set(slot, there.getCount() > out.getCount() ? there.copyWithCount(there.getCount() - out.getCount()) : ItemStack.EMPTY);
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
