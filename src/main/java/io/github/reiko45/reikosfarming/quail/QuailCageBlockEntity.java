package io.github.reiko45.reikosfarming.quail;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What's in a Quail Cage: the quail (kept as they were saved when they went in, so each comes out just as it was), the seeds in
 * the feeder, and the eggs in the tray.
 *
 * <p>Every second each grown quail's wait for its next egg runs down; when it's up, the quail eats a seed from the feeder and
 * lays into the tray. With no seeds, or the tray full, it waits. Chicks grow up in the cage as they would outside.
 */
public class QuailCageBlockEntity extends BlockEntity {
    /** How many stacks of eggs the tray holds: 32 eggs. */
    public static final int EGG_SLOTS = 2;
    /** How many seeds the feeder holds. */
    public static final int FEEDER_SIZE = 64;
    /** How often, in ticks, the quail in a cage are seen to. */
    public static final int TICK_INTERVAL = 20;

    /** A quail in the cage: what it was saved as, and how long until its next egg. */
    private static final class Resident {
        final CompoundTag data;
        int eggTime;

        Resident(CompoundTag data, int eggTime) {
            this.data = data;
            this.eggTime = eggTime;
        }

        QuailEntity.Variant variant() {
            return QuailEntity.Variant.byName(data.getString("Variant"));
        }

        AnimalBreed breed() {
            return Breeds.breedOf(data);
        }

        boolean isBaby() {
            return data.getInt("Age") < 0;
        }
    }

    /** A quail as the client sees it, to draw: its colour, its breed, and whether it's a chick. */
    public record Shown(QuailEntity.Variant variant, AnimalBreed breed, boolean baby) {
    }

    private final List<Resident> residents = new ArrayList<>();
    private final List<Shown> shown = new ArrayList<>();
    private int shownEggs;
    private int shownSeeds;

