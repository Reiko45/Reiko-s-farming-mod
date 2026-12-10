package io.github.reiko45.reikosfarming.vault;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Holds a Seed Vault's seeds: up to {@code seedVaultCapacity} of each kind, any number of kinds.
 *
 * <p>The contents are copied onto the vault item when it is broken, shown to players who open it
 * (see {@link SeedVaultMenu}), and offered to hoppers and pipes as an item handler with one slot
 * per kind plus an empty one.
 */
public class SeedVaultBlockEntity extends BlockEntity {
    private SeedVaultContents contents = SeedVaultContents.EMPTY;
    /** Goes up on every change, so open screens know to refresh. Not saved. */
    private int changes;
    private final IItemHandler itemHandler = new VaultItemHandler();

    public SeedVaultBlockEntity(BlockPos pos, BlockState state) {
        super(SeedVaults.BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether a vault takes this item: a seed from the vault's tag, with no name or other data. */
    public static boolean isStorable(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModTags.Items.SEED_VAULT_SEEDS) && stack.isComponentsPatchEmpty();
    }

    /** How many seeds of each kind fit. */
    public static int capacity() {
        return Config.SEED_VAULT_CAPACITY.getAsInt();
    }

    public SeedVaultContents contents() {
        return contents;
    }

    public int changes() {
        return changes;
    }

    public void setContents(SeedVaultContents newContents) {
        contents = newContents;
        changes++;
        setChanged();
    }

    /**
     * Puts as much of {@code stack} in as fits and returns how many went in. Does not change
     * {@code stack}; the caller removes that many from wherever the seeds came from.
     */
    public int insert(ItemStack stack, boolean simulate) {
        if (!isStorable(stack)) {
            return 0;
        }
        int stored = contents.count(stack.getItem());
        int moved = Math.max(0, Math.min(capacity() - stored, stack.getCount()));
        if (moved > 0 && !simulate) {
            setContents(contents.with(stack.getItem(), stored + moved));
        }
        return moved;
    }

    /** Takes out up to {@code amount} of {@code item}, at most one stack. */
    public ItemStack extract(Item item, int amount, boolean simulate) {
        int stored = contents.count(item);
        int taken = Math.min(Math.min(amount, stored), item.getDefaultMaxStackSize());
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        if (!simulate) {
            setContents(contents.with(item, stored - taken));
        }
        return new ItemStack(item, taken);
    }

    /**
     * Moves every seed from the player's inventory into the vault, leaving the hotbar alone so the
     * seeds they are planting with stay in hand. Returns how many moved.
     */
    public int insertAllFrom(Player player) {
        Inventory inventory = player.getInventory();
        int total = 0;
        List<ItemStack> items = inventory.items;
        for (int slot = Inventory.getSelectionSize(); slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            int moved = insert(stack, false);
            stack.shrink(moved);
            total += moved;
        }
        if (total > 0) {
            inventory.setChanged();
        }
        return total;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- Saving

    private static final String SEEDS_TAG = "Seeds";

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!contents.isEmpty()) {
            SeedVaultContents.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), contents)
                    .ifSuccess(seeds -> tag.put(SEEDS_TAG, seeds));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents = tag.contains(SEEDS_TAG)
                ? SeedVaultContents.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(SEEDS_TAG))
                        .resultOrPartial(error -> ReikosFarming.LOGGER.warn("Seed vault at {}: {}", worldPosition, error))
                        .orElse(SeedVaultContents.EMPTY)
                : SeedVaultContents.EMPTY;
        changes++;
    }

    // --- Keeping the seeds on the vault item when it is broken and placed again

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        contents = input.getOrDefault(SeedVaults.CONTENTS.get(), SeedVaultContents.EMPTY);
        changes++;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!contents.isEmpty()) {
            components.set(SeedVaults.CONTENTS.get(), contents);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(SEEDS_TAG);
    }

    /**
     * One slot per kind of seed, in order of item ID, and one empty slot at the end. Seeds put into
     * any slot go to their own kind, so a hopper can always fill the vault.
     */
    private final class VaultItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return contents.kinds() + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            List<SeedVaultContents.Entry> entries = contents.entries();
            if (slot < 0 || slot >= entries.size()) {
                return ItemStack.EMPTY;
            }
            // May be larger than a normal stack; the item handler rules allow that.
            SeedVaultContents.Entry entry = entries.get(slot);
            return new ItemStack(entry.item(), entry.count());
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int moved = insert(stack, simulate);
            return moved == 0 ? stack : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            List<SeedVaultContents.Entry> entries = contents.entries();
            if (slot < 0 || slot >= entries.size()) {
                return ItemStack.EMPTY;
            }
            return extract(entries.get(slot).item(), amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return capacity();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isStorable(stack);
        }
    }
}
