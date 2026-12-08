package io.github.reiko45.reikosfarming.block;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Holds the Produce Crate's contents: up to {@link #STACKS} stacks of a single kind of crop.
 *
 * <p>The contents are sent to players nearby so the crate can show what it holds on its front,
 * copied onto the crate item when it is broken, and offered to hoppers and pipes as a one-slot
 * item handler.
 */
public class ProduceCrateBlockEntity extends BlockEntity {
    /** How many full stacks a crate holds: 2,048 carrots, for example. A chest holds 27. */
    public static final int STACKS = 32;
    /** Clicking again within this many ticks (half a second) of putting crops in puts in all of them. */
    public static final int DOUBLE_CLICK_TICKS = 10;

    private BulkContents contents = BulkContents.EMPTY;
    private final IItemHandler itemHandler = new CrateItemHandler();

    // Who last put something in, and when, for the double click. Not saved.
    @Nullable
    private UUID lastInsertPlayer;
    private long lastInsertTime = Long.MIN_VALUE;

    public ProduceCrateBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.PRODUCE_CRATE_BLOCK_ENTITY.get(), pos, state);
    }

    /**
     * Whether any crate can hold this item: produce from the crate tag, with no extra data except
     * crop quality.
     */
    public static boolean isStorable(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModTags.Items.CRATE_STORABLE) && CropQuality.isPlainOrQuality(stack);
    }

    public BulkContents contents() {
        return contents;
    }

    /** How many of the stored item fit in total. Assumes 64 per stack when empty. */
    public int capacity() {
        return contents.capacity(STACKS, ItemStack.EMPTY);
    }

    /** Whether this crate can take {@code stack} now: storable, and the same item it already holds. */
    public boolean accepts(ItemStack stack) {
        return isStorable(stack) && contents.canMerge(stack);
    }

    /**
     * Puts as much of {@code stack} in as fits and returns how many went in. Does not change
     * {@code stack}; the caller removes that many from wherever the items came from.
     */
    public int insert(ItemStack stack, boolean simulate) {
        if (!accepts(stack)) {
            return 0;
        }
        int space = contents.capacity(STACKS, stack) - contents.count();
        int moved = Math.min(space, stack.getCount());
        if (moved > 0 && !simulate) {
            setContents(BulkContents.of(stack, contents.count() + moved));
        }
        return Math.max(moved, 0);
    }

    /** Takes out up to {@code amount} items, at most one stack. */
    public ItemStack extract(int amount, boolean simulate) {
        ItemStack taken = contents.take(amount);
        if (!taken.isEmpty() && !simulate) {
            setContents(contents.withCount(contents.count() - taken.getCount()));
        }
        return taken;
    }

    /**
     * Moves every item in the player's inventory that this crate accepts into it, and returns how
     * many moved. Used for the double click.
     */
    public int insertAllFrom(Player player) {
        int total = 0;
        for (List<ItemStack> section : List.of(player.getInventory().items, player.getInventory().offhand)) {
            for (ItemStack stack : section) {
                int moved = insert(stack, false);
                stack.shrink(moved);
                total += moved;
            }
        }
        if (total > 0) {
            player.getInventory().setChanged();
        }
        return total;
    }

    /** Remembers that {@code player} put something in just now, for the double click. */
    public void markInserted(Player player) {
        lastInsertPlayer = player.getUUID();
        lastInsertTime = level != null ? level.getGameTime() : 0;
    }

    /** Whether this click comes right after the same player put something in. */
    public boolean isDoubleClick(Player player) {
        return level != null
                && player.getUUID().equals(lastInsertPlayer)
                && level.getGameTime() - lastInsertTime <= DOUBLE_CLICK_TICKS;
    }

    public void setContents(BulkContents newContents) {
        contents = newContents;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Comparator output: 0 when empty, then 1 to 15 as the crate fills, like a chest. */
    public int getComparatorOutput() {
        if (contents.isEmpty()) {
            return 0;
        }
        return 1 + (int) ((long) contents.count() * 14 / capacity());
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- Saving

    private static final String CONTENTS_TAG = "Contents";

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!contents.isEmpty()) {
            CompoundTag contentsTag = new CompoundTag();
            contentsTag.putString("id", BuiltInRegistries.ITEM.getKey(contents.item()).toString());
            contentsTag.putInt("count", contents.count());
            if (!contents.components().isEmpty()) {
                DataComponentPatch.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), contents.components())
                        .ifSuccess(components -> contentsTag.put("components", components));
            }
            tag.put(CONTENTS_TAG, contentsTag);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents = BulkContents.EMPTY;
        if (tag.contains(CONTENTS_TAG)) {
            CompoundTag contentsTag = tag.getCompound(CONTENTS_TAG);
            ResourceLocation id = ResourceLocation.tryParse(contentsTag.getString("id"));
            if (id != null) {
                // An item from a mod that was removed comes back as empty instead of failing.
                DataComponentPatch components = contentsTag.contains("components")
                        ? DataComponentPatch.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), contentsTag.get("components"))
                                .resultOrPartial(error -> ReikosFarming.LOGGER.warn("Produce crate at {}: {}", worldPosition, error))
                                .orElse(DataComponentPatch.EMPTY)
                        : DataComponentPatch.EMPTY;
                contents = BuiltInRegistries.ITEM.getOptional(id)
                        .map(item -> BulkContents.of(item, components, contentsTag.getInt("count")))
                        .orElse(BulkContents.EMPTY);
            }
        }
    }

    // --- Keeping the contents on the crate item when it is broken and placed again

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        contents = input.getOrDefault(ModRegistries.BULK_CONTENTS.get(), BulkContents.EMPTY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!contents.isEmpty()) {
            components.set(ModRegistries.BULK_CONTENTS.get(), contents);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(CONTENTS_TAG);
    }

    // --- Sending the contents to players nearby, for the label on the front

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** One slot that holds the whole crate, so hoppers and item pipes can fill and empty it. */
    private final class CrateItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            // May be larger than a normal stack; the item handler rules allow that.
            return contents.stack(contents.count());
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int moved = insert(stack, simulate);
            return moved == 0 ? stack : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return extract(amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return capacity();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return accepts(stack);
        }
    }
}
