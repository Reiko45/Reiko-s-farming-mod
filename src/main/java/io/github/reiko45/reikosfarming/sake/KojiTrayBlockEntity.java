package io.github.reiko45.reikosfarming.sake;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What's on a Koji Tray: up to {@value #CAPACITY} Steamed Rice (or, once the mold has grown through it, Koji Rice) and a
 * starter. With a starter on it, in the dark ({@code mushroomMaxLight} or darker), the mold grows through all the rice in
 * {@code kojiTrayTime} ticks, using the starter up and turning each Steamed Rice into a Koji Rice. Rice added part way
 * through spreads the growth so far over it all.
 */
public class KojiTrayBlockEntity extends BlockEntity {
    public static final int RICE = 0;
    public static final int STARTER = 1;
    /** Most Steamed Rice a tray takes. */
    public static final int CAPACITY = 8;
    private static final int INTERVAL = 20;

    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == RICE ? stack.is(SakeBrewing.STEAMED_RICE.get()) || stack.is(SakeBrewing.KOJI_RICE.get()) : isStarter(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == RICE ? CAPACITY : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** How long the mold has grown, in ticks. */
    private float progress;
    private int clock;

    public KojiTrayBlockEntity(BlockPos pos, BlockState state) {
        super(SakeBrewing.KOJI_TRAY_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return automation;
    }

    /** The Steamed Rice on the tray, or the Koji Rice once it has grown. */
    public ItemStack getRice() {
        return items.getStackInSlot(RICE);
    }

    public ItemStack getStarter() {
        return items.getStackInSlot(STARTER);
    }

    /** Whether the mold has grown through the rice: what's on the tray is Koji Rice. */
    public boolean isReady() {
        return getRice().is(SakeBrewing.KOJI_RICE.get());
    }

    public static boolean isStarter(ItemStack stack) {
        return stack.is(SakeBrewing.KOJI_STARTERS);
    }

    public static int growTime() {
        return Math.max(1, Config.KOJI_TRAY_TIME.get());
    }

    // --- Filling and emptying

    /**
     * Spreads as much of {@code stack}, Steamed Rice, on the tray as fits, unless Koji Rice is waiting to be taken. Doesn't
     * change {@code stack}: returns how many were (or, simulating, would be) taken.
     */
    public int addRice(ItemStack stack, boolean simulate) {
        if (!stack.is(SakeBrewing.STEAMED_RICE.get()) || isReady()) {
            return 0;
        }
        int before = getRice().getCount();
        ItemStack left = items.insertItem(RICE, stack.copy(), simulate);
        int taken = stack.getCount() - left.getCount();
        if (taken > 0 && !simulate) {
            progress = before == 0 ? 0 : progress * before / (before + taken); // the new rice has grown no mold yet
            changed();
        }
        return taken;
    }

    /** Puts a starter on the tray, if there's none on it yet. Doesn't change {@code stack}: returns whether it did. */
    public boolean addStarter(ItemStack stack, boolean simulate) {
        if (!isStarter(stack) || !getStarter().isEmpty()) {
            return false;
        }
        items.insertItem(STARTER, stack.copyWithCount(1), simulate);
        if (!simulate) {
            changed();
        }
        return true;
    }

    /** Takes the Koji Rice off the tray, if the mold has grown through it: empty if it hasn't. */
    public ItemStack takeKoji() {
        if (!isReady()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = items.extractItem(RICE, getRice().getCount(), false);
        changed();
        return taken;
    }

    /** Takes everything off the tray: the rice (steamed or koji) and the starter. Starts the growing over. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {RICE, STARTER}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        progress = 0;
        changed();
        return taken;
    }

    /** Everything on it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getRice(), getStarter());
    }

    // --- Growing

    /** What the mold did. */
    public enum Grow {
        /** No Steamed Rice on the tray. */
        EMPTY,
        /** Koji Rice is waiting to be taken. */
        READY,
        /** No starter on the tray. */
        NEEDS_STARTER,
        /** Too much light for the mold. */
        TOO_BRIGHT,
        /** It grew, but isn't through the rice yet. */
        GROWING,
        /** It grew through the rice: the rice is Koji Rice now. */
        GROWN
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, KojiTrayBlockEntity tray) {
        if (++tray.clock >= INTERVAL) {
            tray.clock = 0;
            tray.grow(INTERVAL);
        }
    }

    /** What's stopping the mold, if anything, before the light and the time it takes. */
    public Grow missing() {
        if (isReady()) {
            return Grow.READY;
        }
        if (getRice().isEmpty()) {
            return Grow.EMPTY;
        }
        return getStarter().isEmpty() ? Grow.NEEDS_STARTER : Grow.GROWING;
    }

    /** Whether it's dark enough here for the mold: {@code mushroomMaxLight} or darker. Daylight always counts as bright. */
    public boolean isDark() {
        return level != null && MushroomCropBlock.lightAt(level, worldPosition) <= Config.MUSHROOM_MAX_LIGHT.get();
    }

    /** Lets the mold grow for {@code ticks} ticks, if there's rice and a starter on the tray and it's dark. */
    public Grow grow(int ticks) {
        Grow missing = missing();
        if (missing != Grow.GROWING) {
            return missing;
        }
        if (!isDark()) {
            return Grow.TOO_BRIGHT;
        }
        progress += ticks;
        setChanged();
        if (progress < growTime()) {
            return Grow.GROWING;
        }
        progress = 0;
        int rice = getRice().getCount();
        items.setStackInSlot(RICE, new ItemStack(SakeBrewing.KOJI_RICE.get(), rice));
        items.extractItem(STARTER, 1, false);
        changed();
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 0.8F);
        }
        return Grow.GROWN;
    }

    /** How far the mold has grown through the rice, from 0 to 1. */
    public float progressFraction() {
        return Mth.clamp(progress / growTime(), 0.0F, 1.0F);
    }

    /** Shows what's on the tray: bare boards, steamed rice, a cloth over the rice while the mold grows, or fluffy koji. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(KojiTrayBlock.LOOK)) {
            return;
        }
        KojiTrayBlock.Look look = isReady() ? KojiTrayBlock.Look.KOJI
                : getRice().isEmpty() ? KojiTrayBlock.Look.EMPTY
                : getStarter().isEmpty() ? KojiTrayBlock.Look.RICE : KojiTrayBlock.Look.COVERED;
        if (state.getValue(KojiTrayBlock.LOOK) != look) {
            level.setBlock(worldPosition, state.setValue(KojiTrayBlock.LOOK, look), Block.UPDATE_CLIENTS);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        progress = tag.getFloat("Progress");
    }

    /** Hoppers put Steamed Rice (slot 0) and a starter (slot 1) in, and take the Koji Rice out of slot 0. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) {
                return stack;
            }
            if (slot == RICE) {
                int taken = addRice(stack, simulate);
                return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
            }
            if (slot == STARTER && addStarter(stack, simulate)) {
                return stack.copyWithCount(stack.getCount() - 1);
            }
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != RICE || !isReady()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = items.extractItem(RICE, amount, simulate);
            if (!simulate && !taken.isEmpty()) {
                changed();
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == RICE ? stack.is(SakeBrewing.STEAMED_RICE.get()) : slot == STARTER && isStarter(stack);
        }
    }
}
