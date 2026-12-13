package io.github.reiko45.reikosfarming.corn;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The corn in a Corn Crib: how many ears are still drying, how many have dried, and how far along the drying ones are.
 *
 * <p>All the corn drying in one crib dries together. It takes {@code cornCribDryTime} ticks with the wind through all four
 * sides, and longer the fewer sides are open (see {@link #speed}). Fresh corn put in with corn that is part dried makes the
 * whole lot damper: the drying done so far is shared out over all of it. When it's done, every ear turns into Dried Corn, which
 * waits in the crib until it's taken out, by hand or by a hopper.
 */
public class CornCribBlockEntity extends BlockEntity {
    /** Ticks between drying steps. Each step adds this many ticks of drying, times the speed. */
    public static final int STEP = 20;

    private int fresh;
    private int dried;
    /** Ticks of drying the corn still drying has had, at full speed. */
    private float progress;
    private int clock;
    private final IItemHandler itemHandler = new CribItemHandler();

    public CornCribBlockEntity(BlockPos pos, BlockState state) {
        super(CornDrying.CORN_CRIB_BLOCK_ENTITY.get(), pos, state);
    }

    /** How many ears of corn fit in a crib, dried or not: {@code cornCribCapacity}. */
    public static int capacity() {
        return Config.CORN_CRIB_CAPACITY.get();
    }

    /** Ticks a crib's corn takes to dry with the wind through all four sides: {@code cornCribDryTime}. */
    public static int dryTime() {
        return Config.CORN_CRIB_DRY_TIME.get();
    }

    /** Ears of corn still drying. */
    public int fresh() {
        return fresh;
    }

    /** Ears of Dried Corn waiting to be taken out. */
    public int dried() {
        return dried;
    }

    public int total() {
        return fresh + dried;
    }

    /** How far the corn still drying has got, from 0 to 1. */
    public float dryness() {
        return fresh == 0 ? 0 : Math.min(1, progress / dryTime());
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Whether the crib dries {@code stack}: corn on the cob ({@link CornDrying#CRIB_CORN}). */
    public static boolean isCorn(ItemStack stack) {
        return stack.is(CornDrying.CRIB_CORN);
    }

    /**
     * Puts up to {@code count} ears of corn in, as many as there's room for. The drying the corn already in has had is shared
     * out over the new ears too. Returns how many went in.
     */
    public int addCorn(int count, boolean simulate) {
        int added = Math.max(0, Math.min(count, capacity() - total()));
        if (added > 0 && !simulate) {
            progress = progress * fresh / (fresh + added);
            fresh += added;
            changed();
        }
        return added;
    }

    /** Takes up to {@code max} Dried Corn out. Returns how many came out. */
    public int takeDried(int max) {
        int taken = Math.max(0, Math.min(max, dried));
        if (taken > 0) {
            dried -= taken;
            changed();
        }
        return taken;
    }

    /** Empties the crib: the Dried Corn as Dried Corn, and the corn still drying as fresh corn again. */
    public List<ItemStack> takeAll() {
        List<ItemStack> stacks = contents();
        if (!stacks.isEmpty()) {
            fresh = 0;
            dried = 0;
            progress = 0;
            changed();
        }
        return stacks;
    }

    /** What's in the crib, as stacks: Dried Corn, and fresh corn for what's still drying. Doesn't empty it. */
    public List<ItemStack> contents() {
        List<ItemStack> stacks = new ArrayList<>();
        addStacks(stacks, new ItemStack(CornDrying.DRIED_CORN.get()), dried);
        addStacks(stacks, new ItemStack(CornDrying.freshCorn()), fresh);
        return stacks;
    }

    private static void addStacks(List<ItemStack> stacks, ItemStack item, int count) {
        while (count > 0) {
            int size = Math.min(count, item.getMaxStackSize());
            stacks.add(item.copyWithCount(size));
            count -= size;
        }
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, CornCribBlockEntity crib) {
        if (++crib.clock >= STEP) {
            crib.clock = 0;
            crib.dry(STEP);
        }
    }

    /**
     * Dries the corn in the crib for {@code ticks} ticks at the speed the crib's spot allows. When it's dry, all of it turns
     * into Dried Corn. Returns whether it finished.
     */
    public boolean dry(int ticks) {
        if (level == null || fresh == 0) {
            return false;
        }
        double speed = speed(level, worldPosition);
        if (speed <= 0) {
            return false;
        }
        progress += (float) (ticks * speed);
        if (progress < dryTime()) {
            setChanged();
            return false;
        }
        dried += fresh;
        fresh = 0;
        progress = 0;
        changed();
        return true;
    }

    /** Ticks until the corn still drying has dried, at the speed the crib dries now; -1 if it isn't drying at all. */
    public int timeLeft() {
        if (level == null || fresh == 0) {
            return 0;
        }
        double speed = speed(level, worldPosition);
        return speed <= 0 ? -1 : (int) Math.ceil(Math.max(0, dryTime() - progress) / speed);
    }

    /**
     * How fast a crib at {@code pos} dries, 1 being {@code cornCribDryTime} for a batch: a quarter for each side with open air
     * next to it (a block it can't blow through, another crib among them, closes that side), half that in wet weather, and
     * twice it in a hot, dry biome like a desert or a savanna.
     */
    public static double speed(Level level, BlockPos pos) {
        double speed = openSides(level, pos) / 4.0;
        if (isDamp(level, pos)) {
            speed /= 2;
        }
        if (DryingRackBlockEntity.isHotAndDry(level, pos)) {
            speed *= 2;
        }
        return speed;
    }

    /** How many of the crib's four sides the wind can blow through: those without a full block next to them. */
    public static int openSides(Level level, BlockPos pos) {
        int open = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            if (!Block.isShapeFullBlock(level.getBlockState(next).getCollisionShape(level, next))) {
                open++;
            }
        }
        return open;
    }

    /** Whether it's raining or snowing where the crib stands, which makes the air damp, under a roof or not. */
    public static boolean isDamp(Level level, BlockPos pos) {
        return level.isRaining() && level.getBiome(pos).value().getPrecipitationAt(pos) != Biome.Precipitation.NONE;
    }

    /** Saves (which also updates comparators), and shows how full the crib is and whether its corn is dry in the block state. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.is(CornDrying.CORN_CRIB.get())) {
            return;
        }
        BlockState shown = state.setValue(CornCribBlock.FILL, fillFor(total(), capacity()))
                .setValue(CornCribBlock.DRIED, dried > 0 && dried >= fresh);
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_CLIENTS);
        }
    }

    /** 0 when empty, otherwise 1 to {@link CornCribBlock#MAX_FILL} quarters, rounded up so a few ears still show. */
    public static int fillFor(int count, int capacity) {
        if (count <= 0) {
            return 0;
        }
        return Math.min(CornCribBlock.MAX_FILL, (count * CornCribBlock.MAX_FILL + capacity - 1) / Math.max(1, capacity));
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Fresh", fresh);
        tag.putInt("Dried", dried);
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fresh = Math.max(0, tag.getInt("Fresh"));
        dried = Math.max(0, tag.getInt("Dried"));
        progress = Math.max(0, tag.getFloat("Progress"));
    }

    /**
     * Slot 0 takes corn in, and always looks empty so a hopper can keep filling it. Slot 1 holds the Dried Corn, and only gives
     * it out, so a hopper under the crib empties it.
     */
    private final class CribItemHandler implements IItemHandler {
        private static final int CORN_SLOT = 0;
        private static final int DRIED_SLOT = 1;

        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == DRIED_SLOT && dried > 0 ? new ItemStack(CornDrying.DRIED_CORN.get(), Math.min(dried, 64)) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != CORN_SLOT || !isCorn(stack)) {
                return stack;
            }
            int added = addCorn(stack.getCount(), simulate);
            return added == 0 ? stack : stack.copyWithCount(stack.getCount() - added);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != DRIED_SLOT || amount <= 0 || dried == 0) {
                return ItemStack.EMPTY;
            }
            int count = Math.min(Math.min(amount, 64), dried);
            if (!simulate) {
                takeDried(count);
            }
            return new ItemStack(CornDrying.DRIED_CORN.get(), count);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == CORN_SLOT && isCorn(stack);
        }
    }
}
