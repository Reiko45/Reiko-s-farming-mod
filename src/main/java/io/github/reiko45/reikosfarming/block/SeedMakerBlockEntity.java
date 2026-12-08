package io.github.reiko45.reikosfarming.block;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The Seed Maker's two slots, crops in and seeds out, and the timer that turns one into the other.
 * Hoppers and pipes can put crops in from any side and take seeds out.
 */
public class SeedMakerBlockEntity extends BlockEntity {
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    /** Ticks to turn one crop into seeds: one a second. */
    public static final int TICKS_PER_CROP = 20;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == INPUT && SeedMaking.hasSeed(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    private int progress;

    public SeedMakerBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.SEED_MAKER_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    /** What hoppers and pipes see: they can only put crops in and take seeds out. */
    public IItemHandler getAutomationHandler() {
        return automation;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, SeedMakerBlockEntity maker) {
        boolean working = maker.canWork();
        if (working) {
            maker.progress++;
            if (maker.progress >= TICKS_PER_CROP) {
                maker.progress = 0;
                maker.makeSeeds();
            }
        } else {
            maker.progress = 0;
        }
        if (state.getValue(SeedMakerBlock.WORKING) != working) {
            level.setBlock(pos, state.setValue(SeedMakerBlock.WORKING, working), Block.UPDATE_ALL);
        }
    }

    private int seedsPerCrop() {
        return Config.SEED_MAKER_SEEDS_PER_CROP.get();
    }

    /** True when there is a crop to grind and room for its seeds. */
    private boolean canWork() {
        ItemStack input = inventory.getStackInSlot(INPUT);
        Item seed = SeedMaking.seedFor(input);
        if (seed == Items.AIR) {
            return false;
        }
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            return true;
        }
        return output.is(seed) && output.getCount() + seedsPerCrop() <= output.getMaxStackSize();
    }

    private void makeSeeds() {
        ItemStack input = inventory.getStackInSlot(INPUT);
        Item seed = SeedMaking.seedFor(input);
        inventory.extractItem(INPUT, 1, false);
        // Straight into the slot, which ItemStackHandler.insertItem would refuse (it is output only).
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            inventory.setStackInSlot(OUTPUT, new ItemStack(seed, seedsPerCrop()));
        } else {
            inventory.setStackInSlot(OUTPUT, output.copyWithCount(output.getCount() + seedsPerCrop()));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        progress = tag.getInt("Progress");
    }

    /** Crops in (slot 0), seeds out (slot 1). */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == INPUT ? inventory.insertItem(INPUT, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT ? inventory.extractItem(OUTPUT, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inventory.isItemValid(slot, stack);
        }
    }
}
