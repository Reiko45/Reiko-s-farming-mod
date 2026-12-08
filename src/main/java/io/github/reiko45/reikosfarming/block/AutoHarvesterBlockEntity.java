package io.github.reiko45.reikosfarming.block;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The Auto-Harvester's storage and its timer. Every {@code autoHarvesterInterval} ticks it
 * harvests and replants every ripe crop within {@code autoHarvesterRadius} blocks (on its own
 * level, one up and one down), the same way right-click harvesting does, and keeps the produce
 * in 18 slots. When every slot is in use it waits until someone empties it.
 */
public class AutoHarvesterBlockEntity extends BlockEntity {
    public static final int SLOTS = 18;
    /** How far up and down from the harvester it looks for crops. */
    public static final int HEIGHT = 1;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler output = new OutputHandler();
    private int cooldown;

    public AutoHarvesterBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.AUTO_HARVESTER_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    /** What hoppers and pipes see: they can take the produce out, but not put anything in. */
    public IItemHandler getOutputHandler() {
        return output;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, AutoHarvesterBlockEntity harvester) {
        if (state.getValue(AutoHarvesterBlock.POWERED)) {
            return; // a redstone signal pauses it, like a hopper
        }
        if (harvester.cooldown > 0) {
            harvester.cooldown--;
            return;
        }
        harvester.cooldown = Config.AUTO_HARVESTER_INTERVAL.get();
        if (harvester.harvestAround((ServerLevel) level, Config.AUTO_HARVESTER_RADIUS.get()) > 0) {
            level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.6F, 1.2F);
        }
    }

    /**
     * Harvests and replants every ripe crop within {@code radius} blocks. Returns how many it
     * harvested. Drops that don't fit fall on the ground where the crop was.
     */
    public int harvestAround(ServerLevel level, int radius) {
        int harvested = 0;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-radius, -HEIGHT, -radius),
                worldPosition.offset(radius, HEIGHT, radius))) {
            BlockState state = level.getBlockState(pos);
            if (!RightClickHarvest.isRipeHarvestableCrop(state)) {
                continue;
            }
            if (!hasRoom()) {
                break;
            }
            BlockPos crop = pos.immutable();
            RightClickHarvest.harvest(level, crop, state, null, ItemStack.EMPTY, stack -> {
                ItemStack left = ItemHandlerHelper.insertItemStacked(inventory, stack, false);
                if (!left.isEmpty()) {
                    Block.popResource(level, crop, left);
                }
            });
            harvested++;
        }
        return harvested;
    }

    /** True while at least one slot is empty, so the next crop's drops will fit. */
    public boolean hasRoom() {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (inventory.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        cooldown = tag.getInt("Cooldown");
    }

    /** All the slots, take-only. */
    private final class OutputHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return inventory.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return inventory.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