    private final ItemStackHandler feeder = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Quails.FOOD);
        }

        @Override
        public int getSlotLimit(int slot) {
            return FEEDER_SIZE;
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final ItemStackHandler eggs = new ItemStackHandler(EGG_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final IItemHandler itemHandler = new CageHandler();

    public QuailCageBlockEntity(BlockPos pos, BlockState state) {
        super(Quails.QUAIL_CAGE_BLOCK_ENTITY.get(), pos, state);
    }

    /** For hoppers and pipes: seeds go into the feeder, eggs come out of the tray. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- The quail

    /** How many quail fit in a cage ({@code quailCageCapacity}). */
    public static int capacity() {
        return Config.QUAIL_CAGE_CAPACITY.get();
    }

    public int quailCount() {
        return level != null && level.isClientSide() ? shown.size() : residents.size();
    }

    public boolean isFull() {
        return residents.size() >= capacity();
    }

    /** The quail as the client draws them (and as the server sees them too). */
    public List<Shown> shown() {
        return shown;
    }

    /** Puts the quail saved as {@code data} in the cage. Returns false, changing nothing, if the cage is full. */
    public boolean addQuail(CompoundTag data) {
        if (isFull()) {
            return false;
        }
        CompoundTag copy = data.copy();
        int eggTime = copy.contains("EggLayTime") ? copy.getInt("EggLayTime") : QuailEntity.nextEggTime(RandomSource.create());
        if (copy.getString("Variant").isEmpty()) {
            copy.putString("Variant", QuailEntity.Variant.BROWN.getSerializedName());
        }
        copy.putBoolean("Tame", true);
        residents.add(new Resident(copy, Math.max(eggTime, 1)));
        changed();
        return true;
    }

    /** Takes the last quail put in out of the cage, as its saved data (its egg wait kept), or null if the cage is empty. */
    @Nullable
    public CompoundTag takeQuail() {
        if (residents.isEmpty()) {
            return null;
        }
        Resident resident = residents.remove(residents.size() - 1);
        changed();
        return saved(resident);
    }

    /** Takes every quail out, as their saved data. */
    public List<CompoundTag> takeAllQuail() {
        List<CompoundTag> taken = new ArrayList<>();
        residents.forEach(resident -> taken.add(saved(resident)));
        residents.clear();
        changed();
        return taken;
    }

    private static CompoundTag saved(Resident resident) {
        CompoundTag data = resident.data.copy();
        data.putInt("EggLayTime", resident.eggTime);
        return data;
    }

    /** Lets {@code quail} out at {@code at}, next to the cage. */
    public static void letOut(ServerLevel level, List<CompoundTag> quail, Vec3 at) {
        for (CompoundTag data : quail) {
            LiveQuailItem.release(level, data, at, level.random.nextFloat() * 360.0F);
        }
    }

    // --- Feeder and eggs

    public int seedCount() {
        return level != null && level.isClientSide() ? shownSeeds : feeder.getStackInSlot(0).getCount();
    }

    public int eggCount() {
        if (level != null && level.isClientSide()) {
            return shownEggs;
        }
        int count = 0;
        for (int slot = 0; slot < EGG_SLOTS; slot++) {
            count += eggs.getStackInSlot(slot).getCount();
        }
        return count;
    }

    /** Puts as much of {@code stack} in the feeder as fits, if it's quail food. Returns what's left of it. */
    public ItemStack fillFeeder(ItemStack stack) {
        return feeder.insertItem(0, stack, false);
    }

    /** Takes every egg out of the tray and returns them. */
    public List<ItemStack> takeEggs() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < EGG_SLOTS; slot++) {
            ItemStack stack = eggs.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                taken.add(stack.copy());
                eggs.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        return taken;
    }

    /** Everything a broken cage drops besides its quail: the seeds left in the feeder and the eggs in the tray. */
    public List<ItemStack> contents() {
        List<ItemStack> contents = new ArrayList<>();
        if (!feeder.getStackInSlot(0).isEmpty()) {
            contents.add(feeder.getStackInSlot(0));
        }
        for (int slot = 0; slot < EGG_SLOTS; slot++) {
            if (!eggs.getStackInSlot(slot).isEmpty()) {
                contents.add(eggs.getStackInSlot(slot));
            }
        }
        return contents;
    }

    // --- Ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, QuailCageBlockEntity cage) {
        if ((level.getGameTime() + pos.asLong()) % TICK_INTERVAL == 0 && level instanceof ServerLevel serverLevel) {
            cage.tend(serverLevel, TICK_INTERVAL);
        }
    }

    /**
     * Sees to the quail for {@code ticks} ticks: chicks grow, and grown quail whose wait is up eat a seed and lay an egg. Returns
     * how many eggs were laid.
     */
    public int tend(ServerLevel level, int ticks) {
        int laid = 0;
        boolean grewUp = false;
        for (Resident resident : residents) {
            if (resident.isBaby()) {
                int age = Math.min(0, resident.data.getInt("Age") + ticks);
                resident.data.putInt("Age", age);
                grewUp |= age >= 0;
                continue;
            }
            resident.eggTime -= ticks;
            if (resident.eggTime > 0) {
                continue;
            }
            resident.eggTime = 0; // it waits, ready, for a seed and room in the tray
            ItemStack egg = new ItemStack(Quails.QUAIL_EGG.get());
            if (feeder.getStackInSlot(0).isEmpty() || !ItemHandlerHelper.insertItemStacked(eggs, egg, true).isEmpty()) {
                continue;
            }
            feeder.extractItem(0, 1, false);
            FarmLedger.recordGoods(level, Vec3.atCenterOf(worldPosition), null, egg);
            ItemHandlerHelper.insertItemStacked(eggs, egg, false);
            resident.eggTime = Breeds.layingTime(resident.breed(), QuailEntity.nextEggTime(level.random));
            laid++;
        }
        if (laid > 0) {
            level.playSound(null, worldPosition, SoundEvents.CHICKEN_EGG, SoundSource.BLOCKS, 0.5F,
                    1.4F + level.random.nextFloat() * 0.2F);
        }
        if (grewUp) {
            changed();
        } else if (!residents.isEmpty()) {
            setChanged();
        }
        return laid;
    }

    /** For tests: has every grown quail's wait for its egg run out now. */
    public void readyToLay() {
        residents.forEach(resident -> resident.eggTime = 0);
    }

    /** Saves, updates comparators and shows the new contents to players nearby. */
    private void changed() {
        updateShown();
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void updateShown() {
        shown.clear();
        residents.forEach(resident -> shown.add(new Shown(resident.variant(), resident.breed(), resident.isBaby())));
        shownEggs = eggCount();
        shownSeeds = feeder.getStackInSlot(0).getCount();
    }

    // --- Saving and syncing

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag quail = new ListTag();
        residents.forEach(resident -> quail.add(saved(resident)));
        tag.put("Quail", quail);
        tag.put("Feeder", feeder.serializeNBT(registries));
        tag.put("Eggs", eggs.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Quail")) {
            residents.clear();
            for (Tag entry : tag.getList("Quail", Tag.TAG_COMPOUND)) {
                CompoundTag data = (CompoundTag) entry;
                residents.add(new Resident(data, Math.max(1, data.getInt("EggLayTime"))));
            }
            CompoundTag savedFeeder = tag.getCompound("Feeder");
            savedFeeder.putInt("Size", 1);
            feeder.deserializeNBT(registries, savedFeeder);
            CompoundTag savedEggs = tag.getCompound("Eggs");
            savedEggs.putInt("Size", EGG_SLOTS);
            eggs.deserializeNBT(registries, savedEggs);
            updateShown();
        }
        if (tag.contains("Shown")) {
            // What the client gets: just what to draw.
            shown.clear();
            for (Tag entry : tag.getList("Shown", Tag.TAG_COMPOUND)) {
                CompoundTag quail = (CompoundTag) entry;
                shown.add(new Shown(QuailEntity.Variant.byName(quail.getString("Variant")), AnimalBreed.byName(quail.getString("Breed")),
                        quail.getBoolean("Baby")));
            }
            shownEggs = tag.getInt("EggCount");
            shownSeeds = tag.getInt("SeedCount");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Shown quail : shown) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Variant", quail.variant().getSerializedName());
            entry.putString("Breed", quail.breed().getSerializedName());
            entry.putBoolean("Baby", quail.baby());
            list.add(entry);
        }
        tag.put("Shown", list);
        tag.putInt("EggCount", shownEggs);
        tag.putInt("SeedCount", shownSeeds);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Seeds go in the feeder (slot 0); eggs come out of the tray (slots 1 and 2). */
    private final class CageHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1 + EGG_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? feeder.getStackInSlot(0) : eggs.getStackInSlot(slot - 1);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? feeder.insertItem(0, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? ItemStack.EMPTY : eggs.extractItem(slot - 1, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? FEEDER_SIZE : eggs.getSlotLimit(slot - 1);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.is(Quails.FOOD);
        }
    }
}
