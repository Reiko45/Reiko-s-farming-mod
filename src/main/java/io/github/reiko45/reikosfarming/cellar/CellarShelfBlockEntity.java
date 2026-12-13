package io.github.reiko45.reikosfarming.cellar;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The four spots on a Cellar Shelf, two on each board, and how far the root crops on each have cured.
 *
 * <p>Anything can be kept on a shelf. Plain root crops ({@code #reikosfarming:cellar_produce}: potatoes, carrots,
 * beetroot, apples, and HarvestCraft's onions, garlic, turnips, squash and the like) kept on one in a root cellar cure:
 * after {@code rootCellarCureTime} ticks there the whole stack is silver quality. Crops added to a stack that's partway
 * cured share its progress, so the stack cures together.
 */
public class CellarShelfBlockEntity extends BlockEntity {
    public static final int SLOTS = 4;
    /** Ticks between curing steps. */
    public static final int STEP = 20;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** Ticks each spot's crops have cured, in a root cellar. */
    private final int[] cured = new int[SLOTS];
    private final IItemHandler itemHandler = new ShelfItemHandler();
    private int clock;

    public CellarShelfBlockEntity(BlockPos pos, BlockState state) {
        super(RootCellars.SHELF_BLOCK_ENTITY.get(), pos, state);
    }

    /** What's on each spot. Don't change the stacks. */
    public NonNullList<ItemStack> items() {
        return items;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Ticks a stack takes to cure; 0 when curing is off. */
    public static int cureTime() {
        return Config.ROOT_CELLAR_CURE_TIME.get();
    }

    /** Whether {@code stack} cures in a root cellar: plain, edible root crops. */
    public static boolean cures(ItemStack stack) {
        return cureTime() > 0 && stack.is(RootCellars.CELLAR_PRODUCE) && CropQuality.canHaveQuality(stack);
    }

    /** How far the crops on {@code slot} have cured, 0 to 1; 0 for anything that doesn't cure. */
    public float cured(int slot) {
        return cures(items.get(slot)) ? Mth.clamp((float) cured[slot] / cureTime(), 0.0F, 1.0F) : 0.0F;
    }

    /** Whether the shelf stands in a working root cellar. */
    public boolean inCellar() {
        return level != null && RootCellars.isInCellar(level, worldPosition);
    }

    /**
     * Puts as much of {@code stack} on {@code slot} as fits: an empty spot, or the same thing. Doesn't change
     * {@code stack}: returns how many were put down.
     */
    public int add(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || slot < 0 || slot >= SLOTS) {
            return 0;
        }
        ItemStack there = items.get(slot);
        if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack)) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), stack.getMaxStackSize() - there.getCount());
        if (taken <= 0 || simulate) {
            return Math.max(0, taken);
        }
        // New crops share the stack's progress: as if the whole stack had cured that much less.
        cured[slot] = there.isEmpty() ? 0 : (int) ((long) cured[slot] * there.getCount() / (there.getCount() + taken));
        items.set(slot, stack.copyWithCount(there.getCount() + taken));
        changed();
        return taken;
    }

    /** Puts {@code stack} on the first spot that takes it (the same thing first, then an empty one). Returns how many. */
    public int addAnywhere(ItemStack stack, boolean simulate) {
        ItemStack left = stack.copy();
        for (boolean same : new boolean[] {true, false}) {
            for (int slot = 0; slot < SLOTS && !left.isEmpty(); slot++) {
                if (items.get(slot).isEmpty() == same) {
                    continue;
                }
                int taken = add(slot, left, simulate);
                left.shrink(taken);
            }
        }
        return stack.getCount() - left.getCount();
    }

    /** Takes everything off {@code slot}. */
    public ItemStack take(int slot) {
        ItemStack taken = items.get(slot);
        if (taken.isEmpty()) {
            return ItemStack.EMPTY;
        }
        items.set(slot, ItemStack.EMPTY);
        cured[slot] = 0;
        changed();
        return taken;
    }

    /** Takes one off {@code slot} (a mouse's bite). The rest of the stack keeps its curing. */
    public ItemStack takeOne(int slot) {
        ItemStack there = items.get(slot);
        if (there.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (there.getCount() == 1) {
            return take(slot);
        }
        items.set(slot, there.copyWithCount(there.getCount() - 1));
        changed();
        return there.copyWithCount(1);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CellarShelfBlockEntity shelf) {
        if (++shelf.clock >= STEP) {
            shelf.clock = 0;
            if (shelf.inCellar()) {
                shelf.cure(STEP);
            }
        }
    }

    /** Lets root crops cure for {@code ticks}, as they do in a root cellar, and turns any that are done silver. */
    public void cure(int ticks) {
        boolean changed = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = items.get(slot);
            if (!cures(stack)) {
                continue;
            }
            cured[slot] += ticks;
            changed = true;
            if (cured[slot] >= cureTime()) {
                items.set(slot, CropQuality.withQuality(stack, Quality.SILVER));
                cured[slot] = 0;
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, 1.2F);
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + (slot < 2 ? 0.75 : 0.25),
                            worldPosition.getZ() + 0.5, 4, 0.25, 0.1, 0.25, 0.0);
                }
                changed();
            }
        }
        if (changed) {
            setChanged();
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, true, registries);
        tag.putIntArray("Cured", cured);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] saved = tag.getIntArray("Cured");
        for (int slot = 0; slot < SLOTS; slot++) {
            cured[slot] = slot < saved.length ? saved[slot] : 0;
        }
    }

    /** Players nearby see what's on the shelf. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, true, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Hoppers put things on the shelf, and take off only what won't cure any more: silver crops, and anything else. */
    private final class ShelfItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int taken = add(slot, stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack there = items.get(slot);
            if (there.isEmpty() || amount <= 0 || cures(there)) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = there.copyWithCount(Math.min(amount, there.getCount()));
            if (!simulate) {
                if (taken.getCount() >= there.getCount()) {
                    take(slot);
                } else {
                    items.set(slot, there.copyWithCount(there.getCount() - taken.getCount()));
                    changed();
                }
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }
    }
}
