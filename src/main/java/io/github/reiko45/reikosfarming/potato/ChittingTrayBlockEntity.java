package io.github.reiko45.reikosfarming.potato;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What's in a Chitting Tray: a potato in each of its six cups, each with how long it's been sprouting. Every second the tray stands
 * somewhere bright enough ({@code chittingLight}) and not out in the snow, each potato that hasn't sprouted yet gets a second nearer
 * to it; after {@code chittingTime} ticks of that it's a chitted seed potato. Hoppers and pipes put potatoes in empty cups and take
 * out only the chitted ones.
 */
public class ChittingTrayBlockEntity extends BlockEntity {
    /** How many cups a tray has: two rows of three, like an egg box. */
    public static final int CUPS = 6;
    /** How often the tray looks at its potatoes, in ticks. */
    public static final int CHECK_INTERVAL = 20;

    /** Whether where the tray is suits chitting, and if not, why. */
    public enum Spot {
        GOOD,
        TOO_DARK,
        TOO_COLD
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(CUPS, ItemStack.EMPTY);
    private final int[] progress = new int[CUPS];
    private final IItemHandler handler = new Handler();

    public ChittingTrayBlockEntity(BlockPos pos, BlockState state) {
        super(Potatoes.CHITTING_TRAY_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChittingTrayBlockEntity tray) {
        if ((level.getGameTime() + pos.asLong()) % CHECK_INTERVAL == 0) {
            tray.grow(CHECK_INTERVAL);
        }
    }

    /** The potatoes in the cups, one each (or empty). Don't change it: use {@link #add} and {@link #take}. */
    public NonNullList<ItemStack> items() {
        return items;
    }

    public IItemHandler getItemHandler() {
        return handler;
    }

    /** Whether the tray's spot suits chitting just now: bright enough, and not out in the snow. */
    public Spot spot() {
        if (level == null) {
            return Spot.TOO_DARK;
        }
        if (level.getMaxLocalRawBrightness(worldPosition) < Potatoes.chittingLight()) {
            return Spot.TOO_DARK;
        }
        if (level.canSeeSky(worldPosition) && level.getBiome(worldPosition).value().coldEnoughToSnow(worldPosition)) {
            return Spot.TOO_COLD;
        }
        return Spot.GOOD;
    }

    /**
     * {@code ticks} of sprouting for every potato still to sprout, if the spot suits it: the ones that get there turn into chitted
     * seed potatoes. Returns how many did.
     */
    public int grow(int ticks) {
        if (level == null || spot() != Spot.GOOD) {
            return 0;
        }
        int sprouted = 0;
        boolean changed = false;
        for (int cup = 0; cup < CUPS; cup++) {
            ItemStack chitted = Potatoes.chittedForm(items.get(cup));
            if (chitted.isEmpty()) {
                continue;
            }
            progress[cup] += ticks;
            changed = true;
            if (progress[cup] >= Potatoes.chittingTime()) {
                items.set(cup, chitted);
                progress[cup] = 0;
                sprouted++;
            }
        }
        if (sprouted > 0) {
            changed();
        } else if (changed) {
            setChanged();
        }
        return sprouted;
    }

    /** Whether the potato in {@code cup} has sprouted and is ready to plant. */
    public boolean isReady(int cup) {
        ItemStack stack = items.get(cup);
        return !stack.isEmpty() && Potatoes.chittedForm(stack).isEmpty();
    }

    /** How many cups hold a potato that's still sprouting. */
    public int sprouting() {
        int count = 0;
        for (int cup = 0; cup < CUPS; cup++) {
            if (!items.get(cup).isEmpty() && !isReady(cup)) {
                count++;
            }
        }
        return count;
    }

    /** How many cups hold a chitted potato ready to plant. */
    public int ready() {
        int count = 0;
        for (int cup = 0; cup < CUPS; cup++) {
            if (isReady(cup)) {
                count++;
            }
        }
        return count;
    }

    /** How far along the furthest sprouting potato is, from 0 to 1. */
    public float furthest() {
        int best = 0;
        for (int cup = 0; cup < CUPS; cup++) {
            if (!items.get(cup).isEmpty() && !isReady(cup)) {
                best = Math.max(best, progress[cup]);
            }
        }
        return Math.min(1.0F, (float) best / Math.max(1, Potatoes.chittingTime()));
    }

    /**
     * Puts potatoes from {@code stack} into the empty cups, one to a cup: just one, or as many as fit if {@code fill}. Only potatoes
     * that chit go in. Returns how many went in (taken from {@code stack}).
     */
    public int add(ItemStack stack, boolean fill) {
        if (Potatoes.chittedForm(stack).isEmpty()) {
            return 0;
        }
        int added = 0;
        for (int cup = 0; cup < CUPS && !stack.isEmpty(); cup++) {
            if (items.get(cup).isEmpty()) {
                items.set(cup, stack.split(1));
                progress[cup] = 0;
                added++;
                if (!fill) {
                    break;
                }
            }
        }
        if (added > 0) {
            changed();
        }
        return added;
    }

    /** Takes out every chitted potato, ready to plant; or every potato, sprouted or not, if {@code all}. */
    public List<ItemStack> take(boolean all) {
        List<ItemStack> taken = new ArrayList<>();
        for (int cup = 0; cup < CUPS; cup++) {
            if (!items.get(cup).isEmpty() && (all || isReady(cup))) {
                taken.add(items.get(cup));
                items.set(cup, ItemStack.EMPTY);
                progress[cup] = 0;
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, true, registries);
        tag.putIntArray("Sprouting", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] saved = tag.getIntArray("Sprouting");
        for (int cup = 0; cup < CUPS; cup++) {
            progress[cup] = cup < saved.length ? Math.max(0, saved[cup]) : 0;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, true, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The six cups: potatoes go into empty ones, and only chitted ones come out. */
    private final class Handler implements IItemHandler {
        @Override
        public int getSlots() {
            return CUPS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !items.get(slot).isEmpty() || Potatoes.chittedForm(stack).isEmpty()) {
                return stack;
            }
            if (!simulate) {
                items.set(slot, stack.copyWithCount(1));
                progress[slot] = 0;
                changed();
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || !isReady(slot)) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = items.get(slot);
            if (!simulate) {
                items.set(slot, ItemStack.EMPTY);
                progress[slot] = 0;
                changed();
            }
            return stack.copy();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !Potatoes.chittedForm(stack).isEmpty();
        }
    }
}
